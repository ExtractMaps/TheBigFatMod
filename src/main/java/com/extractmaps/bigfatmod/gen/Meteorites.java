package com.extractmaps.bigfatmod.gen;

import com.extractmaps.bigfatmod.BigFatMod;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Meteorites and crashed spacecraft, the source of novium and templates. */
public final class Meteorites {
	private Meteorites() {
	}

	public static void init() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatMod.id("fallen_meteorite"), MeteoriteFeature.CODEC);
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, BigFatMod.id("spread"), SpreadPlacement.CODEC);
		if (BigFatMod.HAS_WORLD_MOD) {
			// That mod has meteorites and wrecks of its own, and ours stay away. This adds what only our machines need to them.
			ResourceLoader.registerBuiltinPack(
				BigFatMod.id("with_world_mod"), FabricLoader.getInstance().getModContainer(BigFatMod.MOD_ID).orElseThrow(), PackActivationType.ALWAYS_ENABLED
			);
		}
	}
}
