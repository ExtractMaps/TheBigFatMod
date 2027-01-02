package com.extractmaps.bigfatmod.qol.backpack;

import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Keeps its items in the same component as a shulker box, so the preview and everything else that knows those works for it too. */
public class BackpackItem extends Item {
	private final int rows;

	public BackpackItem(int rows, Properties properties) {
		super(properties.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
		this.rows = rows;
	}

	public int rows() {
		return this.rows;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			open(serverPlayer, player.getInventory(), hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND);
		}
		return InteractionResult.SUCCESS;
	}

	/** Opens the backpack on the back, or else the first one in the inventory. */
	public static void openFirst(ServerPlayer player) {
		if (player.isSpectator() || player.isDeadOrDying()) {
			return;
		}
		TrinketContainer worn = TrinketContainer.of(player);
		if (worn.get(TrinketSlot.BACK).getItem() instanceof BackpackItem) {
			open(player, worn, TrinketSlot.BACK.ordinal());
			return;
		}
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i).getItem() instanceof BackpackItem) {
				open(player, player.getInventory(), i);
				return;
			}
		}
		player.sendOverlayMessage(Component.translatable("message.bigfatmod.no_backpack"));
	}

	private static void open(ServerPlayer player, Container place, int slot) {
		ItemStack stack = place.getItem(slot);
		if (stack.getItem() instanceof BackpackItem) {
			player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new BackpackMenu(id, inventory, new OpenBackpack(stack, place, slot)), stack.getHoverName()));
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.7F, 1.1F);
		}
	}

	/** No backpacks in backpacks or shulker boxes. */
	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	@Override
	public void onDestroyed(ItemEntity entity) {
		ItemContainerContents contents = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		if (contents != null) {
			ItemUtils.onContainerDestroyed(entity, contents.nonEmptyItemCopyStream());
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("tooltip.bigfatmod.backpack", this.rows * 9, Component.keybind("key.bigfatmod.backpack")).withStyle(ChatFormatting.GRAY));
	}
}
