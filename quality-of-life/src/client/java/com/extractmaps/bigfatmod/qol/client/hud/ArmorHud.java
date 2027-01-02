package com.extractmaps.bigfatmod.qol.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

/** What the player wears and holds with the uses that are left, and the arrows for a bow. */
public final class ArmorHud implements HudPart.Content {
	private static final EquipmentSlot[] SLOTS = {
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
	};
	private static final int COLUMN = 19;

	/** @param count what stands below it */
	private record Entry(ItemStack stack, int count, int color) {
	}

	private final List<Entry> entries = new ArrayList<>();

	@Override
	public int[] measure(Minecraft client, boolean example) {
		this.entries.clear();
		Player player = client.player;
		if (!player.isSpectator()) {
			boolean shoots = false;
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = player.getItemBySlot(slot);
				this.add(stack);
				shoots |= stack.getItem() instanceof ProjectileWeaponItem;
			}
			if (shoots) {
				this.addArrows(player);
			}
		}
		if (this.entries.isEmpty() && example) {
			for (var item : List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_PICKAXE)) {
				this.add(new ItemStack(item));
			}
		}
		return this.entries.isEmpty() ? null : new int[] {this.entries.size() * COLUMN + 1, 27};
	}

	private void add(ItemStack stack) {
		if (stack.isDamageableItem()) {
			int left = stack.getMaxDamage() - stack.getDamageValue();
			this.entries.add(new Entry(stack, left, Small.leftColor((float)left / stack.getMaxDamage())));
		}
	}

	private void addArrows(Player player) {
		ItemStack arrow = ItemStack.EMPTY;
		int count = 0;
		for (ItemStack stack : player.getInventory()) {
			if (stack.is(ItemTags.ARROWS)) {
				arrow = arrow.isEmpty() ? stack : arrow;
				count += stack.getCount();
			}
		}
		this.entries.add(new Entry(arrow.isEmpty() ? new ItemStack(Items.ARROW) : arrow, count, count == 0 ? Small.RED : Small.WHITE));
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		graphics.fill(0, 0, this.entries.size() * COLUMN + 1, 27, 0x80000000);
		for (int i = 0; i < this.entries.size(); i++) {
			Entry entry = this.entries.get(i);
			graphics.fakeItem(entry.stack, 2 + i * COLUMN, 2);
			Small.text(graphics, client.font, Integer.toString(entry.count), 10 + i * COLUMN, 20, entry.color, 0.5F);
		}
	}
}
