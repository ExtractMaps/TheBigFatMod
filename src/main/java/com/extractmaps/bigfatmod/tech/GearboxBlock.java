package com.extractmaps.bigfatmod.tech;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Passes rotation on to all six sides, so that it can go around corners. */
public class GearboxBlock extends BaseEntityBlock {
	public GearboxBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GearboxBlockEntity(pos, state);
	}
}
