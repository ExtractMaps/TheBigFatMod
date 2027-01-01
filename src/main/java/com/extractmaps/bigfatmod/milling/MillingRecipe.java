package com.extractmaps.bigfatmod.milling;

import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** One item ground into another, with a chance of one extra result. */
public class MillingRecipe extends SingleItemRecipe {
	public static final int DEFAULT_TIME = 100;
	public static final MapCodec<MillingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
				Ingredient.CODEC.fieldOf("ingredient").forGetter(SingleItemRecipe::input),
				ItemStackTemplate.CODEC.fieldOf("result").forGetter(MillingRecipe::result),
				Codec.floatRange(0.0F, 1.0F).optionalFieldOf("bonus_chance", 0.0F).forGetter(MillingRecipe::bonusChance),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(MillingRecipe::time)
			)
			.apply(i, MillingRecipe::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, MillingRecipe> STREAM_CODEC = StreamCodec.composite(
		Recipe.CommonInfo.STREAM_CODEC,
		r -> r.commonInfo,
		Ingredient.CONTENTS_STREAM_CODEC,
		SingleItemRecipe::input,
		ItemStackTemplate.STREAM_CODEC,
		MillingRecipe::result,
		ByteBufCodecs.FLOAT,
		MillingRecipe::bonusChance,
		ByteBufCodecs.VAR_INT,
		MillingRecipe::time,
		MillingRecipe::new
	);
	public static final RecipeSerializer<MillingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final float bonusChance;
	private final int time;

	public MillingRecipe(Recipe.CommonInfo commonInfo, Ingredient input, ItemStackTemplate result, float bonusChance, int time) {
		super(commonInfo, input, result);
		this.bonusChance = bonusChance;
		this.time = time;
	}

	/** Works on the server and on the player's side. */
	public static boolean canGrind(Level level, ItemStack stack) {
		return level.recipeAccess().getSynchronizedRecipes().getFirstMatch(ModRecipes.MILLING, new SingleRecipeInput(stack), level).isPresent();
	}

	/** Without the bonus. */
	@Override
	public ItemStackTemplate result() {
		return super.result();
	}

	public float bonusChance() {
		return this.bonusChance;
	}

	/** Ticks to grind one item at the speed of a hand crank. */
	public int time() {
		return this.time;
	}

	@Override
	public RecipeSerializer<MillingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<MillingRecipe> getType() {
		return ModRecipes.MILLING;
	}

	@Override
	public String group() {
		return "";
	}

	/** Keeps the recipe out of the recipe book, which has no page for the millstone. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.STONECUTTER;
	}
}
