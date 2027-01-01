package com.extractmaps.bigfatmod.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What may go into a cell, as set in a cell workbench. Without any keys, everything may. */
public record CellFilter(List<TransferVariant<?>> keys, boolean except) {
	public static final CellFilter NONE = new CellFilter(List.of(), false);
	public static final Codec<CellFilter> CODEC = RecordCodecBuilder.create(
		i -> i.group(Keys.CODEC.listOf().fieldOf("keys").forGetter(CellFilter::keys), Codec.BOOL.optionalFieldOf("except", false).forGetter(CellFilter::except))
			.apply(i, CellFilter::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, CellFilter> STREAM_CODEC = StreamCodec.composite(
		Keys.STREAM_CODEC.apply(ByteBufCodecs.list()), CellFilter::keys, ByteBufCodecs.BOOL, CellFilter::except, CellFilter::new
	);

	public CellFilter {
		keys = List.copyOf(keys);
	}

	public boolean allows(TransferVariant<?> key, boolean anyState) {
		return this.keys.isEmpty() || this.lists(key, anyState) != this.except;
	}

	/** Whether this cell is meant for the key, so that it goes here before any other cell. */
	public boolean wants(TransferVariant<?> key, boolean anyState) {
		return !this.except && this.lists(key, anyState);
	}

	private boolean lists(TransferVariant<?> key, boolean anyState) {
		return this.keys.stream().anyMatch(listed -> Keys.same(listed, key, anyState));
	}
}
