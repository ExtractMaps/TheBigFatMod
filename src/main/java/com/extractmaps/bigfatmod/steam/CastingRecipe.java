package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.machine.MachineInput;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * Molten metal that becomes an item in a mould.
 *
 * @param ingots how much metal it takes
 * @param time   in ticks
 */
public record CastingRecipe(Fluid metal, int ingots, Mould mould, ItemStackTemplate result, int time) implements Recipe<MachineInput> {
	public static final MapCodec<CastingRecipe> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				BuiltInRegistries.FLUID.byNameCodec().fieldOf("metal").forGetter(CastingRecipe::metal),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("ingots", 1).forGetter(CastingRecipe::ingots),
				Mould.CODEC.fieldOf("mould").forGetter(CastingRecipe::mould),
				ItemStackTemplate.CODEC.fieldOf("result").forGetter(CastingRecipe::result),
				ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", 60).forGetter(CastingRecipe::time)
			)
			.apply(i, CastingRecipe::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.registry(Registries.FLUID),
		CastingRecipe::metal,
		ByteBufCodecs.VAR_INT,
		CastingRecipe::ingots,
		ByteBufCodecs.idMapper(id -> Mould.values()[id], Mould::ordinal),
		CastingRecipe::mould,
		ItemStackTemplate.STREAM_CODEC,
		CastingRecipe::result,
		ByteBufCodecs.VAR_INT,
		CastingRecipe::time,
		CastingRecipe::new
	);

	public static @Nullable CastingRecipe find(Level level, Fluid metal, Mould mould) {
		for (var holder : level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.CASTING)) {
			if (holder.value().metal == metal && holder.value().mould == mould) {
				return holder.value();
			}
		}

		return null;
	}

	/** Casting tables look for the metal, and never for items. */
	@Override
	public boolean matches(MachineInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(MachineInput input) {
		return this.result.create();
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
	public RecipeSerializer<CastingRecipe> getSerializer() {
		return ModRecipes.CASTING_SERIALIZER;
	}

	@Override
	public RecipeType<CastingRecipe> getType() {
		return ModRecipes.CASTING;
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
