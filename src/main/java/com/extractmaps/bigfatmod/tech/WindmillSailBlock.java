package com.extractmaps.bigfatmod.tech;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cloth on a frame, standing in the same plane as a windmill hub. While it belongs to a working windmill the block itself
 * is invisible, and the hub draws it at the angle it has turned to. It stays in place, so it can always be broken again.
 */
public class WindmillSailBlock extends Block {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final BooleanProperty ATTACHED = BlockStateProperties.ATTACHED;
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(
		Direction.Axis.X, Block.box(6, 0, 0, 10, 16, 16), Direction.Axis.Z, Block.box(0, 0, 6, 16, 16, 10)
	);

	public WindmillSailBlock(BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(ATTACHED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, ATTACHED);
	}

	/** Continues the hub or sail it is placed against. Elsewhere it faces the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
		boolean windmill = clicked.getBlock() instanceof WindmillSailBlock || clicked.getBlock() instanceof WindmillHubBlock;
		return this.defaultBlockState().setValue(AXIS, windmill ? clicked.getValue(AXIS) : context.getHorizontalDirection().getAxis());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(ATTACHED) ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return WaterWheelBlock.rotateAxis(state, AXIS, rotation);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
