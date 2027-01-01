package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

/**
 * Gives our biomes their place in the Overworld. The game lists which biome belongs to which climate. We go through that list and
 * hand the mild climate to the Hearthlands, the cool one to Amberwood, and the mountains of both to Highcrown. The biome also changes from one
 * side of a river or ridge to the other.
 */
public final class OverworldLayout {
	public static final ResourceKey<Biome> HEDGEROW_VALE = key("hedgerow_vale");
	public static final ResourceKey<Biome> OLD_ORCHARD = key("old_orchard");
	public static final ResourceKey<Biome> BLUEBELL_WOOD = key("bluebell_wood");
	public static final ResourceKey<Biome> WILLOWMERE = key("willowmere");
	public static final ResourceKey<Biome> THATCH_DOWNS = key("thatch_downs");
	public static final List<ResourceKey<Biome>> HEARTHLANDS = List.of(HEDGEROW_VALE, OLD_ORCHARD, BLUEBELL_WOOD, WILLOWMERE, THATCH_DOWNS);
	public static final ResourceKey<Biome> COPPERLEAF_FOREST = key("copperleaf_forest");
	public static final ResourceKey<Biome> LARCH_SLOPES = key("larch_slopes");
	public static final ResourceKey<Biome> CRANBERRY_BOG = key("cranberry_bog");
	public static final ResourceKey<Biome> SMOKY_HOLLOW = key("smoky_hollow");
	public static final List<ResourceKey<Biome>> AMBERWOOD = List.of(COPPERLEAF_FOREST, LARCH_SLOPES, CRANBERRY_BOG, SMOKY_HOLLOW);
	public static final ResourceKey<Biome> HEATHER_MOOR = key("heather_moor");
	public static final ResourceKey<Biome> TERRACE_FALLS = key("terrace_falls");
	public static final ResourceKey<Biome> CLOUDREST_MEADOWS = key("cloudrest_meadows");
	public static final ResourceKey<Biome> GREYWALL_PEAKS = key("greywall_peaks");
	public static final List<ResourceKey<Biome>> HIGHCROWN = List.of(HEATHER_MOOR, TERRACE_FALLS, CLOUDREST_MEADOWS, GREYWALL_PEAKS);
	public static final ResourceKey<Biome> PEBBLE_COVE = key("pebble_cove");
	public static final ResourceKey<Biome> CHALK_HEADLAND = key("chalk_headland");
	public static final ResourceKey<Biome> TIDEPOOL_SHORE = key("tidepool_shore");
	public static final ResourceKey<Biome> SEA_STACK_COAST = key("sea_stack_coast");
	public static final List<ResourceKey<Biome>> COASTS = List.of(PEBBLE_COVE, CHALK_HEADLAND, TIDEPOOL_SHORE, SEA_STACK_COAST);
	public static final ResourceKey<Biome> HOARFROST_WOOD = key("hoarfrost_wood");
	public static final ResourceKey<Biome> SNOWBOUND_PINES = key("snowbound_pines");
	public static final ResourceKey<Biome> STILLWATER_TARNS = key("stillwater_tarns");
	public static final ResourceKey<Biome> FROSTFERN_GLADE = key("frostfern_glade");
	public static final List<ResourceKey<Biome>> NORTHREACH = List.of(HOARFROST_WOOD, SNOWBOUND_PINES, STILLWATER_TARNS, FROSTFERN_GLADE);
	public static final List<ResourceKey<Biome>> ALL = Stream.of(HEARTHLANDS, AMBERWOOD, HIGHCROWN, COASTS, NORTHREACH).flatMap(List::stream).toList();

