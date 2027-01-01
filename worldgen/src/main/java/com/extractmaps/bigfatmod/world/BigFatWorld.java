package com.extractmaps.bigfatmod.world;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The world generation part. It is a mod of its own for now, but every block and biome is already in the "bigfatmod" namespace,
 * so worlds keep working when it is merged with the technology part.
 */
public class BigFatWorld implements ModInitializer {
	public static final String NAMESPACE = "bigfatmod";
	public static final Logger LOGGER = LoggerFactory.getLogger("The Big Fat Mod: World");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(NAMESPACE, path);
	}

	@Override
	public void onInitialize() {
		WorldBlocks.init();
		WorldItems.init();
		WorldGenTypes.init();
		WorldInteractions.init();
		// A meteorite can come down anywhere, also in the land of the game itself.
		BiomeModifications.addFeature(
			BiomeSelectors.tag(BiomeTags.IS_OVERWORLD).and(BiomeSelectors.tag(BiomeTags.IS_OCEAN).negate()), GenerationStep.Decoration.SURFACE_STRUCTURES,
			ResourceKey.create(Registries.PLACED_FEATURE, id("meteorites"))
		);
		BiomeModifications.addFeature(
			BiomeSelectors.includeByKey(Biomes.RIVER), GenerationStep.Decoration.SURFACE_STRUCTURES, ResourceKey.create(Registries.PLACED_FEATURE, id("stone_bridges"))
		);
	}
}
