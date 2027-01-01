package com.extractmaps.bigfatmod.fluid;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** A block that fluid passes through without staying there. */
public interface FluidConnector {
	/** Whether a pipe on this side joins up with the block. */
	boolean joins(BlockState state, Direction side);

	/** Whether fluid that comes in on this side can go out on the others that join. */
	boolean letsThrough(BlockState state, Direction side);
}