	private static final Climate.Parameter FROZEN = Climate.Parameter.span(-1.0F, -0.45F);
	private static final Climate.Parameter WARM = Climate.Parameter.span(0.2F, 1.0F);
	private static final Climate.Parameter COOL = Climate.Parameter.span(-0.45F, -0.15F);
	private static final Climate.Parameter MILD = Climate.Parameter.span(-0.15F, 0.2F);
	private static final Climate.Parameter SHORE = Climate.Parameter.span(-0.19F, -0.11F);
	private static final long CLIFFS = Climate.quantizeCoord(-0.22F);
	private static final long MID_INLAND = Climate.quantizeCoord(0.03F);
	private static final long FLAT = Climate.quantizeCoord(0.05F);
	private static final long LOWLAND = Climate.quantizeCoord(0.27F);
	private static final Climate.Parameter DRY = Climate.Parameter.span(-1.0F, -0.1F);
	private static final Climate.Parameter WET = Climate.Parameter.span(-0.1F, 1.0F);
	private static final Set<ResourceKey<Biome>> COOL_WOODS = Set.of(
		Biomes.PLAINS, Biomes.FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.DAPPLED_FOREST
	);
	private static final Set<ResourceKey<Biome>> HIGH_MEADOWS = Set.of(Biomes.MEADOW, Biomes.CHERRY_GROVE);
	private static final Set<ResourceKey<Biome>> WINDSWEPT = Set.of(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS);
	private static final Set<ResourceKey<Biome>> SLOPES = Set.of(Biomes.GROVE, Biomes.SNOWY_SLOPES);
	private static final Set<ResourceKey<Biome>> PEAKS = Set.of(Biomes.JAGGED_PEAKS, Biomes.FROZEN_PEAKS);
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
				// One entry covers cool and mild land, dry and wet, so it is split between the swamp and our two wetlands.
				output.accept(Pair.of(with(point, COOL, DRY), biome));
				output.accept(Pair.of(with(point, COOL, WET), CRANBERRY_BOG));
				output.accept(Pair.of(with(point, MILD, point.humidity()), WILLOWMERE));
			} else if (biome == Biomes.STONY_SHORE) {
				// One entry covers every temperature.
				output.accept(Pair.of(with(point, FROZEN, point.humidity()), biome));
				output.accept(Pair.of(with(point, COOL, point.humidity()), SEA_STACK_COAST));
				output.accept(Pair.of(with(point, MILD, point.humidity()), CHALK_HEADLAND));
				output.accept(Pair.of(with(point, WARM, point.humidity()), biome));
			} else if (point.temperature().equals(MILD) || point.temperature().equals(COOL)) {
				boolean mild = point.temperature().equals(MILD);
				Climate.ParameterPoint inland = point;
				if (point.continentalness().min() == SHORE.min() && point.erosion().max() <= CLIFFS) {
					// The high ground right behind the beach. What is left of the entry lies further inland.
					output.accept(Pair.of(between(point, SHORE), mild ? CHALK_HEADLAND : SEA_STACK_COAST));
					if (point.continentalness().max() <= SHORE.max()) {
						return;
					}
					inland = between(point, new Climate.Parameter(SHORE.max(), point.continentalness().max()));
				}
				output.accept(Pair.of(inland, mild ? mild(point, biome) : cool(point, biome)));
			} else if (point.temperature().equals(FROZEN)) {
				output.accept(Pair.of(point, frozen(point, biome)));
			} else {
				output.accept(entry);
			}
		};
	}

	private static ResourceKey<Biome> frozen(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = humidity(point);
		if (vanilla != Biomes.SNOWY_PLAINS && vanilla != Biomes.SNOWY_TAIGA && vanilla != Biomes.TAIGA) {
			return vanilla;
		} else if (flat && lowland(point) && humidity > Climate.quantizeCoord(0.1F)) {
			return FROSTFERN_GLADE;
		} else if (humidity < Climate.quantizeCoord(-0.35F)) {
			return vanilla;
		} else if (humidity < Climate.quantizeCoord(-0.1F)) {
			return flat ? STILLWATER_TARNS : vanilla;
		} else if (humidity < Climate.quantizeCoord(0.1F)) {
			return flat && nearSide(point) ? STILLWATER_TARNS : HOARFROST_WOOD;
		} else if (humidity < Climate.quantizeCoord(0.3F)) {
			return nearSide(point) ? HOARFROST_WOOD : SNOWBOUND_PINES;
		} else {
			return nearSide(point) ? SNOWBOUND_PINES : vanilla;
		}
	}

	private static ResourceKey<Biome> mild(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		if (vanilla == Biomes.BEACH) {
			return humidity(point) > Climate.quantizeCoord(-0.1F) ? TIDEPOOL_SHORE : vanilla;
		}
		if (REPLACED.contains(vanilla)) {
			return hearthland(point, vanilla);
		} else if (vanilla == Biomes.MEADOW) {
			return nearSide(point) && humidity(point) > Climate.quantizeCoord(0.1F) ? vanilla : CLOUDREST_MEADOWS;
		} else if (SLOPES.contains(vanilla)) {
			return TERRACE_FALLS;
		} else {
			return PEAKS.contains(vanilla) ? GREYWALL_PEAKS : vanilla;
		}
	}

	private static ResourceKey<Biome> cool(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		if (vanilla == Biomes.BEACH) {
			return PEBBLE_COVE;
		} else if (COOL_WOODS.contains(vanilla)) {
			return amberwood(point, vanilla);
		} else {
			return HIGH_MEADOWS.contains(vanilla) || WINDSWEPT.contains(vanilla) ? HEATHER_MOOR : vanilla;
		}
	}

	private static ResourceKey<Biome> amberwood(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = humidity(point);
		if (flat && lowland(point) && humidity > Climate.quantizeCoord(0.1F)) {
			return CRANBERRY_BOG;
		} else if (humidity < Climate.quantizeCoord(-0.35F)) {
			return flat ? vanilla : LARCH_SLOPES;
		} else if (humidity < Climate.quantizeCoord(0.1F)) {
			return flat || nearSide(point) ? COPPERLEAF_FOREST : LARCH_SLOPES;
		} else if (humidity < Climate.quantizeCoord(0.3F)) {
			return nearSide(point) ? SMOKY_HOLLOW : vanilla;
		} else {
			return nearSide(point) ? vanilla : SMOKY_HOLLOW;
		}
	}

	private static ResourceKey<Biome> hearthland(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean nearSide = nearSide(point);
		boolean midInland = point.continentalness().min() >= MID_INLAND;
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = humidity(point);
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

	/** Crossing a river or a ridge leads from the near side to the far side. */
	private static boolean nearSide(Climate.ParameterPoint point) {
		return point.weirdness().max() <= 0L;
	}

	private static long humidity(Climate.ParameterPoint point) {
		return (point.humidity().min() + point.humidity().max()) / 2L;
	}

	/** The low ground on both sides of a river. */
	private static boolean lowland(Climate.ParameterPoint point) {
		return Math.max(Math.abs(point.weirdness().min()), Math.abs(point.weirdness().max())) <= LOWLAND;
	}

	private static Climate.ParameterPoint between(Climate.ParameterPoint point, Climate.Parameter continentalness) {
		return new Climate.ParameterPoint(
			point.temperature(), point.humidity(), continentalness, point.erosion(), point.depth(), point.weirdness(), point.offset()
		);
	}

	private static Climate.ParameterPoint with(Climate.ParameterPoint point, Climate.Parameter temperature, Climate.Parameter humidity) {
		return new Climate.ParameterPoint(temperature, humidity, point.continentalness(), point.erosion(), point.depth(), point.weirdness(), point.offset());
	}

	private static ResourceKey<Biome> key(String name) {
		return ResourceKey.create(Registries.BIOME, BigFatWorld.id(name));
	}
}
