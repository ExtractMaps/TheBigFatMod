package com.extractmaps.bigfatmod.tech;

import com.extractmaps.bigfatmod.milling.MillingRecipe;
import com.extractmaps.bigfatmod.registry.ModMenus;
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

/** The slots of the millstone's screen, and the numbers it shows. */
public class MillstoneMenu extends AbstractContainerMenu {
	public static final int SLOT_Y = 42;
	public static final int INPUT_X = 34;
	public static final int OUTPUT_X = 126;
	/** What {@link #progress()} counts up to. */
	public static final int PROGRESS_STEPS = 1000;
	static final int DATA_PROGRESS = 0;
	static final int DATA_SPEED = 1;
	static final int DATA_OVERLOADED = 2;
	static final int DATA_COUNT = 3;
	private static final int INVENTORY_START = 2;
	private static final int HOTBAR_START = 29;
	private static final int HOTBAR_END = 38;

	private final Container container;
	private final ContainerData data;
	private final Level level;

	public MillstoneMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(2), new SimpleContainerData(DATA_COUNT));
	}

	MillstoneMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(ModMenus.MILLSTONE, containerId);
		this.container = container;
		this.data = data;
		this.level = inventory.player.level();
		this.addSlot(new Slot(container, MillstoneBlockEntity.INPUT, INPUT_X, SLOT_Y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				// Empty is fine: other mods ask this to find out whether an empty slot may be filled.
				return stack.isEmpty() || MillingRecipe.canGrind(MillstoneMenu.this.level, stack);
			}
		});
		this.addSlot(new Slot(container, MillstoneBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlots(data);
	}

	/** How far the current item is, from 0 to {@link #PROGRESS_STEPS}. */
	public int progress() {
		return this.data.get(DATA_PROGRESS);
	}

	/** Speed in whole RPM. */
	public int speed() {
		return this.data.get(DATA_SPEED);
	}

	public boolean isOverloaded() {
		return this.data.get(DATA_OVERLOADED) != 0;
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
		if (slotIndex < INVENTORY_START) {
			moved = this.moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, slotIndex == MillstoneBlockEntity.OUTPUT);
		} else if (MillingRecipe.canGrind(this.level, stack)) {
			moved = this.moveItemStackTo(stack, MillstoneBlockEntity.INPUT, MillstoneBlockEntity.INPUT + 1, false);
		} else if (slotIndex < HOTBAR_START) {
			moved = this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false);
		} else {
			moved = this.moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);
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
