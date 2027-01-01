package com.extractmaps.bigfatmod;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModCreativeTab;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.rotation.RotationNetworks;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class BigFatMod implements ModInitializer {
	public static final String MOD_ID = "bigfatmod";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModFluids.init();
		ModBlocks.init();
		ModItems.init();
		ModBlockEntities.init();
		ModRecipes.init();
		ModMenus.init();
		ModCreativeTab.init();
		RotationNetworks.init();
	}
}
