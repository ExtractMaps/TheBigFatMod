package com.extractmaps.bigfatmod.tech;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

/** Stays in the crafting grid and wears down by one each time it is used in a recipe. */
public class ForgeHammerItem extends Item {
	public ForgeHammerItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public @Nullable ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
			return null;
		}

		ItemStack worn = stack.copyWithCount(1);
		worn.setDamageValue(stack.getDamageValue() + 1);
		return ItemStackTemplate.fromNonEmptyStack(worn);
	}
}
