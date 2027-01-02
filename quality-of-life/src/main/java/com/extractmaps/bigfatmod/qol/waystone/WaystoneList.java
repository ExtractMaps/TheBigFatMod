package com.extractmaps.bigfatmod.qol.waystone;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Opens the screen of a waystone, with every other one that the player has found. */
public record WaystoneList(BlockPos from, String name, List<Entry> places) implements CustomPacketPayload {
	public static final Type<WaystoneList> TYPE = new Type<>(QualityOfLife.id("waystones"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WaystoneList> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC,
		WaystoneList::from,
		ByteBufCodecs.STRING_UTF8,
		WaystoneList::name,
		Entry.CODEC.apply(ByteBufCodecs.list()),
		WaystoneList::places,
		WaystoneList::new
	);

	/** @param levels what the journey costs */
	public record Entry(GlobalPos place, String name, int levels) {
		static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
			GlobalPos.STREAM_CODEC, Entry::place, ByteBufCodecs.STRING_UTF8, Entry::name, ByteBufCodecs.VAR_INT, Entry::levels, Entry::new
		);
	}

	@Override
	public Type<WaystoneList> type() {
		return TYPE;
	}
}
