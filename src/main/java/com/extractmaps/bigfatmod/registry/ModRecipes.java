package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.milling.MillingRecipe;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeType;

public final class ModRecipes {
	public static final RecipeType<MillingRecipe> MILLING = Registry.register(
		BuiltInRegistries.RECIPE_TYPE, BigFatMod.id("milling"), new RecipeType<MillingRecipe>() {
			@Override
			public String toString() {
				return "bigfatmod:milling";
			}
		}
	);

	private ModRecipes() {
	}

	public static void init() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, BigFatMod.id("milling"), MillingRecipe.SERIALIZER);
		// Screens need to know what can be ground.
		RecipeSynchronization.synchronizeRecipeSerializer(MillingRecipe.SERIALIZER);
	}
}
