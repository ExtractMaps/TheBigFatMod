package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModMenus;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** The machines of the far end. They share one menu, and each has a screen layout of its own. */
public enum FarKind {
	WORMHOLE(8, -1),
	BEACON(6, 84, 12, 24),
	GATE(9, 104, 12, 24),
	FOLDER(8, 94, 26, 36, 134, 36),
	ANCHOR(5, -1),
	STARFORGE(14, 132, 8, 88, 26, 88, 134, 88, 152, 88),
	REALM(8, 146, 8, 42),
	CONNECTOR(9, 104, 181, 8, 181, 26),
	ENGRAVER(1, 84, 12, 22, 134, 50),
	DOCK(5, 110, 8, 42, 26, 42, 44, 42, 62, 42, 80, 42, 98, 42, 116, 42, 134, 42, 152, 42);

	private final int numbers;
	private final int inventoryY;
	private final int[] slots;

	/** @param slots x and y of each */
	FarKind(int numbers, int inventoryY, int... slots) {
		this.numbers = numbers;
		this.inventoryY = inventoryY;
		this.slots = slots;
	}

	public int numbers() {
		return this.numbers;
	}

	public boolean hasInventory() {
		return this.inventoryY >= 0;
	}

	public int inventoryY() {
		return this.inventoryY;
	}

	public int slots() {
		return this.slots.length / 2;
	}

	public int slotX(int slot) {
		return this.slots[slot * 2];
	}

	public int slotY(int slot) {
		return this.slots[slot * 2 + 1];
	}

	/** Whether its slots only show what is meant, and the items stay with the player. */
	public boolean hasGhosts() {
		return this == DOCK;
	}

	public int slotLimit() {
		return this == GATE || this == FOLDER ? 1 : this == CONNECTOR ? 4 : 64;
	}

	/** Slots that only give things are never filled by hand. */
	public boolean accepts(int slot, ItemStack stack) {
		return switch (this) {
			case WORMHOLE, ANCHOR -> false;
			case BEACON -> stack.is(ModItems.WIRELESS_BOOSTER);
			case GATE -> stack.is(ModItems.LINKED_SINGULARITY);
			case FOLDER -> slot == 0 && stack.getItem() instanceof SpaceCellItem;
			case STARFORGE -> slot < StarforgeBlockEntity.FUEL_SLOTS && StarforgeBlockEntity.heatOf(stack) > 0;
			case REALM -> RealmExpansionItem.sizeOf(stack) > 0;
			case CONNECTOR -> stack.is(ModItems.CONNECTOR_UPGRADE);
			case DOCK -> true;
			case ENGRAVER -> slot == 0 && stack.is(ModItems.STEEL_PLATE);
		};
	}

	public MenuType<FarMenu> menu() {
		return ModMenus.FAR.get(this);
	}
}
