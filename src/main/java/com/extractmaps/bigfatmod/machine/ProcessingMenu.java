package com.extractmaps.bigfatmod.machine;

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

/** The slots of a machine's screen, and the numbers it shows. */
public class ProcessingMenu extends AbstractContainerMenu {
	public static final int SLOT_Y = 42;
	public static final int INPUT_X = 34;
	public static final int OUTPUT_X = 126;
	private static final int SLOT_SIZE = 18;
	/** What {@link #progress()} counts up to. */
	public static final int PROGRESS_STEPS = 1000;
	public static final int OVERLOADED = 1;
	public static final int JAMMED = 2;
	static final int DATA_PROGRESS = 0;
	static final int DATA_SPEED = 1;
	static final int DATA_PROBLEM = 2;
	static final int DATA_COUNT = 3;

	private final Machine machine;
	private final Container container;
	private final ContainerData data;
	private final Level level;
	private final int inventoryStart;

	public ProcessingMenu(Machine machine, int containerId, Inventory inventory) {
		this(machine, containerId, inventory, new SimpleContainer(machine.inputs() + 1), new SimpleContainerData(DATA_COUNT));
	}

	ProcessingMenu(Machine machine, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(machine.menu(), containerId);
		this.machine = machine;
		this.container = container;
		this.data = data;
		this.level = inventory.player.level();
		this.inventoryStart = machine.inputs() + 1;
		for (int i = 0; i < machine.inputs(); i++) {
			// One input stands next to the arrow. Four form a square that ends there.
			int x = machine.inputs() == 1 ? INPUT_X : INPUT_X - SLOT_SIZE + i % 2 * SLOT_SIZE;
			int y = machine.inputs() == 1 ? SLOT_Y : SLOT_Y - SLOT_SIZE + i / 2 * SLOT_SIZE;
			this.addSlot(new Slot(container, i, x, y, Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					// Empty is fine: other mods ask this to find out whether an empty slot may be filled.
					return stack.isEmpty() || machine.recipes().uses(ProcessingMenu.this.level, stack);
				}
			});
		}

		this.addSlot(new Slot(container, machine.output(), OUTPUT_X, SLOT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlots(data);
	}

	public Machine machine() {
		return this.machine;
	}

	/** How far the current item is, from 0 to {@link #PROGRESS_STEPS}. */
	public int progress() {
		return this.data.get(DATA_PROGRESS);
	}

	/** Speed in whole RPM. */
	public int speed() {
		return this.data.get(DATA_SPEED);
	}

	/** {@link #OVERLOADED}, {@link #JAMMED} or 0. */
	public int problem() {
		return this.data.get(DATA_PROBLEM);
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
		boolean moved;
		int hotbarStart = this.inventoryStart + 27;
		int end = hotbarStart + 9;
		if (slotIndex < this.inventoryStart) {
			moved = this.moveItemStackTo(stack, this.inventoryStart, end, slotIndex == this.machine.output());
		} else if (this.machine.recipes().uses(this.level, stack)) {
			moved = this.moveItemStackTo(stack, 0, this.machine.inputs(), false);
		} else if (slotIndex < hotbarStart) {
			moved = this.moveItemStackTo(stack, hotbarStart, end, false);
		} else {
			moved = this.moveItemStackTo(stack, this.inventoryStart, hotbarStart, false);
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
