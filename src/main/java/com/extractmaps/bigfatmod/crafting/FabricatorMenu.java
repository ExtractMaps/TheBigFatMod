package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.card.CardSlots;
import com.extractmaps.bigfatmod.logistics.LongData;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.SlotsMenu;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class FabricatorMenu extends SlotsMenu {
	public static final int GRID_X = 44;
	public static final int GRID_Y = 18;
	public static final int ARROW_X = 101;
	private static final int OUTPUT_X = 139;
	private static final int CARD_X = 181;
	private final ContainerData data;

	public FabricatorMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(FabricatorBlockEntity.SLOTS) {
			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return slot == FabricatorBlockEntity.BLUEPRINT ? BlueprintItem.read(stack) != null : slot != FabricatorBlockEntity.OUTPUT && !this.getItem(FabricatorBlockEntity.BLUEPRINT).isEmpty();
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		}, new CardSlots(FabricatorBlockEntity.CARDS, FabricatorBlockEntity.TAKES, () -> { }), null);
	}

	FabricatorMenu(int containerId, Inventory inventory, Container items, CardSlots cards, @Nullable FabricatorBlockEntity fabricator) {
		super(ModMenus.FABRICATOR, containerId, items);
		this.addSlot(this.filtered(FabricatorBlockEntity.BLUEPRINT, 13, GRID_Y + 18));
		for (int i = 0; i < cards.getContainerSize(); i++) {
			this.addSlot(cards.slot(i, CARD_X, 8 + i * 18));
		}

		for (int i = 0; i < 9; i++) {
			this.addSlot(this.filtered(i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18));
		}

		this.addSlot(new Slot(items, FabricatorBlockEntity.OUTPUT, OUTPUT_X, GRID_Y + 18, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		this.addInventory(inventory, 84);
		this.data = fabricator == null ? LongData.empty(2) : LongData.of(List.of(fabricator::percent, () -> fabricator.networkState().ordinal()));
		this.addDataSlots(this.data);
	}

	/** From 0 to 1. */
	public float progress() {
		return LongData.read(this.data, 0) / 100.0F;
	}

	public NetworkState state() {
		return NetworkState.values()[(int)LongData.read(this.data, 1)];
	}

	@Override
	protected int inputs() {
		return this.ownSlots() - 1;
	}

	@Override
	protected int ownSlots() {
		return this.slots.size() - 36;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.container.stillValid(player);
	}
}
