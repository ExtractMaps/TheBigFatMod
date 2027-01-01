package com.extractmaps.bigfatmod.world;

import com.extractmaps.bigfatmod.world.gen.BoardwalkFeature;
import com.extractmaps.bigfatmod.world.gen.BottleTrunkPlacer;
import com.extractmaps.bigfatmod.world.gen.ButtressDecorator;
import com.extractmaps.bigfatmod.world.gen.BridgeFeature;
import com.extractmaps.bigfatmod.world.gen.ByBiomeRule;
import com.extractmaps.bigfatmod.world.gen.CliffCondition;
import com.extractmaps.bigfatmod.world.gen.CraterFeature;
import com.extractmaps.bigfatmod.world.gen.CrystalFeature;
import com.extractmaps.bigfatmod.world.gen.FieldsFeature;
import com.extractmaps.bigfatmod.world.gen.GiantCapFeature;
import com.extractmaps.bigfatmod.world.gen.HangingStrandsDecorator;
import com.extractmaps.bigfatmod.world.gen.PalmFoliagePlacer;
import com.extractmaps.bigfatmod.world.gen.PatchworkFeature;
import com.extractmaps.bigfatmod.world.gen.PoolFeature;
import com.extractmaps.bigfatmod.world.gen.RootPillarFeature;
import com.extractmaps.bigfatmod.world.gen.RoundFoliagePlacer;
import com.extractmaps.bigfatmod.world.gen.RowsPlacement;
import com.extractmaps.bigfatmod.world.gen.SeaStackFeature;
import com.extractmaps.bigfatmod.world.gen.WaterfallFeature;
import com.extractmaps.bigfatmod.world.gen.WillowFoliagePlacer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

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

	public static final FoliagePlacerType<PalmFoliagePlacer> PALM_FOLIAGE = Registry.register(
		BuiltInRegistries.FOLIAGE_PLACER_TYPE, BigFatWorld.id("palm_foliage_placer"), new FoliagePlacerType<>(PalmFoliagePlacer.CODEC)
	);
	public static final TrunkPlacerType<BottleTrunkPlacer> BOTTLE_TRUNK = Registry.register(
		BuiltInRegistries.TRUNK_PLACER_TYPE, BigFatWorld.id("bottle_trunk_placer"), new TrunkPlacerType<>(BottleTrunkPlacer.CODEC)
	);
	public static final TreeDecoratorType<ButtressDecorator> BUTTRESS = Registry.register(
		BuiltInRegistries.TREE_DECORATOR_TYPE, BigFatWorld.id("buttress"), new TreeDecoratorType<>(ButtressDecorator.CODEC)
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
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("giant_cap"), GiantCapFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("root_pillar"), RootPillarFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("bridge"), BridgeFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("crater"), CraterFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BigFatWorld.id("crystal"), CrystalFeature.CODEC);
		Registry.register(BuiltInRegistries.MATERIAL_RULE_TYPE, BigFatWorld.id("by_biome"), ByBiomeRule.CODEC);
		Registry.register(BuiltInRegistries.MATERIAL_CONDITION_TYPE, BigFatWorld.id("cliff"), CliffCondition.CODEC);
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, BigFatWorld.id("rows"), RowsPlacement.CODEC);
	}
}
