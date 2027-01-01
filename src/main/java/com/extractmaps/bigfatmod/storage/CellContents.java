package com.extractmaps.bigfatmod.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a cell holds while it is an item. */
public record CellContents(List<Entry> entries) {
	public static final CellContents EMPTY = new CellContents(List.of());
	public static final Codec<CellContents> CODEC = Entry.CODEC.listOf().xmap(CellContents::new, CellContents::entries);
	public static final StreamCodec<RegistryFriendlyByteBuf, CellContents> STREAM_CODEC = Entry.STREAM_CODEC
		.apply(ByteBufCodecs.list())
		.map(CellContents::new, CellContents::entries);

	public CellContents {
		entries = List.copyOf(entries);
	}

	/** An amount of one thing. */
	public record Entry(TransferVariant<?> key, long amount) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(
			i -> i.group(Keys.CODEC.fieldOf("key").forGetter(Entry::key), Codec.LONG.fieldOf("amount").forGetter(Entry::amount)).apply(i, Entry::new)
		);
		public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
			Keys.STREAM_CODEC, Entry::key, ByteBufCodecs.VAR_LONG, Entry::amount, Entry::new
		);
	}
}
