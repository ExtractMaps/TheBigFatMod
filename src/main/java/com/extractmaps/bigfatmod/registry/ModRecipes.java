package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.network.CoverPanelRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModRecipes {
	public static final MachineRecipe.Kind CRUSHING = register("crushing");
	public static final MachineRecipe.Kind PRESSING = register("pressing");
	public static final MachineRecipe.Kind ALLOYING = register("alloying");
	public static final MachineRecipe.Kind CHARGING = register("charging");
	public static final MachineRecipe.Kind ETCHING = register("etching");
	/** Done by items that lie in water, not by a machine. */
	public static final MachineRecipe.Kind WATER_MIXING = register("water_mixing");

	private ModRecipes() {
	}

	public static void init() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, BigFatMod.id("cover_panel"), CoverPanelRecipe.SERIALIZER);
	}

	private static MachineRecipe.Kind register(String name) {
		MachineRecipe.Kind kind = new MachineRecipe.Kind(name);
		Registry.register(BuiltInRegistries.RECIPE_TYPE, BigFatMod.id(name), kind.type);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, BigFatMod.id(name), kind.serializer);
		// Screens need to know what can go in.
		RecipeSynchronization.synchronizeRecipeSerializer(kind.serializer);
		return kind;
	}
}
