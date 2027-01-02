package com.extractmaps.bigfatmod.tool;

import net.minecraft.util.Prediction;
import com.extractmaps.bigfatmod.far.FarHost;
import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.far.FarMenu;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Writes names on steel plates. */
public class EngraverItem extends Item {
	public EngraverItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer) {
			ItemStack stack = player.getItemInHand(hand);
			int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
			player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new FarMenu(FarKind.ENGRAVER, id, inventory, new Host(stack), locked), stack.getHoverName()));
		}
		return InteractionResult.SUCCESS;
	}

	/** What lies in it goes back to the player. */
	private static class Host implements FarHost {
		private final ItemStack engraver;
		private final SimpleContainer slots = new SimpleContainer(FarKind.ENGRAVER.slots());

		Host(ItemStack engraver) {
			this.engraver = engraver;
		}

		@Override
		public Container container() {
			return this.slots;
		}

		@Override
		public List<LongSupplier> numbers() {
			return List.of(() -> 0);
		}

		@Override
		public void write(ServerPlayer player, String text) {
			if (text.isBlank() || this.slots.getItem(0).isEmpty()) {
				return;
			}
			ItemStack made = new ItemStack(ModItems.NAME_PLATE);
			made.set(DataComponents.CUSTOM_NAME, Component.literal(text));
			ItemStack there = this.slots.getItem(1);
			if (there.isEmpty()) {
				this.slots.setItem(1, made);
			} else if (ItemStack.isSameItemSameComponents(there, made) && there.getCount() < there.getMaxStackSize()) {
				there.grow(1);
			} else {
				return;
			}
			this.slots.removeItem(0, 1);
			player.level().playSound(null, player.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.4F);
		}

		@Override
		public void closed(Player player) {
			for (int i = 0; i < this.slots.getContainerSize(); i++) {
				ItemStack left = this.slots.removeItemNoUpdate(i);
				if (!left.isEmpty() && player instanceof ServerPlayer) {
					player.getInventory().placeItemBackInInventory(left, Prediction.SERVER_ONLY);
				}
			}
		}

		@Override
		public boolean stillValid(Player player) {
			return player.getMainHandItem() == this.engraver || player.getOffhandItem() == this.engraver;
		}
	}
}
