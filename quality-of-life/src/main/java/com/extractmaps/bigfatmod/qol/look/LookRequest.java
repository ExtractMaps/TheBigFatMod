package com.extractmaps.bigfatmod.qol.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The player looks at a block and wants to know what it is doing. */
public record LookRequest(BlockPos pos) implements CustomPacketPayload {
	public static final Type<LookRequest> TYPE = new Type<>(QualityOfLife.id("look_request"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LookRequest> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, LookRequest::pos, LookRequest::new);

	@Override
	public Type<LookRequest> type() {
		return TYPE;
	}
}
