package com.extractmaps.bigfatmod.qol.world;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells the server if the player has tree and vein mining switched on. */
public record VeinMode(boolean on) implements CustomPacketPayload {
	public static final Type<VeinMode> TYPE = new Type<>(QualityOfLife.id("vein_mode"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VeinMode> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, VeinMode::on, VeinMode::new);

	@Override
	public Type<VeinMode> type() {
		return TYPE;
	}
}
