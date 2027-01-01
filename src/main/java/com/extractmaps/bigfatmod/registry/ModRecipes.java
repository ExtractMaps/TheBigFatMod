package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.steam.CastingRecipe;
import com.extractmaps.bigfatmod.steam.MeltingRecipe;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public final class ModRecipes {
	public static final MachineRecipe.Kind MILLING = register("milling");
	public static final MachineRecipe.Kind PRESSING = register("pressing");
	public static final MachineRecipe.Kind MIXING = register("mixing");
	public static final MachineRecipe.Kind SAWING = register("sawing");
	public static final RecipeType<MeltingRecipe> MELTING = type("melting");
	public static final RecipeSerializer<MeltingRecipe> MELTING_SERIALIZER = serializer("melting", MeltingRecipe.CODEC, MeltingRecipe.STREAM_CODEC);
	public static final RecipeType<CastingRecipe> CASTING = type("casting");
	public static final RecipeSerializer<CastingRecipe> CASTING_SERIALIZER = serializer("casting", CastingRecipe.CODEC, CastingRecipe.STREAM_CODEC);

	private ModRecipes() {
	}

	public static void init() {
	}

	private static <T extends Recipe<?>> RecipeType<T> type(String name) {
		return Registry.register(BuiltInRegistries.RECIPE_TYPE, BigFatMod.id(name), new RecipeType<>() {
			@Override
			public String toString() {
				return BigFatMod.id(name).toString();
			}
		});
	}

	private static <T extends Recipe<?>> RecipeSerializer<T> serializer(String name, MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
		RecipeSerializer<T> serializer = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, BigFatMod.id(name), new RecipeSerializer<>(codec, streamCodec));
		RecipeSynchronization.synchronizeRecipeSerializer(serializer);
		return serializer;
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
