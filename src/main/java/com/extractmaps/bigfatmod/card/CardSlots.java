package com.extractmaps.bigfatmod.card;

import java.util.Map;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Slots for upgrade cards. Each device takes only the cards that do something for it. */
public class CardSlots extends SimpleContainer {
	/** How many of each card fit. */
	private final Map<Card, Integer> limits;
	private final Runnable onChange;

	public CardSlots(int size, Map<Card, Integer> limits, Runnable onChange) {
		super(size);
		this.limits = limits;
		this.onChange = onChange;
	}

	public int count(Card card) {
		int count = 0;
		for (ItemStack stack : this.items) {
			count += Card.of(stack) == card ? 1 : 0;
		}

		return count;
	}

	public boolean has(Card card) {
		return this.count(card) > 0;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		Card card = Card.of(stack);
		return card != null && this.count(card) - (Card.of(this.getItem(slot)) == card ? 1 : 0) < this.limits.getOrDefault(card, 0);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.onChange.run();
	}

	/** A slot for one of the cards on a screen. */
	public Slot slot(int index, int x, int y) {
		return new Slot(this, index, x, y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return CardSlots.this.canPlaceItem(this.getContainerSlot(), stack);
			}
		};
	}

	public void load(ValueInput input) {
		this.items.clear();
		ContainerHelper.loadAllItems(input.childOrEmpty("cards"), this.items);
	}

	public void write(ValueOutput output) {
		ContainerHelper.saveAllItems(output.child("cards"), this.items);
	}
}
