package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.milling.MillingRecipe;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/** One millstone recipe, as Roughly Enough Items lists it. */
class MillingDisplay extends BasicDisplay {
	final float bonusChance;
	final int time;

	MillingDisplay(RecipeHolder<MillingRecipe> holder) {
		super(
			List.of(EntryIngredients.ofIngredient(holder.value().input())),
			List.of(EntryIngredients.of(holder.value().result())),
			Optional.of(holder.id().identifier())
		);
		this.bonusChance = holder.value().bonusChance();
		this.time = holder.value().time();
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return ReiPlugin.MILLING;
	}

	/** Recipes are read from the game each time, so there is nothing to save. */
	@Override
	public @Nullable DisplaySerializer<MillingDisplay> getSerializer() {
		return null;
	}
}
