package com.extractmaps.bigfatmod.far;

import net.minecraft.world.inventory.ContainerInput;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.logistics.LongData;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A few slots, numbers, texts and buttons. */
public class FarMenu extends AbstractContainerMenu {
	public static final int MAX_TEXT = 40;
	private static final int TEXT_INTERVAL = 10;

	public record Lines(int menu, List<Component> lines) implements CustomPacketPayload {
		public static final Type<Lines> TYPE = new Type<>(BigFatMod.id("far_lines"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lines> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Lines::menu, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Lines::lines, Lines::new
		);

		@Override
		public Type<Lines> type() {
			return TYPE;
		}
	}

	public record Written(int menu, String text) implements CustomPacketPayload {
		public static final Type<Written> TYPE = new Type<>(BigFatMod.id("far_written"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Written> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Written::menu, ByteBufCodecs.stringUtf8(MAX_TEXT), Written::text, Written::new
		);

		@Override
		public Type<Written> type() {
			return TYPE;
		}
	}

	private final FarKind kind;
	private final Player player;
	private final @Nullable FarHost host;
	private final ContainerData data;
	private final int lockedSlot;
	private List<Component> lines = List.of();
	private int untilNext;

	public FarMenu(FarKind kind, int containerId, Inventory inventory) {
		this(kind, containerId, inventory, null, -1);
	}

	/** @param lockedSlot where the item is that is open, or -1 */
	public FarMenu(FarKind kind, int containerId, Inventory inventory, @Nullable FarHost host, int lockedSlot) {
		super(kind.menu(), containerId);
		this.kind = kind;
		this.player = inventory.player;
		this.host = host;
		this.lockedSlot = lockedSlot;
		Container container = host == null || kind.slots() == 0 ? new SimpleContainer(kind.slots()) : host.container();
		for (int i = 0; i < kind.slots(); i++) {
			int place = i;
			this.addSlot(new Slot(container, i, kind.slotX(i), kind.slotY(i), Slot.Section.INPUT) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return kind.accepts(place, stack);
				}

				@Override
				public int getMaxStackSize() {
					return kind.slotLimit();
				}
			});
		}
		if (kind.hasInventory()) {
			for (int i = 0; i < 36; i++) {
				int index = i < 27 ? i + 9 : i - 27;
				this.addSlot(new Slot(inventory, index, 8 + i % 9 * 18, kind.inventoryY() + (i < 27 ? i / 9 * 18 : 58), i < 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR) {
					@Override
					public boolean mayPickup(Player player) {
						return index != FarMenu.this.lockedSlot;
					}
				});
			}
		}
		this.data = host == null ? LongData.empty(kind.numbers()) : LongData.of(host.numbers());
		this.addDataSlots(this.data);
	}

	public FarKind kind() {
		return this.kind;
	}

	public long number(int index) {
		return LongData.read(this.data, index);
	}

	public List<Component> lines() {
		return this.lines;
	}

	public void receive(Lines update) {
		this.lines = update.lines;
	}

	public void handle(Written written) {
		if (this.host != null && this.player instanceof ServerPlayer serverPlayer && this.stillValid(this.player)) {
			this.host.write(serverPlayer, written.text.strip());
			this.untilNext = 0;
		}
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.host != null && this.player instanceof ServerPlayer serverPlayer && --this.untilNext < 0) {
			this.untilNext = TEXT_INTERVAL;
			List<Component> now = this.host.lines();
			if (!now.equals(this.lines) && ServerPlayNetworking.canSend(serverPlayer, Lines.TYPE)) {
				this.lines = List.copyOf(now);
				ServerPlayNetworking.send(serverPlayer, new Lines(this.containerId, this.lines));
			}
		}
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (this.host == null || !(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		this.host.press(serverPlayer, button);
		this.untilNext = 0;
		return true;
	}

	/** A left click in a list adds what the player holds, and a right click counts one up or down. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (!this.kind.hasGhosts() || slotIndex < 0 || slotIndex >= this.kind.slots()) {
			super.clicked(slotIndex, button, input, player);
			return;
		}
		if (input != ContainerInput.PICKUP && input != ContainerInput.QUICK_MOVE) {
			return;
		}
		Slot slot = this.slots.get(slotIndex);
		ItemStack listed = slot.getItem();
		ItemStack carried = this.getCarried();
		if (carried.isEmpty()) {
			slot.set(button == 1 && input == ContainerInput.PICKUP ? listed.copyWithCount(listed.getCount() - 1) : ItemStack.EMPTY);
		} else if (ItemStack.isSameItemSameComponents(listed, carried)) {
			slot.set(listed.copyWithCount(Math.min(listed.getMaxStackSize(), listed.getCount() + (button == 1 ? 1 : carried.getCount()))));
		} else {
			slot.set(carried.copyWithCount(button == 1 ? 1 : carried.getCount()));
		}
	}

	private ItemStack list(ItemStack stack) {
		for (int i = 0; i < this.kind.slots(); i++) {
			if (ItemStack.isSameItemSameComponents(this.slots.get(i).getItem(), stack)) {
				return ItemStack.EMPTY;
			}
		}
		for (int i = 0; i < this.kind.slots(); i++) {
			if (!this.slots.get(i).hasItem()) {
				this.slots.get(i).set(stack.copy());
				break;
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}
		if (this.kind.hasGhosts()) {
			return this.list(slot.getItem());
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int own = this.kind.slots();
		if (!this.moveItemStackTo(stack, slotIndex < own ? own : 0, slotIndex < own ? this.slots.size() : own, slotIndex < own)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, before);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == before.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (this.host != null) {
			this.host.closed(player);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return this.host == null || this.host.stillValid(player);
	}
}
