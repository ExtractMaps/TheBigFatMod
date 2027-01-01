package com.extractmaps.bigfatmod.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A block that belongs to a network. It joins cables, and also other parts that touch it. */
public interface NetworkPart {
	/** Whether the network goes through this side of the block. */
	boolean joinsNetwork(BlockState state, Direction side);

	/** Has to be called from {@code onPlace}. */
	static void placed(BlockState state, Level level, BlockPos pos, BlockState before) {
		if (level instanceof ServerLevel serverLevel && !before.is(state.getBlock())) {
			NetworkManager.of(serverLevel).changed(pos);
		}
	}
}
