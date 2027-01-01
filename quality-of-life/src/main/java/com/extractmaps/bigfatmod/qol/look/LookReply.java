package com.extractmaps.bigfatmod.qol.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What a block is doing.
 *
 * @param status   one line of text, such as the speed and the load of a machine
 * @param progress from 0 to 1, or less than 0 if it is not working on anything
 */
public record LookReply(BlockPos pos, Optional<Component> status, float progress) implements CustomPacketPayload {
	public static final Type<LookReply> TYPE = new Type<>(QualityOfLife.id("look_reply"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LookReply> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, LookReply::pos,
		ComponentSerialization.OPTIONAL_STREAM_CODEC, LookReply::status,
		ByteBufCodecs.FLOAT, LookReply::progress,
		LookReply::new
	);

	@Override
	public Type<LookReply> type() {
		return TYPE;
	}
}
