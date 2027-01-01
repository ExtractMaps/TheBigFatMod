package com.extractmaps.bigfatmod.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** An ingredient with a count of 0 has to be there, but is not used up. */
public record CountedIngredient(Ingredient ingredient, int count) {
	public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(
		i -> i.group(
				Ingredient.CODEC.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
				ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
			)
			.apply(i, CountedIngredient::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
		Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient, ByteBufCodecs.VAR_INT, CountedIngredient::count, CountedIngredient::new
	);

	public boolean isKept() {
		return this.count == 0;
	}

	public boolean isMetBy(ItemStack stack) {
		return stack.getCount() >= this.count && this.ingredient.test(stack);
	}
}
