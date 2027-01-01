package com.extractmaps.bigfatmod.qol.sort;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Moves everything that the open chest already has some of into it. */
public record DepositRequest(int menu) implements CustomPacketPayload {
	public static final Type<DepositRequest> TYPE = new Type<>(QualityOfLife.id("deposit"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DepositRequest> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DepositRequest::menu, DepositRequest::new
	);

	@Override
	public Type<DepositRequest> type() {
		return TYPE;
	}
}
