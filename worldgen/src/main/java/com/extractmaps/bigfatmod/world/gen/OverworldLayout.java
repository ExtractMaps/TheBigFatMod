package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * Gives our biomes their place in the Overworld. The game lists which biome belongs to which climate. We go through that list and
 * hand the mild climate to the Hearthlands, where the biome also changes from one side of a river or ridge to the other.
 */
public final class OverworldLayout {
	public static final ResourceKey<Biome> HEDGEROW_VALE = key("hedgerow_vale");
	public static final ResourceKey<Biome> OLD_ORCHARD = key("old_orchard");
	public static final ResourceKey<Biome> BLUEBELL_WOOD = key("bluebell_wood");
	public static final ResourceKey<Biome> WILLOWMERE = key("willowmere");
	public static final ResourceKey<Biome> THATCH_DOWNS = key("thatch_downs");
	public static final List<ResourceKey<Biome>> HEARTHLANDS = List.of(HEDGEROW_VALE, OLD_ORCHARD, BLUEBELL_WOOD, WILLOWMERE, THATCH_DOWNS);

	private static final Climate.Parameter COOL = Climate.Parameter.span(-0.45F, -0.15F);
	private static final Climate.Parameter MILD = Climate.Parameter.span(-0.15F, 0.2F);
	private static final long MID_INLAND = Climate.quantizeCoord(0.03F);
	private static final long FLAT = Climate.quantizeCoord(0.05F);
	private static final long LOWLAND = Climate.quantizeCoord(0.27F);
	private static final Set<ResourceKey<Biome>> REPLACED = Set.of(
		Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS, Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST
	);

	private OverworldLayout() {
	}

	public static Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> withOurBiomes(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> output) {
		return entry -> {
			Climate.ParameterPoint point = entry.getFirst();
			ResourceKey<Biome> biome = entry.getSecond();
			if (biome == Biomes.SWAMP) {
				// One entry covers cool and mild, so it is split between the swamp and Willowmere.
				output.accept(Pair.of(withTemperature(point, COOL), biome));
				output.accept(Pair.of(withTemperature(point, MILD), WILLOWMERE));
			} else if (point.temperature().equals(MILD) && REPLACED.contains(biome)) {
				output.accept(Pair.of(point, hearthland(point, biome)));
			} else {
				output.accept(entry);
			}
		};
	}

	private static ResourceKey<Biome> hearthland(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean nearSide = point.weirdness().max() <= 0L;
		boolean midInland = point.continentalness().min() >= MID_INLAND;
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = (point.humidity().min() + point.humidity().max()) / 2L;
		if (flat && lowland(point) && humidity > Climate.quantizeCoord(0.1F)) {
			return WILLOWMERE;
		} else if (humidity < Climate.quantizeCoord(-0.35F)) {
			return midInland && !nearSide ? Biomes.SUNFLOWER_PLAINS : THATCH_DOWNS;
		} else if (humidity < Climate.quantizeCoord(-0.1F)) {
			return nearSide || flat ? HEDGEROW_VALE : THATCH_DOWNS;
		} else if (humidity < Climate.quantizeCoord(0.1F)) {
			return nearSide ? OLD_ORCHARD : Biomes.FOREST;
		} else if (humidity < Climate.quantizeCoord(0.3F)) {
			return nearSide ? BLUEBELL_WOOD : flat ? Biomes.BIRCH_FOREST : Biomes.OLD_GROWTH_BIRCH_FOREST;
		} else {
			return nearSide ? vanilla : BLUEBELL_WOOD;
		}
	}

	/** The low ground on both sides of a river. */
	private static boolean lowland(Climate.ParameterPoint point) {
		return Math.max(Math.abs(point.weirdness().min()), Math.abs(point.weirdness().max())) <= LOWLAND;
	}

	private static Climate.ParameterPoint withTemperature(Climate.ParameterPoint point, Climate.Parameter temperature) {
		return new Climate.ParameterPoint(
			temperature, point.humidity(), point.continentalness(), point.erosion(), point.depth(), point.weirdness(), point.offset()
		);
	}

	private static ResourceKey<Biome> key(String name) {
		return ResourceKey.create(Registries.BIOME, BigFatWorld.id(name));
	}
}
