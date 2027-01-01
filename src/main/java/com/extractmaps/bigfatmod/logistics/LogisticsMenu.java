package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardSlots;
import com.extractmaps.bigfatmod.machine.RedstoneMode;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.SlotsMenu;
import java.util.Arrays;
import java.util.List;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The list, the cards and the settings of a device that moves things. */
public class LogisticsMenu extends SlotsMenu implements Ghosts.Menu {
	/** The numbers on the screen. */
	public enum Value {
		MODE,
		OPTION,
		PRIORITY,
		STATE,
		/** Where a level sensor switches. */
		LIMIT,
		/** Items a second, items in a linked chest, or what a level sensor counts. */
		AMOUNT,
		/** Whether a level sensor watches the power. */
		POWER,
		SIGNAL
	}

	public static final int BUTTON_MODE = 0;
	public static final int BUTTON_OPTION = 1;
	public static final int BUTTON_POWER = 2;
	/** For {@link #setNumber}. */
	public static final int PRIORITY = -1;
	public static final int LIMIT = -2;
	public static final int WIDTH = 176;
	public static final int INVENTORY_Y = 108;
	public static final int LIST_Y = 29;
	public static final int CARD_X = WIDTH + 5;
	private static final int TARGET_X = 152;
	private static final int TARGET_Y = 8;

	private final Logistics kind;
	private final @Nullable LogisticsBlockEntity entity;
	private final CardSlots cards;
	/** What the slots of the list show, and after that what an interface holds or the block in front. */
	private final SimpleContainer shown = new SimpleContainer(Logistics.MAX_FILTER + InterfaceBlockEntity.ROW + 1);
	private final ContainerData data;

	public LogisticsMenu(Logistics kind, int containerId, Inventory inventory) {
		this(kind, containerId, inventory, null);
	}

	LogisticsMenu(Logistics kind, int containerId, Inventory inventory, @Nullable LogisticsBlockEntity entity) {
		super(kind.menu(), containerId, entity == null ? new CardSlots(kind.cardSlots(), kind.cards(), () -> { }) : entity.cards);
		this.kind = kind;
		this.entity = entity;
		this.cards = (CardSlots)this.container;
		for (int i = 0; i < kind.cardSlots(); i++) {
			this.addSlot(this.cards.slot(i, CARD_X, 8 + i * 18));
		}

		int most = kind.filter() + kind.cards().getOrDefault(Card.FILTER_SIZE, 0) * 9;
		for (int i = 0; i < most; i++) {
			int place = i;
			this.addSlot(new Ghosts.GhostSlot(this.shown, i, kind == Logistics.LEVEL_SENSOR ? 12 : 8 + i % 9 * 18, LIST_Y + i / 9 * 18) {
				@Override
				public boolean isActive() {
					return place < LogisticsMenu.this.listSize();
				}
			});
		}

		if (kind == Logistics.INTERFACE) {
			for (int i = 0; i < InterfaceBlockEntity.ROW; i++) {
				this.addSlot(new Ghosts.GhostSlot(this.shown, Logistics.MAX_FILTER + i, 8 + i * 18, LIST_Y + 33));
			}
		} else if (kind != Logistics.LEVEL_SENSOR) {
			this.addSlot(new Ghosts.GhostSlot(this.shown, Logistics.MAX_FILTER + InterfaceBlockEntity.ROW, TARGET_X, TARGET_Y));
		}

		this.addInventory(inventory, INVENTORY_Y);
		Value[] values = Value.values();
		this.data = entity == null ? LongData.empty(values.length) : LongData.of(Arrays.stream(values).<LongSupplier>map(value -> () -> entity.number(value)).toList());
		this.addDataSlots(this.data);
		this.show();
	}

	public Logistics kind() {
		return this.kind;
	}

	public int listSize() {
		return this.kind.filter() + this.cards.count(Card.FILTER_SIZE) * 9;
	}

	public boolean has(Card card) {
		return this.cards.has(card);
	}

	public boolean isListEmpty() {
		for (int i = 0; i < this.listSize(); i++) {
			if (!this.shown.getItem(i).isEmpty()) {
				return false;
			}
		}

		return true;
	}

	public long number(Value value) {
		return LongData.read(this.data, value.ordinal());
	}

	public RedstoneMode mode() {
		return RedstoneMode.values()[(int)this.number(Value.MODE)];
	}

	public NetworkState state() {
		return NetworkState.values()[(int)this.number(Value.STATE)];
	}

	/** The place on the list that belongs to a slot of this menu, or -1. */
	public int listIndex(int slot) {
		int index = slot - this.kind.cardSlots();
		return index >= 0 && index < this.listSize() && slot < this.ownSlots() ? index : -1;
	}

