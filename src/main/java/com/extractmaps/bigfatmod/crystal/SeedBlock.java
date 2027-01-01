package com.extractmaps.bigfatmod.crystal;

import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** Novium crystals grow on all of its sides, until it is worn out. */
public class SeedBlock extends Block {
	/** It loses a step about once in this many growths. Each crystal takes four. */
	private static final int WEAR_CHANCE = 24;

	private final Supplier<Block> next;
	private final boolean wears;

	/** @param next what it turns into when it wears. One that never wears gives itself. */
	public SeedBlock(Supplier<Block> next, boolean wears, BlockBehaviour.Properties properties) {
		super(properties.randomTicks());
		this.next = next;
		this.wears = wears;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (grow(level, pos, Util.getRandom(Direction.values(), random)) && this.wears && random.nextInt(WEAR_CHANCE) == 0) {
			level.setBlockAndUpdate(pos, this.next.get().defaultBlockState());
		}
	}

	/** Lets the crystal on one side grow a step. Returns whether there was room for it. */
	public static boolean grow(ServerLevel level, BlockPos pos, Direction side) {
		BlockPos target = pos.relative(side);
		BlockState before = level.getBlockState(target);
		List<Block> steps = ModBlocks.CRYSTAL_STEPS;
		int step = steps.indexOf(before.getBlock());
		boolean grows = step < 0 ? BuddingAmethystBlock.canClusterGrowAtState(before) : step < steps.size() - 1 && before.getValue(AmethystClusterBlock.FACING) == side;
		if (!grows) {
			return false;
		}

		level.setBlockAndUpdate(
			target,
			steps.get(step + 1)
				.defaultBlockState()
				.setValue(AmethystClusterBlock.FACING, side)
				.setValue(AmethystClusterBlock.WATERLOGGED, before.getFluidState().isSourceOfType(Fluids.WATER))
		);
		return true;
	}
}
