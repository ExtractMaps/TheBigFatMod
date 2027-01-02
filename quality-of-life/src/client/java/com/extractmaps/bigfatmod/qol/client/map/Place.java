package com.extractmaps.bigfatmod.qol.client.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.GlobalPos;

/**
 * A spot that the player saved.
 *
 * @param letter  what stands in its square
 * @param visible whether it shows in the world and on the minimap. The big map always has it
 */
public record Place(GlobalPos pos, String name, String letter, int color, boolean visible) {
	static final int[] COLORS = {0x3E8BE0, 0xD9822B, 0x9A4BD8, 0x3DA35D, 0xC9403A, 0xD1B02F, 0x2BA7A7, 0x6B7280};
	static final Codec<Place> CODEC = RecordCodecBuilder.create(
		i -> i.group(
				GlobalPos.CODEC.fieldOf("pos").forGetter(Place::pos),
				Codec.STRING.fieldOf("name").forGetter(Place::name),
				Codec.STRING.fieldOf("letter").forGetter(Place::letter),
				Codec.INT.fieldOf("color").forGetter(Place::color),
				Codec.BOOL.optionalFieldOf("visible", true).forGetter(Place::visible)
			)
			.apply(i, Place::new)
	);

	/** The first letter of the name. */
	static String letterOf(String name) {
		String trimmed = name.trim();
		return trimmed.isEmpty() ? "?" : trimmed.substring(0, trimmed.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
	}
}
