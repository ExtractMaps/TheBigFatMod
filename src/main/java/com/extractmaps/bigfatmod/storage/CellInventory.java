package com.extractmaps.bigfatmod.storage;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Slots for cells. It opens the cells in them, and makes sure that an item which leaves knows what is in it. */
public class CellInventory implements Container {
	private final BlockEntity owner;
	private final Runnable onSwap;
	private final Runnable onContents;
	private final NonNullList<ItemStack> items;
	private final @Nullable CellStock[] stocks;

	/**
	 * @param onSwap called after a cell was put in or taken out
	 * @param onContents called after the contents of a cell changed
	 */
	public CellInventory(BlockEntity owner, int size, Runnable onSwap, Runnable onContents) {
		this.owner = owner;
		this.onSwap = onSwap;
		this.onContents = onContents;
		this.items = NonNullList.withSize(size, ItemStack.EMPTY);
		this.stocks = new CellStock[size];
	}

	/** Null if there is no cell in the slot. */
	public @Nullable CellStock stock(int slot) {
		if (this.stocks[slot] == null && !this.items.get(slot).isEmpty()) {
			this.stocks[slot] = CellStock.open(this.items.get(slot));
			if (this.stocks[slot] != null) {
				this.stocks[slot].watch(key -> this.onContents.run());
			}
		}

		return this.stocks[slot];
	}

	private void save(int slot) {
		if (this.stocks[slot] != null) {
			this.stocks[slot].save();
		}
	}

	private void saveAll() {
		for (int slot = 0; slot < this.stocks.length; slot++) {
			this.save(slot);
		}
	}

	@Override
	public int getContainerSize() {
		return this.items.size();
	}

	@Override
	public boolean isEmpty() {
		return this.items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		this.save(slot);
		return this.items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		this.save(slot);
		ItemStack removed = ContainerHelper.removeItem(this.items, slot, count);
		if (!removed.isEmpty()) {
			this.stocks[slot] = null;
			this.onSwap.run();
		}

		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		this.save(slot);
		ItemStack taken = ContainerHelper.takeItem(this.items, slot);
		this.stocks[slot] = null;
		this.onSwap.run();
		return taken;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		this.save(slot);
		this.stocks[slot] = null;
		this.items.set(slot, stack);
		this.onSwap.run();
	}

	/** Screens also change items directly and call this afterwards, so the cells are opened again. */
	@Override
	public void setChanged() {
		this.saveAll();
		java.util.Arrays.fill(this.stocks, null);
		this.onSwap.run();
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return stack.getItem() instanceof CellItem;
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this.owner, player);
	}

	@Override
	public void clearContent() {
		this.items.clear();
		java.util.Arrays.fill(this.stocks, null);
	}

	public void load(ValueInput input) {
		this.clearContent();
		ContainerHelper.loadAllItems(input, this.items);
	}

	public void write(ValueOutput output) {
		this.saveAll();
		ContainerHelper.saveAllItems(output, this.items);
	}
}
