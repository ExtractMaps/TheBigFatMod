package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.network.NetworkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Counts for the player who placed it. */
public class ChunkAnchorBlock extends NetworkBlock {
	public ChunkAnchorBlock(BlockBehaviour.Properties properties) {
		super(ChunkAnchorBlockEntity::new, properties);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (by instanceof Player player && level.getBlockEntity(pos) instanceof ChunkAnchorBlockEntity anchor) {
			anchor.setOwner(player);
		}
	}
}
