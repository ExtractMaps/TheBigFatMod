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
	/** How many pixels thinner than a block it is on every side. */
	public static final int INSET = 4;
	private static final VoxelShape MIDDLE = Block.box(4, 4, 4, 12, 12, 12);
	private static final Map<Direction, VoxelShape> ARMS = Map.of(
		Direction.DOWN, Block.box(4, 0, 4, 12, 4, 12), Direction.UP, Block.box(4, 12, 4, 12, 16, 12),
		Direction.NORTH, Block.box(4, 4, 0, 12, 12, 4), Direction.SOUTH, Block.box(4, 4, 12, 12, 12, 16),
		Direction.WEST, Block.box(0, 4, 4, 4, 12, 12), Direction.EAST, Block.box(12, 4, 4, 16, 12, 12)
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

	/** Whether there is something on this side that fluid can go to or come from. */
	static boolean joinsNeighbor(Level level, BlockPos pos, Direction side) {
		BlockPos next = pos.relative(side);
		BlockState state = level.getBlockState(next);
		Direction back = side.getOpposite();
		return state.getBlock() instanceof FluidConnector other ? other.joins(state, back) : FluidStorage.SIDED.find(level, next, back) != null;
	}

	/** The line that something between pipes should follow: the preferred one, unless only others have something to join. */
	static Direction.Axis lineAt(BlockPlaceContext context, Direction.Axis preferred) {
		for (Direction.Axis axis : new Direction.Axis[] {preferred, Direction.Axis.X, Direction.Axis.Z, Direction.Axis.Y}) {
			for (Direction side : axis.getDirections()) {
				if (joinsNeighbor(context.getLevel(), context.getClickedPos(), side)) {
					return axis;
				}
			}
		}

		return preferred;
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
