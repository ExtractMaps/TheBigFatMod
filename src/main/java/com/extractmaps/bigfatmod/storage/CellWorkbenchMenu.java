package com.extractmaps.bigfatmod.storage;

import com.extractmaps.bigfatmod.network.SlotsMenu;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Sets what may go into a cell. The cell itself remembers it, so both sides can read the filter from the item. */
public class CellWorkbenchMenu extends SlotsMenu {
	public static final int FILTER_SLOTS = 18;
	public static final int CELL_X = 8;
	public static final int CELL_Y = 27;
	public static final int FILTER_X = 62;
	public static final int FILTER_Y = 18;
	public static final int COLUMNS = 6;
	public static final int BUTTON_EXCEPT = 0;
	public static final int BUTTON_CONTENTS = 1;
	public static final int BUTTON_CLEAR = 2;

	/** What the filter slots show. */
	private final SimpleContainer shown = new SimpleContainer(FILTER_SLOTS);
	private CellFilter last = CellFilter.NONE;

	public CellWorkbenchMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(1));
	}

	CellWorkbenchMenu(int containerId, Inventory inventory, Container cell) {
		super(ModMenus.CELL_WORKBENCH, containerId, cell);
		this.addSlot(new Slot(cell, 0, CELL_X, CELL_Y, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.getItem() instanceof CellItem;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		for (int i = 0; i < FILTER_SLOTS; i++) {
			this.addSlot(new Slot(this.shown, i, FILTER_X + i % COLUMNS * 18, FILTER_Y + i / COLUMNS * 18, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}

				@Override
				public boolean isFake() {
					return true;
				}
			});
		}

		this.addInventory(inventory, 84);
		this.showFilter();
	}

	public ItemStack cell() {
		return this.container.getItem(0);
	}

	public CellFilter filter() {
		return this.cell().getOrDefault(ModComponents.CELL_FILTER, CellFilter.NONE);
	}

	private void showFilter() {
		this.last = this.filter();
		for (int i = 0; i < FILTER_SLOTS; i++) {
			this.shown.setItem(i, i < this.last.keys().size() ? stackOf(this.last.keys().get(i)) : ItemStack.EMPTY);
		}
	}

	private static Item bucketOf(FluidVariant fluid) {
		return BuiltInRegistries.ITEM.getValue(fluid.getFluid().getBucket());
	}

	private static ItemStack stackOf(TransferVariant<?> key) {
		return key instanceof ItemVariant item ? item.toStack() : new ItemStack(bucketOf((FluidVariant)key));
	}

	private @Nullable TransferVariant<?> keyOf(ItemStack stack) {
		if (stack.isEmpty() || !(this.cell().getItem() instanceof CellItem cell)) {
			return null;
		} else if (!cell.isForFluids()) {
			return ItemVariant.of(stack);
		}

		var fluids = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		FluidVariant fluid = fluids == null ? null : StorageUtil.findStoredResource(fluids);
		return fluid == null || bucketOf(fluid) == Items.AIR ? null : fluid;
	}

	private void setFilter(CellFilter filter) {
		ItemStack cell = this.cell();
		if (cell.isEmpty()) {
			return;
		}

		if (filter.equals(CellFilter.NONE)) {
			cell.remove(ModComponents.CELL_FILTER);
		} else {
			cell.set(ModComponents.CELL_FILTER, filter);
		}

		this.container.setChanged();
		this.showFilter();
	}

	@Override
	public void broadcastChanges() {
		if (!this.filter().equals(this.last)) {
			this.showFilter();
		}

		super.broadcastChanges();
	}

	/** A click on a filter slot copies what the player holds, and a click with empty hands removes it. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex < 1 || slotIndex > FILTER_SLOTS) {
			super.clicked(slotIndex, button, input, player);
			return;
		}

		if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE) {
			return;
		}

		List<TransferVariant<?>> keys = new ArrayList<>(this.filter().keys());
		int place = slotIndex - 1;
		TransferVariant<?> key = this.keyOf(this.getCarried());
		if (key == null) {
			if (!this.getCarried().isEmpty() || place >= keys.size()) {
				return;
			}

			keys.remove(place);
		} else if (keys.contains(key)) {
			return;
		} else if (place < keys.size()) {
			keys.set(place, key);
		} else {
			keys.add(key);
		}

		this.setFilter(new CellFilter(keys, this.filter().except()));
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		CellFilter now = this.filter();
		switch (button) {
			case BUTTON_EXCEPT -> this.setFilter(new CellFilter(now.keys(), !now.except()));
			case BUTTON_CONTENTS -> this.setFilter(
				new CellFilter(
					this.cell().getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY).entries().stream().<TransferVariant<?>>map(CellContents.Entry::key).limit(FILTER_SLOTS).toList(),
					false
				)
			);
			case BUTTON_CLEAR -> this.setFilter(CellFilter.NONE);
			default -> {
				return false;
			}
		}

		return true;
	}

	@Override
	protected int inputs() {
		return 1;
	}

	@Override
	protected int ownSlots() {
		return 1 + FILTER_SLOTS;
	}
}
