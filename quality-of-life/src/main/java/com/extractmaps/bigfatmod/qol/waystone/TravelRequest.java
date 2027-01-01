package com.extractmaps.bigfatmod.qol.waystone;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The player picked a place in the screen of the waystone at {@code from}. */
public record TravelRequest(BlockPos from, GlobalPos to) implements CustomPacketPayload {
	public static final Type<TravelRequest> TYPE = new Type<>(QualityOfLife.id("travel"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TravelRequest> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, TravelRequest::from, GlobalPos.STREAM_CODEC, TravelRequest::to, TravelRequest::new
	);

	@Override
	public Type<TravelRequest> type() {
		return TYPE;
	}
}
