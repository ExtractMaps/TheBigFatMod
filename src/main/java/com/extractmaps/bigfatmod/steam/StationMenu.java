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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** The slots of a station's screen, and the numbers it shows. */
public class StationMenu extends AbstractContainerMenu {
	public static final int SLOT_Y = 42;
	public static final int OUTPUT_X = 126;
	public static final int STEPS = 1000;
	/** Amounts are sent in steps of this many to a bucket, because the game sends small numbers only. */
	public static final int PER_BUCKET = 90;

	// What the numbers mean. The two fluids take three each: which one, how much, and how full out of STEPS.
	static final int DATA_PROGRESS = 0;
	static final int DATA_STATUS = 1;
	static final int DATA_EXTRA = 2;
	static final int DATA_FLUID = 3;
	static final int DATA_COUNT = 9;

	/** Button numbers up to this choose a mould. */
	public static final int BUTTON_EMPTY = 10;

	private final Station station;
	private final Container container;
	private final ContainerData data;
	private final Level level;
	private final StationBlockEntity entity;

	public StationMenu(Station station, int containerId, Inventory inventory) {
		this(station, containerId, inventory, new SimpleContainer(station.slots()), new SimpleContainerData(DATA_COUNT), null);
	}

	StationMenu(Station station, int containerId, Inventory inventory, Container container, ContainerData data, StationBlockEntity entity) {
		super(station.menu(), containerId);
		this.station = station;
		this.container = container;
		this.data = data;
		this.entity = entity;
		this.level = inventory.player.level();
		for (int i = 0; i < station.inputs(); i++) {
			this.addSlot(new Slot(container, i, inputX(station, i), SLOT_Y, Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return stack.isEmpty() || station.accepts(StationMenu.this.level, stack);
				}
			});
		}

		if (station.hasOutput()) {
			this.addSlot(new Slot(container, station.inputs(), OUTPUT_X, SLOT_Y, Slot.Section.RESULT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}
			});
		}

		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlots(data);
	}

	public static int inputX(Station station, int slot) {
		return switch (station) {
			case FIREBOX -> 80;
			case CRUCIBLE -> 16 + slot * 18;
			default -> 34;
		};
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

	/** Mould of a casting table, or steam in millibuckets a tick of a boiler. */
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
	public boolean clickMenuButton(Player player, int button) {
		return this.entity != null && this.entity.pressButton(button);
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
			moved = this.moveItemStackTo(stack, inventoryStart, end, slotIndex >= this.station.inputs());
		} else if (this.station.accepts(this.level, stack)) {
			moved = this.moveItemStackTo(stack, 0, this.station.inputs(), false);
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
