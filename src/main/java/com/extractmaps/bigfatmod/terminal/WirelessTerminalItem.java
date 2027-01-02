package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.crafting.Crafting;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A terminal to carry along. It works near the wireless beacon that it was used on. */
public class WirelessTerminalItem extends Item implements ChargedItem {
	private static final long CAPACITY = 100_000;
	private static final long POWER_TO_OPEN = 100;
	private static final long POWER_PER_MOVE = 20;
	/** Null for a machine terminal. */
	private final @Nullable TerminalKind kind;

	public WirelessTerminalItem(@Nullable TerminalKind kind, Item.Properties properties) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public long powerCapacity() {
		return CAPACITY;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		String problem = problem(stack, player);
		if (problem != null) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.wireless." + problem));
			return InteractionResult.SUCCESS;
		}
		ChargedItem.use(stack, POWER_TO_OPEN);
		int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
		Host host = new Host(stack, slot, player);
		player.openMenu(
			new SimpleMenuProvider(
				(id, inventory, p) -> this.kind == null
					? new MachineTerminalMenu(id, inventory, host)
					: new TerminalMenu(this.kind, id, inventory, host, new SimpleContainer(1), slot, new BlueprintDesk(() -> { })),
				stack.getHoverName()
			)
		);
		Steps.finish(serverPlayer, "network/wireless_terminal");
		return InteractionResult.SUCCESS;
	}

	private static @Nullable BeaconBlockEntity beacon(ItemStack stack, Player player) {
		GlobalPos place = stack.get(ModComponents.PLACE);
		return place != null
				&& place.dimension() == player.level().dimension()
				&& player.level().isLoaded(place.pos())
				&& player.level().getBlockEntity(place.pos()) instanceof BeaconBlockEntity beacon
			? beacon
			: null;
	}

	/** Why it does not work, or null. */
	private static @Nullable String problem(ItemStack stack, Player player) {
		if (!stack.has(ModComponents.PLACE)) {
			return "not_linked";
		} else if (ChargedItem.power(stack) < POWER_TO_OPEN) {
			return "empty";
		}
		BeaconBlockEntity beacon = beacon(stack, player);
		return beacon == null || !beacon.reaches(player) ? "too_far" : beacon.isOnline() ? null : "offline";
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return this.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Device.amountText(ChargedItem.power(stack), CAPACITY).copy().withStyle(ChatFormatting.GRAY));
		GlobalPos place = stack.get(ModComponents.PLACE);
		builder.accept(
			(place == null
					? Component.translatable("item.bigfatmod.wireless.not_linked")
					: Component.translatable("item.bigfatmod.wireless.linked", place.pos().getX(), place.pos().getY(), place.pos().getZ()))
				.withStyle(ChatFormatting.GRAY)
		);
	}

	private record Host(ItemStack stack, int slot, Player player) implements TerminalHost, MachineTerminalMenu.Source {
		private @Nullable Network network() {
			BeaconBlockEntity beacon = beacon(this.stack, this.player);
			return beacon != null && beacon.isOnline() && beacon.reaches(this.player) ? beacon.network() : null;
		}

		@Override
		public @Nullable Stock stock() {
			Network network = this.network();
			return network == null || ChargedItem.power(this.stack) <= 0 ? null : network.stock();
		}

		@Override
		public @Nullable Crafting crafting() {
			Network network = this.network();
			return network == null ? null : network.crafting();
		}

		@Override
		public NetworkState state() {
			return this.stock() == null ? NetworkState.NO_POWER : NetworkState.ONLINE;
		}

		@Override
		public boolean pay() {
			Network network = this.network();
			return network != null && network.usePower(1) && ChargedItem.use(this.stack, POWER_PER_MOVE);
		}

		/** Only while it is still the same item in the same place. It closes on the way out of range. */
		@Override
		public boolean stillValid(Player player) {
			return player.getInventory().getItem(this.slot) == this.stack && this.network() != null;
		}

		@Override
		public int charge() {
			return (int)(ChargedItem.power(this.stack) * 1000 / CAPACITY);
		}

		@Override
		public List<DispatcherBlockEntity> dispatchers() {
			Network network = this.network();
			return network == null
				? List.of()
				: network.devices().stream().filter(DispatcherBlockEntity.class::isInstance).map(DispatcherBlockEntity.class::cast).toList();
		}
	}
}
