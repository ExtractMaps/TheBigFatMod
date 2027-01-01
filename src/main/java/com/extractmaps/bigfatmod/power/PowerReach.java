package com.extractmaps.bigfatmod.power;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Everything that one generator or battery can give power to. Power passes through all blocks that touch and hold or conduct it. */
public final class PowerReach {
	public static final TagKey<Block> CONDUCTS = TagKey.create(Registries.BLOCK, BigFatMod.id("conducts_power"));
	/** Most blocks that one group can have. Further ones are not reached. */
	public static final int MAX_BLOCKS = 512;
	private static final int SEARCH_INTERVAL = 20;

	private final BlockPos from;
	private final List<BlockPos> users = new ArrayList<>();
	private final List<BlockPos> stores = new ArrayList<>();
	private final List<BlockPos> makers = new ArrayList<>();
	private long nextSearch = Long.MIN_VALUE;

	public PowerReach(BlockPos from) {
		this.from = from;
	}

	/**
	 * Shares power out evenly, to machines first and then to batteries.
	 *
	 * @return how much went out
	 */
	public long give(ServerLevel level, long amount, boolean fillBatteries) {
		this.refresh(level);
		long left = amount - share(level, this.users, amount);
		if (fillBatteries) {
			left -= share(level, this.stores, left);
		}

		return amount - left;
	}

	/** The other generators in the group. */
	public List<BlockPos> makers(ServerLevel level) {
		this.refresh(level);
		return this.makers;
	}

	private void refresh(ServerLevel level) {
		long now = level.getGameTime();
		if (now >= this.nextSearch || now < this.nextSearch - SEARCH_INTERVAL) {
			this.nextSearch = now + SEARCH_INTERVAL;
			this.search(level);
		}
	}

	private static long share(ServerLevel level, List<BlockPos> places, long amount) {
		long left = amount;
		// The second round gives what some had no room for to the others.
		for (int round = 0; round < 2; round++) {
			for (int i = 0; i < places.size() && left > 0; i++) {
				if (level.getBlockEntity(places.get(i)) instanceof PowerHolder holder) {
					left -= holder.insert(round == 0 ? Math.ceilDiv(left, places.size() - i) : left);
				}
			}
		}

		return amount - left;
	}

	private void search(ServerLevel level) {
		this.users.clear();
		this.stores.clear();
		this.makers.clear();
		Set<BlockPos> seen = new HashSet<>(Set.of(this.from));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(seen);
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (seen.size() >= MAX_BLOCKS || seen.contains(next) || !level.isLoaded(next)) {
					continue;
				}

				BlockState state = level.getBlockState(next);
				if (state.hasBlockEntity() && level.getBlockEntity(next) instanceof PowerHolder holder) {
					switch (holder.role()) {
						case USES -> this.users.add(next);
						case STORES -> this.stores.add(next);
						case MAKES -> this.makers.add(next);
					}
				} else if (!state.is(CONDUCTS)) {
					continue;
				}

				seen.add(next);
				open.add(next);
			}
		}
	}
}
