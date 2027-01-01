package com.extractmaps.bigfatmod.logistics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Gives its signal to every side, and through the block in front of it. */
public class LevelSensorBlock extends ArmBlock {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public LevelSensorBlock(BlockBehaviour.Properties properties) {
		super(LevelSensorBlockEntity::new, 6, 10, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return direction == state.getValue(FACING).getOpposite() ? state.getSignal(level, pos, direction) : 0;
	}

	static void tellNeighbors(Level level, BlockPos pos, BlockState state) {
		level.updateNeighborsAt(pos, state.getBlock());
		level.updateNeighborsAt(pos.relative(state.getValue(FACING)), state.getBlock());
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		if (state.getValue(POWERED)) {
			tellNeighbors(level, pos, state);
		}
	}
}
