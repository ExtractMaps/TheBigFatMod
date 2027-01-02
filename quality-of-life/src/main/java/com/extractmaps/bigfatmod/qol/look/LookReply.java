package com.extractmaps.bigfatmod.qol.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * What a block is doing.
 *
 * @param status   one line of text, such as the speed and the load of a machine
 * @param progress from 0 to 1, or less than 0 if it is not working on anything
 * @param items    the first few kinds of items in it
 * @param more     how many other kinds there are
 */
public record LookReply(BlockPos pos, Optional<Component> status, float progress, List<Content> items, int more) implements CustomPacketPayload {
	public static final Type<LookReply> TYPE = new Type<>(QualityOfLife.id("look_reply"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LookReply> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, LookReply::pos,
		ComponentSerialization.OPTIONAL_STREAM_CODEC, LookReply::status,
		ByteBufCodecs.FLOAT, LookReply::progress,
		Content.CODEC.apply(ByteBufCodecs.list()), LookReply::items,
		ByteBufCodecs.VAR_INT, LookReply::more,
		LookReply::new
	);

	/**
	 * One kind of item, from all slots together.
	 *
	 * @param stack always one of it
	 */
	public record Content(ItemStack stack, int count) {
		static final StreamCodec<RegistryFriendlyByteBuf, Content> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, Content::stack, ByteBufCodecs.VAR_INT, Content::count, Content::new
		);
	}

	@Override
	public Type<LookReply> type() {
		return TYPE;
	}
}
