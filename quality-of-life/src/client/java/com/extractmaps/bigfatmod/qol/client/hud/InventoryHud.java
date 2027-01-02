package com.extractmaps.bigfatmod.qol.client.hud;

import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The 27 slots above the hotbar, how many of them are free, and how full the backpack is. */
public final class InventoryHud implements HudPart.Content {
	private static final int FIRST = 9;
	private static final int SLOTS = 27;
	private static final float SCALE = 0.75F;

	@Override
	public int[] measure(Minecraft client, boolean example) {
		return client.player.isSpectator() && !example ? null : new int[] {125, 54};
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		Inventory inventory = client.player.getInventory();
		graphics.pose().pushMatrix();
		graphics.pose().scale(SCALE, SCALE);
		graphics.fill(0, 0, 166, 58, 0x70000000);
		int free = 0;
		for (int i = 0; i < SLOTS; i++) {
			int x = 3 + i % 9 * 18;
			int y = 3 + i / 9 * 18;
			graphics.fill(x, y, x + 16, y + 16, 0x40FFFFFF);
			ItemStack stack = inventory.getItem(FIRST + i);
			if (stack.isEmpty()) {
				free++;
			} else {
				graphics.fakeItem(stack, x, y);
				graphics.itemDecorations(client.font, stack, x, y);
			}
		}
		graphics.pose().popMatrix();

		Component text = Component.translatable("hud.bigfatmod.free", free);
		ItemStack backpack = backpack(client.player);
		if (backpack.getItem() instanceof BackpackItem item) {
			long used = backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().count();
			text = text.copy().append("   ").append(Component.translatable("hud.bigfatmod.backpack", used, item.rows() * 9));
		}
		Small.text(graphics, client.font, text, 2, 46, 0xFFE0E4E8, 0);
	}

	/** The one that the key for the backpack opens. */
	private static ItemStack backpack(Player player) {
		ItemStack worn = TrinketContainer.of(player).get(TrinketSlot.BACK);
		if (worn.getItem() instanceof BackpackItem) {
			return worn;
		}
		for (ItemStack stack : player.getInventory()) {
			if (stack.getItem() instanceof BackpackItem) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}
}
