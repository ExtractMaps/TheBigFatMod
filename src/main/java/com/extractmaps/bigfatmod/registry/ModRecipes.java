package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModRecipes {
	public static final MachineRecipe.Kind MILLING = register("milling");
	public static final MachineRecipe.Kind PRESSING = register("pressing");
	public static final MachineRecipe.Kind MIXING = register("mixing");
	public static final MachineRecipe.Kind SAWING = register("sawing");

	private ModRecipes() {
	}

	public static void init() {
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
