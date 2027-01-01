package com.extractmaps.bigfatmod;

import com.extractmaps.bigfatmod.crystal.WaterMixing;
import com.extractmaps.bigfatmod.gen.Meteorites;
import com.extractmaps.bigfatmod.machine.LowPowerWarning;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.progression.ProgressionTip;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModCreativeTab;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public class BigFatMod implements ModInitializer {
	public static final String MOD_ID = "bigfatmod";

	/** The world generation part is still a mod of its own, and has some blocks and items that machines need too. */
	public static final boolean HAS_WORLD_MOD = FabricLoader.getInstance().isModLoaded("bigfatmod_world");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModFluids.init();
		ModBlocks.init();
		ModItems.init();
		ModBlockEntities.init();
		ModRecipes.init();
		ModMenus.init();
		ModCreativeTab.init();
		Meteorites.init();
		WaterMixing.init();
		Power.init();
		ProgressionTip.init();
		PayloadTypeRegistry.clientboundPlay().register(ProgressionTip.TYPE, ProgressionTip.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LowPowerWarning.TYPE, LowPowerWarning.CODEC);
	}
}
