package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import com.mojang.serialization.Codec;

public final class ModComponents {
	/** The NV in a battery that was picked up. */
	public static final DataComponentType<Long> POWER = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("power"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);

	/** Two linked singularities with the same number belong together. */
	public static final DataComponentType<Long> LINK = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("link"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);

	/** Chunks that a meteor compass no longer points to. */
	public static final DataComponentType<List<Long>> SKIPPED = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("skipped_chunks"),
		DataComponentType.<List<Long>>builder().persistent(Codec.LONG.listOf()).networkSynchronized(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list())).build()
	);

	private ModComponents() {
	}

	public static void init() {
	}
}
