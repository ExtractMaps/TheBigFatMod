package com.extractmaps.bigfatmod.storage;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** A kind of item or fluid, which is what storage counts. */
public final class Keys {
	public static final Codec<TransferVariant<?>> CODEC = Codec.either(ItemVariant.CODEC.fieldOf("item").codec(), FluidVariant.CODEC.fieldOf("fluid").codec()).xmap(
		either -> either.map(item -> (TransferVariant<?>)item, fluid -> fluid), key -> key instanceof ItemVariant item ? Either.left(item) : Either.right((FluidVariant)key)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, TransferVariant<?>> STREAM_CODEC = StreamCodec.of(
		(buffer, key) -> {
			buffer.writeBoolean(key instanceof ItemVariant);
			if (key instanceof ItemVariant item) {
				ItemVariant.PACKET_CODEC.encode(buffer, item);
			} else {
				FluidVariant.PACKET_CODEC.encode(buffer, (FluidVariant)key);
			}
		},
		buffer -> buffer.readBoolean() ? ItemVariant.PACKET_CODEC.decode(buffer) : FluidVariant.PACKET_CODEC.decode(buffer)
	);

	private Keys() {
	}

	/** @param anyState whether damage, enchantments and names don't matter */
	public static boolean same(TransferVariant<?> a, TransferVariant<?> b, boolean anyState) {
		return a.equals(b) || anyState && a instanceof ItemVariant one && b instanceof ItemVariant other && one.getItem() == other.getItem();
	}

	public static Component name(TransferVariant<?> key) {
		return key instanceof ItemVariant item ? item.toStack().getHoverName() : FluidVariantAttributes.getName((FluidVariant)key);
	}

	public static Identifier id(TransferVariant<?> key) {
		return key instanceof ItemVariant item ? BuiltInRegistries.ITEM.getKey(item.getItem()) : BuiltInRegistries.FLUID.getKey(((FluidVariant)key).getFluid());
	}

	/** Fluids are counted in droplets, and shown in buckets. */
	public static long unit(TransferVariant<?> key) {
		return key instanceof ItemVariant ? 1 : FluidConstants.BUCKET;
	}
}
