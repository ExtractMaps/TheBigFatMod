package com.extractmaps.bigfatmod.qol;

import net.minecraft.resources.Identifier;

public final class QualityOfLife {
	/**
	 * The name in front of our textures and tags. It is the one of The Big Fat Mod and not our own mod id, so that
	 * its parts can add to each other's tags, and so that no names change when this mod is merged into it.
	 */
	public static final String NAMESPACE = "bigfatmod";

	private QualityOfLife() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(NAMESPACE, path);
	}
}
