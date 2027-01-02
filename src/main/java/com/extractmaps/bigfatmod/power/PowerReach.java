package com.extractmaps.bigfatmod.power;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.network.CableBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Everything that one generator or battery can give power to. Power passes through all blocks that touch and hold or conduct it, and through cables where
 * they join. Everything in a group uses the same search, because a cable network can be large.
 */
public final class PowerReach {
	public static final TagKey<Block> CONDUCTS = TagKey.create(Registries.BLOCK, BigFatMod.id("conducts_power"));
	/** Most blocks that one group can have. Further ones are not reached. */
	public static final int MAX_BLOCKS = 4096;
	private static final int SEARCH_INTERVAL = 20;
	private static final Map<ServerLevel, Map<BlockPos, Group>> GROUPS = new WeakHashMap<>();

	private record Group(long time, List<BlockPos> users, List<BlockPos> stores, List<BlockPos> makers) {
		boolean isOld(long now) {
			return now >= this.time + SEARCH_INTERVAL || now < this.time;
		}
	}

	private final BlockPos from;

	public PowerReach(BlockPos from) {
		this.from = from.immutable();
	}

	/**
	 * Shares power out evenly, to machines first and then to batteries.
	 *
	 * @return how much went out
	 */
	public long give(ServerLevel level, long amount, boolean fillBatteries) {
		Group group = this.group(level);
		long left = amount - share(level, group.users, amount);
		if (fillBatteries) {
			left -= share(level, group.stores, left);
		}

		return amount - left;
	}

	/** The other generators in the group. */
	public List<BlockPos> makers(ServerLevel level) {
		return this.group(level).makers.stream().filter(pos -> !pos.equals(this.from)).toList();
	}

	private Group group(ServerLevel level) {
		Map<BlockPos, Group> groups = GROUPS.computeIfAbsent(level, l -> new HashMap<>());
		long now = level.getGameTime();
		Group known = groups.get(this.from);
		if (known == null || known.isOld(now)) {
			groups.values().removeIf(group -> group.isOld(now));
			known = this.search(level, groups, now);
		}

		return known;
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

	/** Whether power can go into this block. */
	public static boolean holdsPower(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof CableBlock || state.is(CONDUCTS) || state.hasBlockEntity() && level.getBlockEntity(pos) instanceof PowerHolder;
	}

	/** A cable only gives power to what it joins, and other blocks to everything they touch. */
	private static boolean isOpen(BlockState state, Direction side) {
		return !(state.getBlock() instanceof CableBlock cable) || cable.isOn(state) && state.getValue(CableBlock.SIDES.get(side));
	}

	private Group search(ServerLevel level, Map<BlockPos, Group> groups, long now) {
		Group group = new Group(now, new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		this.visit(level, this.from, group, groups, seen, open);
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			BlockState state = level.getBlockState(pos);
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (seen.size() < MAX_BLOCKS && !seen.contains(next) && isOpen(state, side) && level.isLoaded(next) && isOpen(level.getBlockState(next), side.getOpposite())) {
					this.visit(level, next, group, groups, seen, open);
				}
			}
		}

		return group;
	}

	private void visit(ServerLevel level, BlockPos pos, Group group, Map<BlockPos, Group> groups, Set<BlockPos> seen, ArrayDeque<BlockPos> open) {
		BlockState state = level.getBlockState(pos);
		if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof PowerHolder holder) {
			switch (holder.role()) {
				case USES -> group.users.add(pos);
				case STORES -> group.stores.add(pos);
				case MAKES -> group.makers.add(pos);
			}

			if (!holder.conducts()) {
				seen.add(pos);
				return;
			}
			groups.put(pos, group);
		} else if (!state.is(CONDUCTS) && !(state.getBlock() instanceof CableBlock) && !pos.equals(this.from)) {
			return;
		}

		seen.add(pos);
		open.add(pos);
	}
}
