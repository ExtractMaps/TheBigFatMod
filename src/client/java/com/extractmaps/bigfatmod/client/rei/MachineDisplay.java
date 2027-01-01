package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.machine.CountedIngredient;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/** One recipe of a machine, as Roughly Enough Items lists it. */
class MachineDisplay extends BasicDisplay {
	private final MachineRecipe.Kind kind;
	final int time;
	/** Which inputs are needed but not used up. */
	final List<Boolean> kept;

	MachineDisplay(MachineRecipe.Kind kind, RecipeHolder<MachineRecipe> holder) {
		super(
			holder.value().ingredients().stream().map(MachineDisplay::entries).toList(),
			List.of(EntryIngredients.of(holder.value().result())),
			Optional.of(holder.id().identifier())
		);
		this.kind = kind;
		this.time = holder.value().time();
		this.kept = holder.value().ingredients().stream().map(CountedIngredient::isKept).toList();
	}

	@SuppressWarnings("deprecation")
	static EntryIngredient entries(CountedIngredient ingredient) {
		int count = Math.max(1, ingredient.count());
		EntryIngredient entries = EntryIngredients.ofItemStacks(ingredient.ingredient().items().map(item -> new net.minecraft.world.item.ItemStack(item, count)).toList());
		if (ingredient.isKept()) {
			entries.forEach(entry -> entry.tooltip(Component.translatable("gui.bigfatmod.not_used_up").withStyle(ChatFormatting.GRAY)));
		}

		return entries;
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return ReiPlugin.category(this.kind);
	}

	/** Recipes are read from the game each time, so there is nothing to save. */
	@Override
	public @Nullable DisplaySerializer<MachineDisplay> getSerializer() {
		return null;
	}
}
