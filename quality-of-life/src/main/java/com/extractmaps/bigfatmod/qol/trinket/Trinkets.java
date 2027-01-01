package com.extractmaps.bigfatmod.qol.trinket;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

public final class Trinkets {
	/** An empty copy of the backpack on the back, for drawing it. */
	public static final AttachmentType<ItemStack> WORN_BACKPACK = AttachmentRegistry.create(
		QualityOfLife.id("worn_backpack"), builder -> builder.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	private Trinkets() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				TrinketContainer.of(player).update(player);
			}
		});
		ServerPlayerEvents.COPY_FROM.register((old, player, alive) -> {
			if (alive || old.isSpectator() || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
				for (TrinketSlot slot : TrinketSlot.values()) {
					TrinketContainer.of(player).setItem(slot.ordinal(), TrinketContainer.of(old).get(slot));
				}
			}
		});
	}

	/** The first free slot of the open inventory that the item can be worn in. */
	@Nullable
	public static Slot freeSlot(AbstractContainerMenu menu, ItemStack stack) {
		for (Slot slot : menu.slots) {
			if (slot instanceof InventorySlot && !slot.hasItem() && slot.mayPlace(stack)) {
				return slot;
			}
		}
		return null;
	}

	/** Puts the item in a free slot, if there is one. */
	public static boolean wear(Player player, ItemStack stack) {
		TrinketContainer worn = TrinketContainer.of(player);
		for (TrinketSlot slot : TrinketSlot.values()) {
			if (slot.fits(stack) && worn.get(slot).isEmpty()) {
				worn.setItem(slot.ordinal(), stack.split(1));
				return true;
			}
		}
		return false;
	}

	/** One of the five slots in the inventory of the player. */
	public static class InventorySlot extends Slot {
		public final TrinketSlot place;

		public InventorySlot(TrinketContainer container, TrinketSlot place) {
			super(container, place.ordinal(), place.x, place.y, Section.EQUIPMENT);
			this.place = place;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return this.place.fits(stack);
		}

		@Override
		public net.minecraft.resources.Identifier getNoItemIcon() {
			return this.place.kind.icon();
		}

		@Override
		public net.minecraft.network.chat.Component getNarrationName() {
			return net.minecraft.network.chat.Component.translatable("slot.bigfatmod." + this.place.kind.key());
		}
	}
}
