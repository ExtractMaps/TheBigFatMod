package com.extractmaps.bigfatmod.rotation;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Works out how fast connected rotation blocks turn. Nothing runs while a network is unchanged: blocks that are placed,
 * removed, loaded, unloaded or switched are noted, and their networks are solved once at the end of the tick.
 */
public final class RotationNetworks {
	/** A chunk that is just loading may not be reachable yet, so a noted block is looked up again for this many ticks. */
	private static final int LOOKUP_ATTEMPTS = 20;
	private static final Map<ServerLevel, Long2IntOpenHashMap> CHANGED = new HashMap<>();

	private RotationNetworks() {
	}

	public static void init() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof RotationBlockEntity) {
				markChanged(level, blockEntity.getBlockPos());
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof RotationBlockEntity) {
				markNeighborsChanged(level, blockEntity.getBlockPos());
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(RotationNetworks::solveChanged);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CHANGED.clear());
	}

	public static void markChanged(ServerLevel level, BlockPos pos) {
		CHANGED.computeIfAbsent(level, l -> new Long2IntOpenHashMap()).put(pos.asLong(), LOOKUP_ATTEMPTS);
	}

	static void markNeighborsChanged(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			markChanged(level, pos.relative(side));
		}
	}

	private static void solveChanged(ServerLevel level) {
		Long2IntOpenHashMap changed = CHANGED.remove(level);
		if (changed == null) {
			return;
		}

		LongSet solved = new LongOpenHashSet();
		for (Long2IntMap.Entry entry : changed.long2IntEntrySet()) {
			BlockPos pos = BlockPos.of(entry.getLongKey());
			if (solved.contains(entry.getLongKey())) {
				continue;
			}

			LevelChunk chunk = loadedChunk(level, pos);
			if (chunk == null) {
				if (entry.getIntValue() > 1) {
					CHANGED.computeIfAbsent(level, l -> new Long2IntOpenHashMap()).put(entry.getLongKey(), entry.getIntValue() - 1);
				}
			} else if (chunk.getBlockEntity(pos) instanceof RotationBlockEntity start && !start.isRemoved()) {
				solve(level, collect(level, start, solved));
			}
		}
	}

	private static List<RotationBlockEntity> collect(ServerLevel level, RotationBlockEntity start, LongSet visited) {
		List<RotationBlockEntity> network = new ArrayList<>();
		visited.add(start.getBlockPos().asLong());
		network.add(start);
		// The list doubles as the queue: blocks found along the way are added to its end.
		for (int i = 0; i < network.size(); i++) {
			RotationBlockEntity block = network.get(i);
			for (Direction side : Direction.values()) {
				if (block.connectsTo(side)) {
					BlockPos neighborPos = block.getBlockPos().relative(side);
					RotationBlockEntity neighbor = blockAt(level, neighborPos);
					if (neighbor != null && neighbor.connectsTo(side.getOpposite()) && visited.add(neighborPos.asLong())) {
						network.add(neighbor);
					}
				}
			}
		}

		return network;
	}

	private static void solve(ServerLevel level, List<RotationBlockEntity> network) {
		float speed = 0.0F;
		int provided = 0;
		int used = 0;
		// Everything lines up with a block that is already turning, so adding a shaft never makes the rest jump.
		RotationBlockEntity reference = network.getFirst();
		for (RotationBlockEntity block : network) {
			// The fastest source sets the speed and the direction, and the others help it along.
			float driven = block.drivenSpeed();
			if (Math.abs(driven) > Math.abs(speed) || driven == -speed && driven > 0.0F) {
				speed = driven;
			}

			provided += block.powerProvided();
			used += block.powerUsed();
			if (reference.speed() == 0.0F && block.speed() != 0.0F) {
				reference = block;
			}
		}

		boolean overloaded = speed != 0.0F && used > provided;
		if (overloaded) {
			speed = 0.0F;
		}

		float offset = reference.offsetFor(speed, level.getGameTime());
		for (RotationBlockEntity block : network) {
			block.applyRotation(speed, offset, overloaded);
		}
	}

	private static @Nullable RotationBlockEntity blockAt(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = loadedChunk(level, pos);
		return chunk != null && chunk.getBlockEntity(pos) instanceof RotationBlockEntity block && !block.isRemoved() ? block : null;
	}

	/** Never loads a chunk: a network simply ends at the edge of the loaded world. */
	private static @Nullable LevelChunk loadedChunk(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
	}
}
