package com.extractmaps.bigfatmod.steam;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** The slots of a station's screen, and the numbers it shows. */
public class StationMenu extends AbstractContainerMenu {
	public static final int SLOT_X = 80;
	public static final int SLOT_Y = 42;
	public static final int STEPS = 1000;
	/** Amounts are sent in steps of this many to a bucket, because the game sends small numbers only. */
	public static final int PER_BUCKET = 90;

	// What the numbers mean. The two fluids take three each: which one, how much, and how full out of STEPS.
	static final int DATA_PROGRESS = 0;
	static final int DATA_STATUS = 1;
	static final int DATA_EXTRA = 2;
	static final int DATA_FLUID = 3;
	static final int DATA_COUNT = 9;

	private final Station station;
	private final Container container;
	private final ContainerData data;

	public StationMenu(Station station, int containerId, Inventory inventory) {
		this(station, containerId, inventory, new SimpleContainer(station.slots()), new SimpleContainerData(DATA_COUNT));
	}

	StationMenu(Station station, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(station.menu(), containerId);
		this.station = station;
		this.container = container;
		this.data = data;
		for (int i = 0; i < station.slots(); i++) {
			this.addSlot(new Slot(container, i, SLOT_X, SLOT_Y, Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return stack.isEmpty() || station.accepts(stack);
				}
			});
		}

		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlots(data);
	}

	public Station station() {
		return this.station;
	}

	/** From 0 to {@link #STEPS}. */
	public int progress() {
		return this.data.get(DATA_PROGRESS);
	}

	/** Each station has its own list of these. */
	public int status() {
		return this.data.get(DATA_STATUS);
	}

	/** Steam in millibuckets a tick of a boiler. */
	public int extra() {
		return this.data.get(DATA_EXTRA);
	}

	public Fluid fluid(int tank) {
		return BuiltInRegistries.FLUID.byId(this.data.get(DATA_FLUID + tank * 3));
	}

	/** In steps of {@link #PER_BUCKET}. */
	public int amount(int tank) {
		return this.data.get(DATA_FLUID + tank * 3 + 1);
	}

	/** From 0 to {@link #STEPS}. */
	public int fill(int tank) {
		return this.data.get(DATA_FLUID + tank * 3 + 2);
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int inventoryStart = this.station.slots();
		int hotbarStart = inventoryStart + 27;
		int end = hotbarStart + 9;
		boolean moved;
		if (slotIndex < inventoryStart) {
			moved = this.moveItemStackTo(stack, inventoryStart, end, false);
		} else if (this.station.accepts(stack)) {
			moved = this.moveItemStackTo(stack, 0, this.station.slots(), false);
		} else if (slotIndex < hotbarStart) {
			moved = this.moveItemStackTo(stack, hotbarStart, end, false);
		} else {
			moved = this.moveItemStackTo(stack, inventoryStart, hotbarStart, false);
		}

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
