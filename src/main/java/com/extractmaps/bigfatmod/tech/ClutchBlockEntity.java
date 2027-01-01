package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class ClutchBlockEntity extends RotationBlockEntity {
	public ClutchBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CLUTCH, pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return !this.getBlockState().getValue(ClutchBlock.POWERED) && side.getAxis() == this.getBlockState().getValue(ClutchBlock.AXIS);
	}

	@Override
	public Component status() {
		return this.getBlockState().getValue(ClutchBlock.POWERED) ? Component.translatable("message.bigfatmod.clutch.released") : super.status();
	}
}
