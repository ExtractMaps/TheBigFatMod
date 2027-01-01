package com.extractmaps.bigfatmod.tech;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A shaft with teeth. Small cogs mesh side by side, and a large cog meshes with small ones at its corners. */
public class CogBlock extends ShaftBlock {
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Map.of(
		Direction.Axis.X, Shapes.or(Block.box(0, 6, 6, 16, 10, 10), Block.box(5, 1, 1, 11, 15, 15)),
		Direction.Axis.Y, Shapes.or(Block.box(6, 0, 6, 10, 16, 10), Block.box(1, 5, 1, 15, 11, 15)),
		Direction.Axis.Z, Shapes.or(Block.box(6, 6, 0, 10, 10, 16), Block.box(1, 1, 5, 15, 15, 11))
	);

	private final boolean large;

	public CogBlock(boolean large, BlockBehaviour.Properties properties) {
		super(properties);
		this.large = large;
	}

	public boolean isLarge() {
		return this.large;
	}

	/** Placed against the teeth of another cog, it turns the same way up so that the two mesh. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = super.getStateForPlacement(context);
		BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
		return clicked.getBlock() instanceof CogBlock ? state.setValue(AXIS, clicked.getValue(AXIS)) : state;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CogBlockEntity(pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}
}
