package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class GearboxBlockEntity extends RotationBlockEntity {
	public GearboxBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.GEARBOX, pos, state);
	}

	@Override
	public boolean connectsTo(Direction side) {
		return true;
	}
}
