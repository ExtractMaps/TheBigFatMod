package com.extractmaps.bigfatmod.fluid;

import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Joins up with pipes, and with everything that holds fluid. */
public class PipeBlock extends Block implements FluidConnector {
	public static final Map<Direction, BooleanProperty> SIDES = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
	private static final VoxelShape MIDDLE = Block.box(5, 5, 5, 11, 11, 11);
	private static final Map<Direction, VoxelShape> ARMS = Map.of(
		Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11), Direction.UP, Block.box(5, 11, 5, 11, 16, 11),
		Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5), Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16),
		Direction.WEST, Block.box(0, 5, 5, 5, 11, 11), Direction.EAST, Block.box(11, 5, 5, 16, 11, 11)
	);

	public PipeBlock(BlockBehaviour.Properties properties) {
		super(properties);
		BlockState state = this.stateDefinition.any();
		for (BooleanProperty side : SIDES.values()) {
			state = state.setValue(side, false);
		}

		this.registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		SIDES.values().forEach(builder::add);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState();
		for (Direction side : Direction.values()) {
			state = state.setValue(SIDES.get(side), joinsNeighbor(context.getLevel(), context.getClickedPos(), side));
		}

		return state;
	}

	@Override
	protected BlockState updateShape(
		BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighborPos, BlockState neighborState, RandomSource random
	) {
		return level instanceof Level full ? state.setValue(SIDES.get(side), joinsNeighbor(full, pos, side)) : state;
	}

	private static boolean joinsNeighbor(Level level, BlockPos pos, Direction side) {
		BlockPos next = pos.relative(side);
		BlockState state = level.getBlockState(next);
		Direction back = side.getOpposite();
		return state.getBlock() instanceof FluidConnector other ? other.joins(state, back) : FluidStorage.SIDED.find(level, next, back) != null;
	}

	/** Two pipes side by side always join, also while one of them has not been told yet. */
	@Override
	public boolean joins(BlockState state, Direction side) {
		return true;
	}

	@Override
	public boolean letsThrough(BlockState state, Direction side) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape shape = MIDDLE;
		for (Direction side : Direction.values()) {
			if (state.getValue(SIDES.get(side))) {
				shape = Shapes.or(shape, ARMS.get(side));
			}
		}

		return shape;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
