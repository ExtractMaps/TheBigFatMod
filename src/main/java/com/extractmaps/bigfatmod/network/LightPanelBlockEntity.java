package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Shines while its network has power. */
public class LightPanelBlockEntity extends NetworkDevice {
	public LightPanelBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LIGHT_PANEL, pos, state);
	}

	@Override
	public int powerUse() {
		return 1;
	}

	@Override
	public boolean usesChannel() {
		return false;
	}
}
