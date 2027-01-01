package com.extractmaps.bigfatmod.qol.backpack;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The key for the backpack was pressed. */
public record OpenRequest() implements CustomPacketPayload {
	public static final Type<OpenRequest> TYPE = new Type<>(QualityOfLife.id("open_backpack"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenRequest> CODEC = StreamCodec.unit(new OpenRequest());

	@Override
	public Type<OpenRequest> type() {
		return TYPE;
	}
}
