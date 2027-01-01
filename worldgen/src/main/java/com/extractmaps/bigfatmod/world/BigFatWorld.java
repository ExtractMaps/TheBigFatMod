package com.extractmaps.bigfatmod.world;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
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
	}
}
