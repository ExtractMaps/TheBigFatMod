package com.extractmaps.bigfatmod.qol.trinket;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The key for using a worn trinket was pressed. */
public record UseRequest() implements CustomPacketPayload {
	public static final Type<UseRequest> TYPE = new Type<>(QualityOfLife.id("use_trinket"));
	public static final StreamCodec<RegistryFriendlyByteBuf, UseRequest> CODEC = StreamCodec.unit(new UseRequest());

	@Override
	public Type<UseRequest> type() {
		return TYPE;
	}
}
