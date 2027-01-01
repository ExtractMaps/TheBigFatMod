package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import org.jspecify.annotations.Nullable;

public class DriveBayMenu extends SlotsMenu {
	public static final int ROWS = 5;
	public static final int INVENTORY_Y = 122;
	/** What the buttons add to the priority. */
	public static final int[] STEPS = {-10, -1, 1, 10};

	private final @Nullable DriveBayBlockEntity drive;
	private final DataSlot priority;

	public DriveBayMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(DriveBayBlockEntity.SLOTS), null);
	}

	DriveBayMenu(int containerId, Inventory inventory, Container cells, @Nullable DriveBayBlockEntity drive) {
		super(ModMenus.DRIVE_BAY, containerId, cells);
		this.drive = drive;
		for (int slot = 0; slot < DriveBayBlockEntity.SLOTS; slot++) {
			this.addSlot(this.filtered(slot, slotX(slot), slotY(slot)));
		}

		this.addInventory(inventory, INVENTORY_Y);
		this.priority = this.addDataSlot(drive == null ? DataSlot.standalone() : new DataSlot() {
			@Override
			public int get() {
				return drive.priority();
			}

			@Override
			public void set(int value) {
			}
		});
	}

	public static int slotX(int slot) {
		return slot < ROWS ? 9 : 92;
	}

	public static int slotY(int slot) {
		return 18 + slot % ROWS * 18;
	}

	public int priority() {
		return this.priority.get();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.drive == null || button < 0 || button >= STEPS.length) {
			return false;
		}

		this.drive.setPriority(this.drive.priority() + STEPS[button]);
		return true;
	}

	@Override
	protected int inputs() {
		return DriveBayBlockEntity.SLOTS;
	}

	@Override
	protected int ownSlots() {
		return DriveBayBlockEntity.SLOTS;
	}
}
