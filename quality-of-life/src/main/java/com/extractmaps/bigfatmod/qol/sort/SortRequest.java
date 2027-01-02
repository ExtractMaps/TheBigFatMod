package com.extractmaps.bigfatmod.qol.sort;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * @param menu     the number of the open screen, so that a late click can't sort the next one
 * @param ownItems true for the player's inventory, false for the chest that is open
 */
public record SortRequest(int menu, boolean ownItems) implements CustomPacketPayload {
	public static final Type<SortRequest> TYPE = new Type<>(QualityOfLife.id("sort"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SortRequest> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, SortRequest::menu, ByteBufCodecs.BOOL, SortRequest::ownItems, SortRequest::new
	);

	@Override
	public Type<SortRequest> type() {
		return TYPE;
	}
}
