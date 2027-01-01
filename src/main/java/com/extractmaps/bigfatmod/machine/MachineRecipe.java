package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.BigFatMod;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** One or more items worked into another by a machine. */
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
						ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(MachineRecipe::time)
					)
					.apply(i, this::recipe)
			);
			StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec = StreamCodec.composite(
				CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()),
				MachineRecipe::ingredients,
				ItemStackTemplate.STREAM_CODEC,
				MachineRecipe::result,
				ByteBufCodecs.VAR_INT,
				MachineRecipe::time,
				this::recipe
			);
			this.serializer = new RecipeSerializer<>(codec, streamCodec);
		}

		public String name() {
			return this.name;
		}

		private MachineRecipe recipe(List<CountedIngredient> ingredients, ItemStackTemplate result, int time) {
			return new MachineRecipe(this, ingredients, result, time);
		}

		/** Whether some recipe uses this item. Works on the server and on the player's side. */
		public boolean uses(Level level, ItemStack stack) {
			return level.recipeAccess()
				.getSynchronizedRecipes()
				.getAllOfType(this.type)
				.stream()
				.anyMatch(holder -> holder.value().ingredients.stream().anyMatch(i -> i.ingredient().test(stack)));
		}

		/** The recipes these items are enough for, in a fixed order. Of those, only the ones that need the most kinds of items. */
		public List<MachineRecipe> findAll(Level level, MachineInput input) {
			List<RecipeHolder<MachineRecipe>> found = level.recipeAccess()
				.getSynchronizedRecipes()
				.getAllOfType(this.type)
				.stream()
				.filter(holder -> holder.value().matches(input, level))
				.toList();
			int most = found.stream().mapToInt(holder -> holder.value().ingredients.size()).max().orElse(0);
			return found.stream()
				.filter(holder -> holder.value().ingredients.size() == most)
				.sorted(Comparator.comparing(holder -> holder.id().identifier().toString()))
				.map(RecipeHolder::value)
				.toList();
		}
	}

	private final Kind kind;
	private final List<CountedIngredient> ingredients;
	private final ItemStackTemplate result;
	private final int time;

	private MachineRecipe(Kind kind, List<CountedIngredient> ingredients, ItemStackTemplate result, int time) {
		this.kind = kind;
		this.ingredients = ingredients;
		this.result = result;
		this.time = time;
	}

	public List<CountedIngredient> ingredients() {
		return this.ingredients;
	}

	public ItemStackTemplate result() {
		return this.result;
	}

	/** Ticks that one round takes. */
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
