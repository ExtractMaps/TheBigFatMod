package com.extractmaps.bigfatmod.qol.backpack;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The items of a backpack while someone looks into it. Every change goes into the backpack at once. */
class OpenBackpack extends SimpleContainer {
	private final ItemStack backpack;
	private final Container place;
	private final int slot;
	private final boolean loaded;

	OpenBackpack(ItemStack backpack, Container place, int slot) {
		super(((BackpackItem)backpack.getItem()).rows() * 9);
		this.backpack = backpack;
		this.place = place;
		this.slot = slot;
		backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(this.getItems());
		this.loaded = true;
	}

	/** False once the backpack is not where it was, because then its items are not ours any more. */
	boolean isThere() {
		return !this.backpack.isEmpty() && this.place.getItem(this.slot) == this.backpack;
	}

	boolean isIn(Container container, int containerSlot) {
		return container == this.place && containerSlot == this.slot;
	}

	@Override
	public void setChanged() {
		if (this.loaded && this.isThere()) {
			this.backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.getItems()));
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return stack.getItem().canFitInsideContainerItems();
	}

	@Override
	public boolean stillValid(Player player) {
		return this.isThere();
	}
}
