package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.machine.CountedIngredient;
import com.extractmaps.bigfatmod.machine.MachineInput;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * One or two items that become molten metal in a crucible.
 *
 * @param ingots how much metal comes out
 * @param time   in ticks
 */
public record MeltingRecipe(List<CountedIngredient> ingredients, Fluid metal, int ingots, int time) implements Recipe<MachineInput> {
	public static final MapCodec<MeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				CountedIngredient.CODEC.listOf(1, 2).fieldOf("ingredients").forGetter(MeltingRecipe::ingredients),
				BuiltInRegistries.FLUID.byNameCodec().fieldOf("metal").forGetter(MeltingRecipe::metal),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("ingots", 1).forGetter(MeltingRecipe::ingots),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", 100).forGetter(MeltingRecipe::time)
			)
			.apply(i, MeltingRecipe::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> STREAM_CODEC = StreamCodec.composite(
		CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()),
		MeltingRecipe::ingredients,
		ByteBufCodecs.registry(Registries.FLUID),
		MeltingRecipe::metal,
		ByteBufCodecs.VAR_INT,
		MeltingRecipe::ingots,
		ByteBufCodecs.VAR_INT,
		MeltingRecipe::time,
		MeltingRecipe::new
	);

	/** Whether some recipe uses this item. Works on the server and on the player's side. */
	public static boolean uses(Level level, ItemStack stack) {
		return level.recipeAccess()
			.getSynchronizedRecipes()
			.getAllOfType(ModRecipes.MELTING)
			.stream()
			.anyMatch(holder -> holder.value().ingredients.stream().anyMatch(i -> i.ingredient().test(stack)));
	}

	/** The recipe these items are enough for. An alloy goes before melting one of its parts alone. */
	public static @Nullable MeltingRecipe find(Level level, MachineInput input) {
		MeltingRecipe best = null;
		for (var holder : level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.MELTING)) {
			MeltingRecipe recipe = holder.value();
			if ((best == null || recipe.ingredients.size() > best.ingredients.size()) && recipe.matches(input, level)) {
				best = recipe;
			}
		}

		return best;
	}

	/** The slot that each ingredient is taken from, or null when something is missing. */
	public @Nullable List<Integer> slotsFor(MachineInput input) {
		List<Integer> slots = new ArrayList<>();
		for (CountedIngredient ingredient : this.ingredients) {
			int slot = 0;
			while (slot < input.size() && (slots.contains(slot) || !ingredient.isMetBy(input.getItem(slot)))) {
				slot++;
			}

			if (slot == input.size()) {
				return null;
			}

			slots.add(slot);
		}

		return slots;
	}

	@Override
	public boolean matches(MachineInput input, Level level) {
		return this.slotsFor(input) != null;
	}

	/** The result is metal, which is not an item. */
	@Override
	public ItemStack assemble(MachineInput input) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<MeltingRecipe> getSerializer() {
		return ModRecipes.MELTING_SERIALIZER;
	}

	@Override
	public RecipeType<MeltingRecipe> getType() {
		return ModRecipes.MELTING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.STONECUTTER;
	}
}
