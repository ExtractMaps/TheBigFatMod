package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.CellItem;
import com.extractmaps.bigfatmod.storage.CellStock;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

/** A cell with a screen, which works from the hand until its charge is used up. */
public class PortableCellItem extends CellItem implements ChargedItem {
	public static final long POWER_CAPACITY = 20_000;
	private static final long POWER_PER_MOVE = 20;

	public PortableCellItem(int kilobytes, Item.Properties properties) {
		super(kilobytes, false, List.of(), properties);
	}

	@Override
	public long powerCapacity() {
		return POWER_CAPACITY;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
			ItemStack stack = player.getItemInHand(hand);
			Host host = new Host(stack, slot);
			player.openMenu(
				new SimpleMenuProvider((id, inventory, p) -> new TerminalMenu(TerminalKind.PORTABLE, id, inventory, host, new SimpleContainer(1), slot), stack.getHoverName())
			);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		builder.accept(Device.amountText(ChargedItem.power(stack), POWER_CAPACITY).copy().withStyle(ChatFormatting.GRAY));
		super.appendHoverText(stack, context, display, builder, flag);
	}

	private static class Host implements TerminalHost {
		private final ItemStack stack;
		private final int slot;
		private final CellStock cell;

		Host(ItemStack stack, int slot) {
			this.stack = stack;
			this.slot = slot;
			this.cell = CellStock.open(stack);
			// Written at once, because the item can leave the player at any time.
			this.cell.watch(key -> this.cell.save());
		}

		@Override
		public @Nullable Stock stock() {
			return ChargedItem.power(this.stack) > 0 ? this.cell : null;
		}

		@Override
		public NetworkState state() {
			return ChargedItem.power(this.stack) > 0 ? NetworkState.ONLINE : NetworkState.NO_POWER;
		}

		@Override
		public boolean pay() {
			long power = ChargedItem.power(this.stack);
			if (power <= 0) {
				return false;
			}

			this.stack.set(ModComponents.POWER, Math.max(0, power - POWER_PER_MOVE));
			return true;
		}

		/** Only while it is still the same item in the same place. */
		@Override
		public boolean stillValid(Player player) {
			return player.getInventory().getItem(this.slot) == this.stack;
		}

		@Override
		public int charge() {
			return (int)(ChargedItem.power(this.stack) * 1000 / POWER_CAPACITY);
		}
	}
}
