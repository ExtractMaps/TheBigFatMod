package com.extractmaps.bigfatmod.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;

/** A dry stone wall of about half a block, which players can hop over. */
public class LowWallBlock extends CrossCollisionBlock {
	public LowWallBlock(BlockBehaviour.Properties properties) {
		super(8.0F, 11.0F, 8.0F, 10.0F, 10.0F, properties);
		registerDefaultState(
			stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false).setValue(WATERLOGGED, false)
		);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean water = context.getClickedFluidState().isSourceOfType(Fluids.WATER);
		return connect(defaultBlockState(), context.getLevel(), context.getClickedPos()).setValue(WATERLOGGED, water);
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random
	) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}

		return side.getAxis().isHorizontal()
			? state.setValue(PROPERTY_BY_DIRECTION.get(side), connectsTo(level, neighborPos, neighbor, side))
			: super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos neighbor = pos.relative(side);
			state = state.setValue(PROPERTY_BY_DIRECTION.get(side), connectsTo(level, neighbor, level.getBlockState(neighbor), side));
		}

		return state;
	}

	private boolean connectsTo(BlockGetter level, BlockPos pos, BlockState neighbor, Direction side) {
		return neighbor.is(this) || neighbor.getBlock() instanceof HedgeBlock
			|| neighbor.getBlock() instanceof FenceGateBlock && FenceGateBlock.connectsToDirection(neighbor, side.getClockWise())
			|| !isExceptionForConnection(neighbor) && neighbor.isFaceSturdy(level, pos, side.getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, WEST, SOUTH, WATERLOGGED);
	}
}
