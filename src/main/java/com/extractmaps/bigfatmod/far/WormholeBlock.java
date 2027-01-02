package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.network.PanelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One end of a wormhole. What touches its front touches the front of the other end. */
public class WormholeBlock extends PanelBlock {
	/** The light that comes out of it. */
	public static final IntegerProperty LIGHT = BlockStateProperties.LEVEL;

	public WormholeBlock(BlockBehaviour.Properties properties) {
		super(WormholeBlockEntity::new, properties);
		this.registerDefaultState(this.defaultBlockState().setValue(LIGHT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIGHT);
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return direction == state.getValue(FACING).getOpposite() && level.getBlockEntity(pos) instanceof WormholeBlockEntity link ? link.signal() : 0;
	}
}
