package com.extractmaps.bigfatmod.steam;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What a casting table makes out of the metal. */
public enum Mould implements StringRepresentable {
	INGOT("ingot"),
	PLATE("plate"),
	GEAR("gear");

	public static final Codec<Mould> CODEC = StringRepresentable.fromEnum(Mould::values);

	private final String name;

	Mould(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
