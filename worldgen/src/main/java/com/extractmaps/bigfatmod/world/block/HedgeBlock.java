package com.extractmaps.bigfatmod.world.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A trimmed hedge. Like a fence, it is too high to jump over, so it keeps animals in. */
public class HedgeBlock extends Block {
	private static final VoxelShape COLLISION = Block.column(16.0, 0.0, 24.0);

	public HedgeBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return COLLISION;
	}

	@Override
	protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
		return neighbor.getBlock() instanceof HedgeBlock || super.skipRendering(state, neighbor, direction);
	}
}
