package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.steam.CastingRecipe;
import com.extractmaps.bigfatmod.steam.MeltingRecipe;
import com.extractmaps.bigfatmod.steam.Station;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/** One recipe of the crucible or the casting table, as Roughly Enough Items lists it. */
class StationDisplay extends BasicDisplay {
	private final Station station;
	final int ingots;
	final int time;

	private StationDisplay(Station station, List<EntryIngredient> inputs, EntryIngredient output, Identifier id, int ingots, int time) {
		super(inputs, List.of(output), Optional.of(id));
		this.station = station;
		this.ingots = ingots;
		this.time = time;
	}

	static StationDisplay melting(RecipeHolder<MeltingRecipe> holder) {
		MeltingRecipe recipe = holder.value();
		List<EntryIngredient> inputs = recipe.ingredients().stream().map(MachineDisplay::entries).toList();
		return new StationDisplay(Station.CRUCIBLE, inputs, metal(recipe.metal(), recipe.ingots()), holder.id().identifier(), recipe.ingots(), recipe.time());
	}

	static StationDisplay casting(RecipeHolder<CastingRecipe> holder) {
		CastingRecipe recipe = holder.value();
		List<EntryIngredient> inputs = List.of(metal(recipe.metal(), recipe.ingots()));
		return new StationDisplay(Station.CASTING_TABLE, inputs, EntryIngredients.of(recipe.result()), holder.id().identifier(), recipe.ingots(), recipe.time());
	}

	private static EntryIngredient metal(Fluid fluid, int ingots) {
		return EntryIngredients.of(fluid, ingots * FluidConstants.INGOT);
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return ReiPlugin.category(this.station);
	}

	/** Recipes are read from the game each time, so there is nothing to save. */
	@Override
	public @Nullable DisplaySerializer<StationDisplay> getSerializer() {
		return null;
	}
}