	private void show() {
		if (this.entity == null) {
			return;
		}

		for (int i = 0; i < Logistics.MAX_FILTER; i++) {
			this.shown.setItem(i, Ghosts.show(this.entity.list[i]));
		}

		if (this.entity instanceof InterfaceBlockEntity device) {
			for (int i = 0; i < InterfaceBlockEntity.ROW; i++) {
				this.shown.setItem(Logistics.MAX_FILTER + i, Ghosts.show(device.held(i)));
			}
		} else if (this.entity.getLevel() != null) {
			this.shown.setItem(Logistics.MAX_FILTER + InterfaceBlockEntity.ROW, new ItemStack(this.entity.getLevel().getBlockState(this.entity.target()).getBlock()));
		}
	}

	@Override
	public void broadcastChanges() {
		this.show();
		super.broadcastChanges();
	}

	/** A click copies what the player holds onto the list, and a click with empty hands clears the place. A right-click means the fluid in a bucket. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		int first = this.kind.cardSlots();
		if (slotIndex < first || slotIndex >= this.ownSlots()) {
			super.clicked(slotIndex, button, input, player);
			return;
		}

		if (this.entity == null || input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE) {
			return;
		}

		int index = this.listIndex(slotIndex);
		ItemStack carried = this.getCarried();
		if (index >= 0) {
			TransferVariant<?> key = Ghosts.read(carried, button == 1);
			long count = button == 1 ? 1 : carried.getCount();
			this.entity.setEntry(index, key == null || this.isListed(key, index) ? null : Ghosts.entry(key, this.kind == Logistics.INTERFACE ? count : 1));
		} else if (this.entity instanceof InterfaceBlockEntity device && carried.isEmpty()) {
			ItemStack taken = device.take(slotIndex - first - this.kind.filter());
			if (input == ContainerInput.QUICK_MOVE) {
				this.moveItemStackTo(taken, this.ownSlots(), this.slots.size(), true);
				player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
			} else {
				this.setCarried(taken);
			}
		}
	}

	private boolean isListed(TransferVariant<?> key, int except) {
		for (int i = 0; i < this.listSize() && this.kind != Logistics.INTERFACE; i++) {
			if (i != except && this.entity.list[i] != null && this.entity.list[i].key().equals(key)) {
				return true;
			}
		}

		return false;
	}

	@Override
	public void setGhost(int slot, @Nullable TransferVariant<?> key) {
		int index = this.listIndex(slot);
		if (this.entity != null && index >= 0 && (key == null || !this.isListed(key, index))) {
			this.entity.setEntry(index, key == null ? null : Ghosts.entry(key, 1));
		}
	}

	@Override
	public void setNumber(int what, long number) {
		if (this.entity == null) {
			return;
		} else if (what == PRIORITY) {
			this.entity.setPriority(number);
		} else if (what == LIMIT) {
			this.entity.setLimit(number);
		} else if (this.kind == Logistics.INTERFACE && this.listIndex(what) >= 0 && this.entity.list[this.listIndex(what)] != null) {
			int index = this.listIndex(what);
			this.entity.setEntry(index, number <= 0 ? null : Ghosts.entry(this.entity.list[index].key(), Math.min(number, Ghosts.MAX_AMOUNT)));
		}
	}

	/** Shift-clicking a stack puts it on the list, unless it is a card. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack stack = this.slots.get(slotIndex).getItem();
		if (slotIndex >= this.ownSlots() && !stack.isEmpty() && Card.of(stack) == null) {
			TransferVariant<?> key = Ghosts.read(stack, false);
			for (int i = 0; this.entity != null && i < this.listSize() && !this.isListed(key, -1); i++) {
				if (this.entity.list[i] == null) {
					this.entity.setEntry(i, Ghosts.entry(key, this.kind == Logistics.INTERFACE ? stack.getCount() : 1));
					break;
				}
			}

			return ItemStack.EMPTY;
		}

		return super.quickMoveStack(player, slotIndex);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.entity == null) {
			return false;
		}

		switch (button) {
			case BUTTON_MODE -> this.entity.nextMode();
			case BUTTON_OPTION -> this.entity.nextOption();
			case BUTTON_POWER -> this.entity.switchPower();
			default -> {
				return false;
			}
		}

		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.entity == null || Container.stillValidBlockEntity(this.entity, player);
	}

	@Override
	protected int inputs() {
		return this.kind.cardSlots();
	}

	@Override
	protected int ownSlots() {
		return this.slots.size() - 36;
	}
}
