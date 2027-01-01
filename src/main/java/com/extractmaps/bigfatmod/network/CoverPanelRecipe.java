package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Four cable anchors around any full block. */
public class CoverPanelRecipe extends CustomRecipe {
	private static final int MADE = 4;
	public static final RecipeSerializer<CoverPanelRecipe> SERIALIZER = new RecipeSerializer<>(
		MapCodec.unit(CoverPanelRecipe::new), StreamCodec.<RegistryFriendlyByteBuf, CoverPanelRecipe>unit(new CoverPanelRecipe())
	);

	private static @Nullable BlockState look(CraftingInput input) {
		if (input.width() != 3 || input.height() != 3 || input.ingredientCount() != 5) {
			return null;
		}

		for (int slot = 1; slot < 9; slot += 2) {
			if (!input.getItem(slot).is(ModItems.CABLE_ANCHOR)) {
				return null;
			}
		}

		return CoverPanelItem.lookOf(input.getItem(4));
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return look(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		BlockState look = look(input);
		return look == null ? ItemStack.EMPTY : CoverPanelItem.of(look, MADE);
	}

	@Override
	public RecipeSerializer<CoverPanelRecipe> getSerializer() {
		return SERIALIZER;
	}
}
