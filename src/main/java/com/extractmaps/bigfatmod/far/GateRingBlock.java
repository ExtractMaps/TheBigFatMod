package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.network.NetworkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Sixteen of these in an upright square of 5 by 5 make a quantum gate. */
public class GateRingBlock extends NetworkBlock {
	public GateRingBlock(BlockBehaviour.Properties properties) {
		super(GateBlockEntity::new, properties);
	}

	/** Every block of the ring opens the same screen. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GateBlockEntity gate) {
			player.openMenu(gate.heart());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		GateSurfaceBlock.removeAround(level, pos);
	}
}
