package com.extractmaps.bigfatmod.qol.world;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells the server when the key for mining a whole vein goes down or up. */
public record VeinKey(boolean down) implements CustomPacketPayload {
	public static final Type<VeinKey> TYPE = new Type<>(QualityOfLife.id("vein_key"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VeinKey> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, VeinKey::down, VeinKey::new);

	@Override
	public Type<VeinKey> type() {
		return TYPE;
	}
}
