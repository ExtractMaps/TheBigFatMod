package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.logistics.LongData;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.SlotsMenu;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class DispatcherMenu extends SlotsMenu implements Ghosts.Menu {
	public static final int SLOT_Y = 29;
	private final @Nullable DispatcherBlockEntity dispatcher;
	private final ContainerData data;
	/** The machine that it feeds. */
	private final SimpleContainer machine = new SimpleContainer(1);

	public DispatcherMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(DispatcherBlockEntity.SLOTS) {
			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return BlueprintItem.read(stack) != null;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		}, null);
	}

	DispatcherMenu(int containerId, Inventory inventory, Container blueprints, @Nullable DispatcherBlockEntity dispatcher) {
		super(ModMenus.DISPATCHER, containerId, blueprints);
		this.dispatcher = dispatcher;
		for (int slot = 0; slot < DispatcherBlockEntity.SLOTS; slot++) {
			this.addSlot(this.filtered(slot, 8 + slot * 18, SLOT_Y));
		}

		this.addSlot(new Ghosts.GhostSlot(this.machine, 0, 8, SLOT_Y + 23));
		this.addInventory(inventory, 84);
		this.data = dispatcher == null
			? LongData.empty(3)
			: LongData.of(List.of(() -> dispatcher.waits().ordinal(), dispatcher::priority, () -> dispatcher.networkState().ordinal()));
		this.addDataSlots(this.data);
	}

	public ItemStack machine() {
		return this.machine.getItem(0);
	}

	public DispatcherBlockEntity.Waits waits() {
		return DispatcherBlockEntity.Waits.values()[(int)LongData.read(this.data, 0)];
	}

	public int priority() {
		return (int)LongData.read(this.data, 1);
	}

	public NetworkState state() {
		return NetworkState.values()[(int)LongData.read(this.data, 2)];
	}

	@Override
	public void broadcastChanges() {
		if (this.dispatcher != null) {
			this.machine.setItem(0, this.dispatcher.machine());
		}

		super.broadcastChanges();
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.dispatcher != null) {
			this.dispatcher.nextWaits();
		}

		return this.dispatcher != null;
	}

	@Override
	public void setGhost(int slot, @Nullable TransferVariant<?> key) {
	}

	@Override
	public void setNumber(int what, long number) {
		if (this.dispatcher != null) {
			this.dispatcher.setPriority(number);
		}
	}

	@Override
	protected int inputs() {
		return DispatcherBlockEntity.SLOTS;
	}

	@Override
	protected int ownSlots() {
		return DispatcherBlockEntity.SLOTS + 1;
	}
}
