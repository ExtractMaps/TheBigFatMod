package com.extractmaps.bigfatmod.fluid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Pipes hold nothing. What goes in at one end is in the machines at the other ends right away. */
public final class FluidPipes {
	/** Longest network, in pipes. Further ones are not reached. */
	public static final int MAX_PIPES = 256;

	private FluidPipes() {
	}

	/** Everything that holds fluid and can be reached through the given side of a block, either directly or through pipes. */
	public static List<Storage<FluidVariant>> reach(Level level, BlockPos from, Direction side) {
		List<Storage<FluidVariant>> found = new ArrayList<>();
		BlockPos first = from.relative(side);
		if (!level.isLoaded(first)) {
			return found;
		}

		BlockState firstState = level.getBlockState(first);
		if (!(firstState.getBlock() instanceof FluidConnector connector)) {
			addStorage(level, first, side.getOpposite(), found);
			return found;
		} else if (!connector.joins(firstState, side.getOpposite()) || !connector.letsThrough(firstState, side.getOpposite())) {
			return found;
		}

		Set<BlockPos> seen = new HashSet<>(Set.of(first));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(first));
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			BlockState state = level.getBlockState(pos);
			FluidConnector pipe = (FluidConnector)state.getBlock();
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				if (next.equals(from) || !pipe.joins(state, direction) || !level.isLoaded(next)) {
					continue;
				}

				BlockState nextState = level.getBlockState(next);
				Direction back = direction.getOpposite();
				if (nextState.getBlock() instanceof FluidConnector other) {
					if (other.joins(nextState, back) && other.letsThrough(nextState, back) && seen.size() < MAX_PIPES && seen.add(next)) {
						open.add(next);
					}
				} else {
					addStorage(level, next, back, found);
				}
			}
		}

		return found;
	}

	private static void addStorage(Level level, BlockPos pos, Direction side, List<Storage<FluidVariant>> found) {
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
		if (storage != null) {
			found.add(storage);
		}
	}

	/**
	 * Shares an amount out evenly.
	 *
	 * @param step only whole multiples of this are moved
	 * @return how much went out
	 */
	public static long share(List<Storage<FluidVariant>> targets, FluidVariant fluid, long amount, long step) {
		long left = amount;
		for (int i = 0; i < targets.size() && left >= step; i++) {
			long part = Math.max(step, left / (targets.size() - i));
			left -= give(targets.get(i), fluid, part - part % step, step);
		}

		// What some had no room for goes to the others.
		for (int i = 0; i < targets.size() && left >= step; i++) {
			left -= give(targets.get(i), fluid, left - left % step, step);
		}

		return amount - left;
	}

	private static long give(Storage<FluidVariant> target, FluidVariant fluid, long amount, long step) {
		long room;
		try (Transaction attempt = Transaction.openOuter()) {
			room = target.insert(fluid, amount, attempt);
		}

		long whole = room - room % step;
		if (whole == 0) {
			return 0;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			if (target.insert(fluid, whole, transaction) != whole) {
				return 0;
			}

			transaction.commit();
			return whole;
		}
	}
}
