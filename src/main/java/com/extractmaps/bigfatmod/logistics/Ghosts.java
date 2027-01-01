package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.Keys;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jspecify.annotations.Nullable;

/** Slots that show something without holding it. Fluids show up as their bucket, with the name of the fluid. */
public final class Ghosts {
	/** More than that is not worth a slot. */
	public static final long MAX_AMOUNT = 9999;

	private Ghosts() {
	}

	/** A screen with such slots, or with numbers that players can type. */
	public interface Menu {
		/** Shows this in a slot, or nothing. */
		void setGhost(int slot, @Nullable TransferVariant<?> key);

		/** @param what the slot whose amount this is, or one of the constants of the menu */
		void setNumber(int what, long number);
	}

	/** Something that was dragged onto a slot. */
	public record SetGhost(int menu, int slot, Optional<TransferVariant<?>> key) implements CustomPacketPayload {
		public static final Type<SetGhost> TYPE = new Type<>(BigFatMod.id("set_ghost"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SetGhost> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SetGhost::menu, ByteBufCodecs.VAR_INT, SetGhost::slot, ByteBufCodecs.optional(Keys.STREAM_CODEC), SetGhost::key, SetGhost::new
		);

		@Override
		public Type<SetGhost> type() {
			return TYPE;
		}
	}

	public record SetNumber(int menu, int what, long number) implements CustomPacketPayload {
		public static final Type<SetNumber> TYPE = new Type<>(BigFatMod.id("set_number"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SetNumber> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SetNumber::menu, ByteBufCodecs.VAR_INT, SetNumber::what, ByteBufCodecs.VAR_LONG, SetNumber::number, SetNumber::new
		);

		@Override
		public Type<SetNumber> type() {
			return TYPE;
		}
	}

	/** In items or buckets. */
	public static long units(CellContents.Entry entry) {
		return Math.ceilDiv(entry.amount(), Keys.unit(entry.key()));
	}

	public static CellContents.Entry entry(TransferVariant<?> key, long units) {
		return new CellContents.Entry(key, units * Keys.unit(key));
	}

	public static ItemStack show(CellContents.@Nullable Entry entry) {
		if (entry == null || entry.key().isBlank()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack;
		if (entry.key() instanceof ItemVariant item) {
			stack = item.toStack();
		} else {
			FluidVariant fluid = (FluidVariant)entry.key();
			Item bucket = BuiltInRegistries.ITEM.getValue(fluid.getFluid().getBucket());
			stack = new ItemStack(bucket == Items.AIR ? Items.BUCKET : bucket);
			stack.set(DataComponents.ITEM_NAME, Keys.name(fluid));
		}

		stack.setCount((int)Math.clamp(units(entry), 1, MAX_AMOUNT));
		return stack;
	}

	/** @param fluid whether the player means what is in the bucket */
	public static @Nullable TransferVariant<?> read(ItemStack held, boolean fluid) {
		if (held.isEmpty()) {
			return null;
		} else if (fluid) {
			var container = FluidStorage.ITEM.find(held, ContainerItemContext.withConstant(held));
			FluidVariant found = container == null ? null : StorageUtil.findStoredResource(container);
			if (found != null) {
				return found;
			}
		}

		return ItemVariant.of(held);
	}

	/** A slot whose item nobody can take. */
	public static class GhostSlot extends Slot {
		public GhostSlot(Container container, int index, int x, int y) {
			super(container, index, x, y, Slot.Section.CONTAINER);
		}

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
	}
}
