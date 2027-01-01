package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.machine.CountedIngredient;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/** One recipe of a machine, as Roughly Enough Items lists it. */
class MachineDisplay extends BasicDisplay {
	private final Machine machine;
	final float bonusChance;
	final int time;

	MachineDisplay(Machine machine, RecipeHolder<MachineRecipe> holder) {
		super(
			holder.value().ingredients().stream().map(MachineDisplay::entries).toList(),
			List.of(EntryIngredients.of(holder.value().result())),
			Optional.of(holder.id().identifier())
		);
		this.machine = machine;
		this.bonusChance = holder.value().bonusChance();
		this.time = holder.value().time();
	}

	@SuppressWarnings("deprecation")
	private static EntryIngredient entries(CountedIngredient ingredient) {
		return EntryIngredients.ofItemStacks(ingredient.ingredient().items().map(item -> new net.minecraft.world.item.ItemStack(item, ingredient.count())).toList());
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return ReiPlugin.category(this.machine);
	}

	/** Recipes are read from the game each time, so there is nothing to save. */
	@Override
	public @Nullable DisplaySerializer<MachineDisplay> getSerializer() {
		return null;
	}
}
