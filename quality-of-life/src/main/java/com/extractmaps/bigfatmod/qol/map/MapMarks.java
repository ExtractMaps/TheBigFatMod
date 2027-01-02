package com.extractmaps.bigfatmod.qol.map;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What the server adds to the map of a player.
 *
 * @param waystones the ones the player has found
 * @param graves    the player's own
 * @param monsters  whether the map may show where monsters are
 */
public record MapMarks(List<Named> waystones, List<GlobalPos> graves, boolean monsters) implements CustomPacketPayload {
	public static final MapMarks NONE = new MapMarks(List.of(), List.of(), true);
	public static final Type<MapMarks> TYPE = new Type<>(QualityOfLife.id("map_marks"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MapMarks> CODEC = StreamCodec.composite(
		Named.CODEC.apply(ByteBufCodecs.list()), MapMarks::waystones,
		GlobalPos.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), MapMarks::graves,
		ByteBufCodecs.BOOL, MapMarks::monsters,
		MapMarks::new
	);

	public record Named(GlobalPos place, String name) {
		static final StreamCodec<RegistryFriendlyByteBuf, Named> CODEC = StreamCodec.composite(
			GlobalPos.STREAM_CODEC, Named::place, ByteBufCodecs.STRING_UTF8, Named::name, Named::new
		);
	}

	@Override
	public Type<MapMarks> type() {
		return TYPE;
	}
}
