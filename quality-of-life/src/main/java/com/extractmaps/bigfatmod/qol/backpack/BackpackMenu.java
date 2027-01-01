package com.extractmaps.bigfatmod.qol.backpack;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Looks like a chest to the player, so it needs no screen of its own. */
public class BackpackMenu extends ChestMenu {
	private final OpenBackpack items;

	BackpackMenu(int id, Inventory inventory, OpenBackpack items) {
		super(type(items.getContainerSize() / 9), id, inventory, items, items.getContainerSize() / 9);
		this.items = items;
		for (int i = 0; i < items.getContainerSize(); i++) {
			Slot chest = this.slots.get(i);
			Slot slot = new ShulkerBoxSlot(items, i, chest.x, chest.y);
			slot.index = i;
			this.slots.set(i, slot);
		}
		for (int i = items.getContainerSize(); i < this.slots.size(); i++) {
			Slot old = this.slots.get(i);
			if (items.isIn(old.container, old.getContainerSlot())) {
				Slot locked = new LockedSlot(old);
				locked.index = i;
				this.slots.set(i, locked);
			}
		}
	}

	private static MenuType<ChestMenu> type(int rows) {
		return switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			case 4 -> MenuType.GENERIC_9x4;
			case 5 -> MenuType.GENERIC_9x5;
			default -> MenuType.GENERIC_9x6;
		};
	}

	/** The open backpack itself can't be moved, or its items could be taken twice. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		boolean backpackClicked = slotIndex >= 0 && slotIndex < this.slots.size() && this.items.isIn(this.slots.get(slotIndex).container, this.slots.get(slotIndex).getContainerSlot());
		boolean backpackSwapped = input == ContainerInput.SWAP && this.items.isIn(player.getInventory(), button);
		if (this.items.isThere() && !backpackClicked && !backpackSwapped) {
			super.clicked(slotIndex, button, input, player);
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return this.items.isThere() ? super.quickMoveStack(player, slotIndex) : ItemStack.EMPTY;
	}

	/** The slot with the open backpack, which sorting has to leave alone too. */
	private static class LockedSlot extends Slot {
		LockedSlot(Slot slot) {
			super(slot.container, slot.getContainerSlot(), slot.x, slot.y, slot.getSection());
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}
	}
}
