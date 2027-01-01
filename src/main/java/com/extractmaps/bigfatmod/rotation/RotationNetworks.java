package com.extractmaps.bigfatmod.rotation;

import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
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
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Works out how fast connected rotation blocks turn. Nothing runs while a network is unchanged: blocks that are placed,
 * removed, loaded, unloaded or switched are noted, and their networks are solved once at the end of the tick.
 */
public final class RotationNetworks {
	/** A chunk that is just loading may not be reachable yet, so a noted block is looked up again for this many ticks. */
	private static final int LOOKUP_ATTEMPTS = 20;
	/** In RPM. Cogs that would turn anything faster lock up instead. */
	public static final float MAX_SPEED = 256.0F;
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
			if (blockEntity instanceof RotationBlockEntity block) {
				markLinksChanged(level, block);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(RotationNetworks::solveChanged);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CHANGED.clear());
	}

	public static void markChanged(ServerLevel level, BlockPos pos) {
		CHANGED.computeIfAbsent(level, l -> new Long2IntOpenHashMap()).put(pos.asLong(), LOOKUP_ATTEMPTS);
	}

	static void markLinksChanged(ServerLevel level, RotationBlockEntity block) {
		for (Link link : block.links()) {
			markChanged(level, link.pos());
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

	/** A block with its speed and angle compared to those of the first block of its network. */
	private record Part(RotationBlockEntity block, float ratio, float shift) {
	}

	record Totals(int provided, int used, boolean overloaded, boolean jammed) {
	}

	private static List<Part> collect(ServerLevel level, RotationBlockEntity start, LongSet visited) {
		List<Part> network = new ArrayList<>();
		visited.add(start.getBlockPos().asLong());
		network.add(new Part(start, 1.0F, 0.0F));
		// The list doubles as the queue: blocks found along the way are added to its end.
		for (int i = 0; i < network.size(); i++) {
			Part part = network.get(i);
			for (Link link : part.block.links()) {
				if (visited.contains(link.pos().asLong())) {
					continue;
				}

				RotationBlockEntity neighbor = linkedBlock(level, part.block, link);
				if (neighbor != null) {
					visited.add(link.pos().asLong());
					network.add(new Part(neighbor, part.ratio * link.ratio(), (part.shift * link.ratio() + link.shift()) % 360.0F));
				}
			}
		}

		return network;
	}

	private static @Nullable RotationBlockEntity linkedBlock(ServerLevel level, RotationBlockEntity block, Link link) {
		RotationBlockEntity neighbor = blockAt(level, link.pos());
		if (neighbor != null) {
			for (Link back : neighbor.links()) {
				if (link.matches(block.getBlockPos(), back)) {
					return neighbor;
				}
			}
		}

		return null;
	}

	private static void solve(ServerLevel level, List<Part> network) {
		// Speed of the first block. Every other speed follows from it.
		float speed = 0.0F;
		float sourceRatio = 1.0F;
		float highestRatio = 0.0F;
		int provided = 0;
		// Everything lines up with a block that is already turning, so adding a shaft never makes the rest jump.
		Part reference = network.getFirst();
		for (Part part : network) {
			// The fastest source sets the speed and the direction, and the others help it along.
			float driven = part.block.drivenSpeed() / part.ratio;
			if (Math.abs(driven) > Math.abs(speed) || driven == -speed && driven > 0.0F) {
				speed = driven;
				sourceRatio = Math.abs(part.ratio);
			}

			highestRatio = Math.max(highestRatio, Math.abs(part.ratio));
			provided += part.block.powerProvided();
			if (reference.block.speed() == 0.0F && part.block.speed() != 0.0F) {
				reference = part;
			}
		}

		float used = 0.0F;
		for (Part part : network) {
			used += part.block.powerUsed() * Math.abs(part.ratio) / sourceRatio;
		}

		boolean jammed = Math.abs(speed) * highestRatio > MAX_SPEED || speed != 0.0F && worksAgainstItself(level, network);
		boolean overloaded = !jammed && speed != 0.0F && used > provided;
		if (jammed || overloaded) {
			speed = 0.0F;
		}

		Totals totals = new Totals(provided, Mth.ceil(used), overloaded, jammed);
		float offset = (reference.block.offsetFor(speed * reference.ratio, level.getGameTime()) - reference.shift) / reference.ratio;
		for (Part part : network) {
			part.block.applyRotation(speed * part.ratio, part == reference ? reference.block.offsetFor(speed * part.ratio, level.getGameTime()) : (offset * part.ratio + part.shift) % 360.0F, totals);
		}
	}

	/** Whether two ways around a loop ask for different speeds. Only cogs can do that. */
	private static boolean worksAgainstItself(ServerLevel level, List<Part> network) {
		Long2FloatMap ratios = new Long2FloatOpenHashMap();
		boolean cogs = false;
		for (Part part : network) {
			ratios.put(part.block.getBlockPos().asLong(), part.ratio);
			cogs |= part.ratio != 1.0F;
		}

		if (!cogs) {
			return false;
		}

		for (Part part : network) {
			for (Link link : part.block.links()) {
				long pos = link.pos().asLong();
				if (ratios.containsKey(pos) && Math.abs(ratios.get(pos) - part.ratio * link.ratio()) > 1.0E-4F * Math.abs(part.ratio) && linkedBlock(level, part.block, link) != null) {
					return true;
				}
			}
		}

		return false;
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
