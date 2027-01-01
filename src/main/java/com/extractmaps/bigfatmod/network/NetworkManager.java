package com.extractmaps.bigfatmod.network;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

/**
 * All networks of a level. They are only searched again after a block that belongs to one was placed or removed, or a chunk was loaded or unloaded.
 */
public final class NetworkManager {
	private static final Map<ServerLevel, NetworkManager> ALL = new WeakHashMap<>();

	private final ServerLevel level;
	private final Map<BlockPos, Network> byPos = new HashMap<>();
	private final Set<Network> networks = new HashSet<>();
	private final Set<BlockPos> toSearch = new HashSet<>();

	private NetworkManager(ServerLevel level) {
		this.level = level;
	}

	public static NetworkManager of(ServerLevel level) {
		return ALL.computeIfAbsent(level, NetworkManager::new);
	}

	public static void init() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof NetworkDevice) {
				of(level).toSearch.add(entity.getBlockPos());
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof NetworkDevice) {
				of(level).changed(entity.getBlockPos());
			}
		});
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> of(level).chunkChanged(chunk.getPos()));
		ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> of(level).chunkChanged(chunk.getPos()));
		ServerTickEvents.END_LEVEL_TICK.register(level -> of(level).tick());
	}

	/** Forgets the networks at and around a block, so that they are searched again. */
	public void changed(BlockPos pos) {
		BlockPos here = pos.immutable();
		this.toSearch.add(here);
		this.forget(this.byPos.get(here));
		for (Direction side : Direction.values()) {
			this.forget(this.byPos.get(here.relative(side)));
		}
	}

	private void chunkChanged(ChunkPos chunk) {
		if (!this.networks.isEmpty()) {
			long key = chunk.pack();
			this.networks.stream().filter(network -> network.chunks().contains(key)).toList().forEach(this::forget);
		}
	}

	private void forget(@Nullable Network network) {
		if (network != null && this.networks.remove(network)) {
			network.close();
			for (BlockPos part : network.parts()) {
				this.byPos.remove(part, network);
			}

			this.toSearch.addAll(network.startingPoints());
		}
	}

	/** Null if there is no part of a network here. */
	public @Nullable Network at(BlockPos pos) {
		Network known = this.byPos.get(pos);
		if (known != null) {
			return known;
		} else if (!Network.isPart(this.level, pos)) {
			return null;
		}

		Network found = Network.search(this.level, pos.immutable());
		this.networks.add(found);
		for (BlockPos part : found.parts()) {
			this.byPos.put(part, found);
		}

		found.start();
		return found;
	}

	private void tick() {
		if (!this.toSearch.isEmpty()) {
			List<BlockPos> places = new ArrayList<>(this.toSearch);
			this.toSearch.clear();
			places.forEach(this::at);
		}

		for (Network network : List.copyOf(this.networks)) {
			if (this.networks.contains(network)) {
				network.tick();
			}
		}
	}
}
