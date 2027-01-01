package com.extractmaps.bigfatmod.network;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A screen with some slots of a block, and the player's own below them. Shift-clicking moves items from one to the other. */
public abstract class SlotsMenu extends AbstractContainerMenu {
	protected final Container container;

	protected SlotsMenu(@Nullable MenuType<?> type, int containerId, Container container) {
		super(type, containerId);
		this.container = container;
	}

	/** A slot that only takes what the container takes there. */
	protected Slot filtered(int index, int x, int y) {
		return new Slot(this.container, index, x, y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return this.container.canPlaceItem(this.getContainerSlot(), stack);
			}
		};
	}

	/** Where the slots that shift-clicking fills end. The player's own slots start after all slots of the block. */
	protected abstract int inputs();

	protected abstract int ownSlots();

	protected void addInventory(Inventory inventory, int y) {
		this.addStandardInventorySlots(inventory, 8, y);
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem() || slotIndex >= this.inputs() && slotIndex < this.ownSlots() && !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int start = this.ownSlots();
		int hotbar = start + 27;
		boolean moved = slotIndex < start
			? this.moveItemStackTo(stack, start, hotbar + 9, true)
			: this.moveItemStackTo(stack, 0, this.inputs(), false)
				|| (slotIndex < hotbar ? this.moveItemStackTo(stack, hotbar, hotbar + 9, false) : this.moveItemStackTo(stack, start, hotbar, false));
		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		slot.onTake(player, stack);
		return before;
	}
}
