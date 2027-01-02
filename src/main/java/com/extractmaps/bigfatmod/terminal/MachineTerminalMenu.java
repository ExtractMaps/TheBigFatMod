package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crafting.BlueprintItem;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The dispatchers are not slots, because there can be any number of them. */
public class MachineTerminalMenu extends AbstractContainerMenu {
	public static final int ROWS = 6;
	public static final int LIST_Y = 18;
	public static final int INVENTORY_Y = LIST_Y + ROWS * 18 + 14;
	private static final int INTERVAL = 10;

	/** @param machine what the dispatcher feeds */
	public record Line(BlockPos pos, ItemStack machine, List<ItemStack> blueprints) {
		static final StreamCodec<RegistryFriendlyByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Line::pos, ItemStack.OPTIONAL_STREAM_CODEC, Line::machine, ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), Line::blueprints, Line::new
		);

		private boolean isSame(Line other) {
			return this.pos.equals(other.pos) && ItemStack.matches(this.machine, other.machine) && ItemStack.listMatches(this.blueprints, other.blueprints);
		}
	}

	public record Lines(int menu, List<Line> lines) implements CustomPacketPayload {
		public static final Type<Lines> TYPE = new Type<>(BigFatMod.id("dispatchers"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lines> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Lines::menu, Line.STREAM_CODEC.apply(ByteBufCodecs.list()), Lines::lines, Lines::new
		);

		@Override
		public Type<Lines> type() {
			return TYPE;
		}
	}

	/** Swaps what the player holds with a blueprint. */
	public record Swap(int menu, BlockPos pos, int slot, boolean shift) implements CustomPacketPayload {
		public static final Type<Swap> TYPE = new Type<>(BigFatMod.id("swap_blueprint"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Swap> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Swap::menu, BlockPos.STREAM_CODEC, Swap::pos, ByteBufCodecs.VAR_INT, Swap::slot, ByteBufCodecs.BOOL, Swap::shift, Swap::new
		);

		@Override
		public Type<Swap> type() {
			return TYPE;
		}
	}

	/** What the dispatchers come from. */
	public interface Source {
		List<DispatcherBlockEntity> dispatchers();

		boolean stillValid(Player player);
	}

	private final @Nullable Source terminal;
	private final Player player;
	private List<Line> lines = List.of();
	private boolean sent;
	private int untilNext;
	private int revision;

	public MachineTerminalMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, null);
	}

	MachineTerminalMenu(int containerId, Inventory inventory, @Nullable Source terminal) {
		super(ModMenus.MACHINE_TERMINAL, containerId);
		this.terminal = terminal;
		this.player = inventory.player;
		this.addStandardInventorySlots(inventory, 8, INVENTORY_Y);
	}

	public List<Line> lines() {
		return this.lines;
	}

	public int revision() {
		return this.revision;
	}

	public void receive(Lines update) {
		this.lines = update.lines;
		this.revision++;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.terminal == null || !(this.player instanceof ServerPlayer serverPlayer) || --this.untilNext > 0) {
			return;
		}

		this.untilNext = INTERVAL;
		List<Line> now = this.terminal
			.dispatchers()
			.stream()
			.map(dispatcher -> new Line(dispatcher.getBlockPos(), icon(dispatcher), dispatcher.inventory().getItems().stream().map(ItemStack::copy).toList()))
			.toList();
		boolean same = this.sent && now.size() == this.lines.size();
		for (int i = 0; same && i < now.size(); i++) {
			same = now.get(i).isSame(this.lines.get(i));
		}

		if (!same && ServerPlayNetworking.canSend(serverPlayer, Lines.TYPE)) {
			this.sent = true;
			this.lines = now;
			ServerPlayNetworking.send(serverPlayer, new Lines(this.containerId, now));
		}
	}

	/** Goes by the name on its plate, if it has one. */
	private static ItemStack icon(DispatcherBlockEntity dispatcher) {
		Component name = dispatcher.components().get(DataComponents.CUSTOM_NAME);
		ItemStack machine = dispatcher.machine();
		if (name == null) {
			return machine;
		}
		ItemStack named = machine.isEmpty() ? new ItemStack(ModItems.DISPATCHER) : machine.copy();
		named.set(DataComponents.ITEM_NAME, name);
		return named;
	}

	private @Nullable DispatcherBlockEntity find(BlockPos pos) {
		return this.terminal == null ? null : this.terminal.dispatchers().stream().filter(dispatcher -> dispatcher.getBlockPos().equals(pos)).findFirst().orElse(null);
	}

	public void handle(Swap swap) {
		DispatcherBlockEntity dispatcher = this.stillValid(this.player) ? this.find(swap.pos) : null;
		if (dispatcher == null || swap.slot < 0 || swap.slot >= DispatcherBlockEntity.SLOTS) {
			return;
		}

		SimpleContainer slots = dispatcher.inventory();
		ItemStack carried = this.getCarried();
		if (swap.shift) {
			ItemStack taken = slots.removeItemNoUpdate(swap.slot);
			slots.setChanged();
			this.player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
		} else if (carried.isEmpty()) {
			this.setCarried(slots.removeItem(swap.slot, 1));
		} else if (BlueprintItem.read(carried) != null && (carried.getCount() == 1 || slots.getItem(swap.slot).isEmpty())) {
			ItemStack before = slots.getItem(swap.slot);
			slots.setItem(swap.slot, carried.split(1));
			this.setCarried(carried.isEmpty() ? before : carried);
		}

		this.untilNext = 0;
	}

	/** Into the first dispatcher that has room. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack stack = this.slots.get(slotIndex).getItem();
		if (this.terminal == null || BlueprintItem.read(stack) == null) {
			return ItemStack.EMPTY;
		}

		for (DispatcherBlockEntity dispatcher : this.terminal.dispatchers()) {
			for (int i = 0; i < DispatcherBlockEntity.SLOTS && !stack.isEmpty(); i++) {
				if (dispatcher.inventory().getItem(i).isEmpty()) {
					dispatcher.inventory().setItem(i, stack.split(1));
				}
			}
		}

		this.slots.get(slotIndex).setChanged();
		this.untilNext = 0;
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return this.terminal == null || this.terminal.stillValid(player);
	}
}
