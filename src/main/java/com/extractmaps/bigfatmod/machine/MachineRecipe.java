package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.BigFatMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** One or more items worked into another by a turning machine, with a chance of one extra result. */
public class MachineRecipe implements Recipe<MachineInput> {
	public static final int DEFAULT_TIME = 100;

	/** What is done to the items. Every machine does one of these. */
	public static final class Kind {
		private final String name;
		public final RecipeType<MachineRecipe> type = new RecipeType<>() {
			@Override
			public String toString() {
				return BigFatMod.id(Kind.this.name).toString();
			}
		};
		public final RecipeSerializer<MachineRecipe> serializer;

		public Kind(String name) {
			this.name = name;
			MapCodec<MachineRecipe> codec = RecordCodecBuilder.mapCodec(
				i -> i.group(
						CountedIngredient.CODEC.listOf(1, 4).fieldOf("ingredients").forGetter(MachineRecipe::ingredients),
						ItemStackTemplate.CODEC.fieldOf("result").forGetter(MachineRecipe::result),
						Codec.floatRange(0.0F, 1.0F).optionalFieldOf("bonus_chance", 0.0F).forGetter(MachineRecipe::bonusChance),
						ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(MachineRecipe::time)
					)
					.apply(i, this::recipe)
			);
			StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec = StreamCodec.composite(
				CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()),
				MachineRecipe::ingredients,
				ItemStackTemplate.STREAM_CODEC,
				MachineRecipe::result,
				ByteBufCodecs.FLOAT,
				MachineRecipe::bonusChance,
				ByteBufCodecs.VAR_INT,
				MachineRecipe::time,
				this::recipe
			);
			this.serializer = new RecipeSerializer<>(codec, streamCodec);
		}

		public String name() {
			return this.name;
		}

		private MachineRecipe recipe(List<CountedIngredient> ingredients, ItemStackTemplate result, float bonusChance, int time) {
			return new MachineRecipe(this, ingredients, result, bonusChance, time);
		}

		/** Whether some recipe uses this item. Works on the server and on the player's side. */
		public boolean uses(Level level, ItemStack stack) {
			return level.recipeAccess()
				.getSynchronizedRecipes()
				.getAllOfType(this.type)
				.stream()
				.anyMatch(holder -> holder.value().ingredients.stream().anyMatch(i -> i.ingredient().test(stack)));
		}

		/** The recipe these items are enough for. When there are several, the one that needs the most kinds of items. */
		public @Nullable MachineRecipe find(Level level, MachineInput input) {
			MachineRecipe best = null;
			for (var holder : level.recipeAccess().getSynchronizedRecipes().getAllOfType(this.type)) {
				MachineRecipe recipe = holder.value();
				if ((best == null || recipe.ingredients.size() > best.ingredients.size()) && recipe.matches(input, level)) {
					best = recipe;
				}
			}

			return best;
		}
	}

	private final Kind kind;
	private final List<CountedIngredient> ingredients;
	private final ItemStackTemplate result;
	private final float bonusChance;
	private final int time;

	private MachineRecipe(Kind kind, List<CountedIngredient> ingredients, ItemStackTemplate result, float bonusChance, int time) {
		this.kind = kind;
		this.ingredients = ingredients;
		this.result = result;
		this.bonusChance = bonusChance;
		this.time = time;
	}

	public List<CountedIngredient> ingredients() {
		return this.ingredients;
	}

	/** Without the bonus. */
	public ItemStackTemplate result() {
		return this.result;
	}

	public float bonusChance() {
		return this.bonusChance;
	}

	/** Ticks that one round takes at the speed of a hand crank. */
	public int time() {
		return this.time;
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

	@Override
	public ItemStack assemble(MachineInput input) {
		return this.result.create();
	}

	/** Keeps the recipe out of the recipe book, which has no page for machines. */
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
	public RecipeSerializer<MachineRecipe> getSerializer() {
		return this.kind.serializer;
	}

	@Override
	public RecipeType<MachineRecipe> getType() {
		return this.kind.type;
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
