package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.network.NetworkBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Its drone serves the player who placed it. */
public class DroneDockBlock extends NetworkBlock {
	public DroneDockBlock(BlockBehaviour.Properties properties) {
		super(DroneDockBlockEntity::new, properties);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (by instanceof Player player && level.getBlockEntity(pos) instanceof DroneDockBlockEntity dock) {
			dock.setOwner(player);
		}
	}
}
