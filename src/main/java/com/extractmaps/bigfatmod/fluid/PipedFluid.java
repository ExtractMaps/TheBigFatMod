package com.extractmaps.bigfatmod.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A fluid that only exists inside machines and pipes, and never as a block in the world. */
public class PipedFluid extends Fluid {
	public PipedFluid() {
		super(Fluid.Properties.of());
	}

	@Override
	protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
		return true;
	}

	@Override
	protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState fluidState) {
		return Vec3.ZERO;
	}

	@Override
	public int getTickDelay(LevelReader level) {
		return 0;
	}

	@Override
	public float getHeight(FluidState fluidState, BlockGetter level, BlockPos pos) {
		return 0.0F;
	}

	@Override
	public float getOwnHeight(FluidState fluidState) {
		return 0.0F;
	}

	@Override
	protected BlockState createLegacyBlock(FluidState fluidState) {
		return Blocks.AIR.defaultBlockState();
	}

	@Override
	public boolean isSource(FluidState fluidState) {
		return true;
	}

	@Override
	public boolean isFalling(FluidState fluidState) {
		return false;
	}

	@Override
	public int getAmount(FluidState fluidState) {
		return 8;
	}

	@Override
	public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}
}
