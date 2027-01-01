package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class TransferPortMenu extends SlotsMenu {
	public static final int SLOT_Y = 18;
	private final @Nullable TransferPortBlockEntity port;
	private final ContainerData data;

	public TransferPortMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(TransferPortBlockEntity.SLOTS), null);
	}

	TransferPortMenu(int containerId, Inventory inventory, Container cells, @Nullable TransferPortBlockEntity port) {
		super(ModMenus.TRANSFER_PORT, containerId, cells);
		this.port = port;
		for (int slot = 0; slot < TransferPortBlockEntity.INPUTS; slot++) {
			this.addSlot(this.filtered(slot, 18 + slot % 2 * 18, SLOT_Y + slot / 2 * 18));
		}

		for (int slot = 0; slot < TransferPortBlockEntity.SLOTS - TransferPortBlockEntity.INPUTS; slot++) {
			this.addSlot(new Slot(cells, TransferPortBlockEntity.INPUTS + slot, 123 + slot % 2 * 18, SLOT_Y + slot / 2 * 18, Slot.Section.RESULT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}
			});
		}

		this.addInventory(inventory, 84);
		this.data = port == null ? new SimpleContainerData(2) : new ContainerData() {
			@Override
			public int get(int id) {
				return id == 0 ? port.fills() ? 1 : 0 : port.networkState().ordinal();
			}

			@Override
			public void set(int id, int value) {
			}

			@Override
			public int getCount() {
				return 2;
			}
		};
		this.addDataSlots(this.data);
	}

	public boolean fills() {
		return this.data.get(0) != 0;
	}

	public NetworkState state() {
		return NetworkState.values()[this.data.get(1)];
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.port != null) {
			this.port.turnAround();
		}

		return this.port != null;
	}

	@Override
	protected int inputs() {
		return TransferPortBlockEntity.INPUTS;
	}

	@Override
	protected int ownSlots() {
		return TransferPortBlockEntity.SLOTS;
	}
}
