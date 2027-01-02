package com.extractmaps.bigfatmod.tool;

import net.minecraft.util.Prediction;
import com.extractmaps.bigfatmod.BigFatMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Turns our blocks, and picks them up at once while sneaking. */
public class WrenchItem extends Item implements BlockTool {
	public WrenchItem(Item.Properties properties) {
		super(properties);
	}

	private static @Nullable Property<?> direction(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property.getName().equals("facing") || property.getName().equals("axis")) {
				return property;
			}
		}
		return null;
	}

	@Override
	public boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit) {
		BlockState state = level.getBlockState(hit.getBlockPos());
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(BigFatMod.MOD_ID)
			&& state.getDestroySpeed(level, hit.getBlockPos()) >= 0
			&& (player.isShiftKeyDown() ? !state.requiresCorrectToolForDrops() : direction(state) != null);
	}

	@Override
	public void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
		ServerLevel level = player.level();
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (!player.isShiftKeyDown()) {
			level.setBlock(pos, Block.updateFromNeighbourShapes(state.cycle(direction(state)), level, pos), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
			return;
		}
		BlockEntity entity = level.getBlockEntity(pos);
		if (!player.isCreative()) {
			for (ItemStack drop : Block.getDrops(state, level, pos, entity, player, stack)) {
				if (!player.getInventory().add(drop)) {
					player.drop(drop, false, Prediction.SERVER_ONLY);
				}
			}
		}
		RepairMemory.forget(level, pos);
		level.removeBlock(pos, false);
		level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.2F);
	}
}
