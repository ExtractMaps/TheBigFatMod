package com.extractmaps.bigfatmod.world;

import com.extractmaps.bigfatmod.world.gen.BoardwalkFeature;
import com.extractmaps.bigfatmod.world.gen.CliffCondition;
import com.extractmaps.bigfatmod.world.gen.FieldsFeature;
import com.extractmaps.bigfatmod.world.gen.HangingStrandsDecorator;
import com.extractmaps.bigfatmod.world.gen.PatchworkFeature;
import com.extractmaps.bigfatmod.world.gen.PoolFeature;
import com.extractmaps.bigfatmod.world.gen.RoundFoliagePlacer;
import com.extractmaps.bigfatmod.world.gen.RowsPlacement;
import com.extractmaps.bigfatmod.world.gen.SeaStackFeature;
import com.extractmaps.bigfatmod.world.gen.WaterfallFeature;
import com.extractmaps.bigfatmod.world.gen.WillowFoliagePlacer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** Our own building blocks for the world generation data files. */
public final class WorldGenTypes {
	public static final FoliagePlacerType<WillowFoliagePlacer> WILLOW_FOLIAGE = Registry.register(
		BuiltInRegistries.FOLIAGE_PLACER_TYPE, BigFatWorld.id("willow_foliage_placer"), new FoliagePlacerType<>(WillowFoliagePlacer.CODEC)
	);
	public static final FoliagePlacerType<RoundFoliagePlacer> ROUND_FOLIAGE = Registry.register(
		BuiltInRegistries.FOLIAGE_PLACER_TYPE, BigFatWorld.id("round_foliage_placer"), new FoliagePlacerType<>(RoundFoliagePlacer.CODEC)
	);
	public static final TreeDecoratorType<HangingStrandsDecorator> HANGING_STRANDS = Registry.register(
		BuiltInRegistries.TREE_DECORATOR_TYPE, BigFatWorld.id("hanging_strands"), new TreeDecoratorType<>(HangingStrandsDecorator.CODEC)
	);

	private WorldGenTypes() {
	}

	static void init() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("fields"), FieldsFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("patchwork"), PatchworkFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("waterfall"), WaterfallFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("boardwalk"), BoardwalkFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("pool"), PoolFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("sea_stack"), SeaStackFeature.CODEC);
		Registry.register(BuiltInRegistries.MATERIAL_CONDITION_TYPE, BigFatWorld.id("cliff"), CliffCondition.CODEC);
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, BigFatWorld.id("rows"), RowsPlacement.CODEC);
	}
}
