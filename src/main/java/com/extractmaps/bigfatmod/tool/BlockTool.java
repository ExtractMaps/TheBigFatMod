package com.extractmaps.bigfatmod.tool;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** A tool that is used on blocks before they can open their screen. */
public interface BlockTool {
	/** Whether it does something with this block. Called on both sides. */
	boolean worksOn(Level level, Player player, ItemStack stack, BlockHitResult hit);

	void useOnBlock(ServerPlayer player, ItemStack stack, BlockHitResult hit);

	static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!(stack.getItem() instanceof BlockTool tool) || player.isSpectator() || !tool.worksOn(level, player, stack, hit)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer serverPlayer && player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack) && level.mayInteract(player, hit.getBlockPos())) {
				tool.useOnBlock(serverPlayer, stack, hit);
			}
			return InteractionResult.SUCCESS;
		});
	}
}
