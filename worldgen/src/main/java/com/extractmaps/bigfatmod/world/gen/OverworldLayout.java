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
	public static final ResourceKey<Biome> STEAM_VENT_BASIN = key("steam_vent_basin");
	public static final ResourceKey<Biome> CINDER_RIDGE = key("cinder_ridge");
	public static final ResourceKey<Biome> OCHRE_STEPS = key("ochre_steps");
	public static final ResourceKey<Biome> JUNIPER_SCRUB = key("juniper_scrub");
	public static final List<ResourceKey<Biome>> EMBERLANDS = List.of(STEAM_VENT_BASIN, CINDER_RIDGE, OCHRE_STEPS, JUNIPER_SCRUB);
	public static final ResourceKey<Biome> DUNE_SEA = key("dune_sea");
	public static final ResourceKey<Biome> HIDDEN_SPRING = key("hidden_spring");
	public static final ResourceKey<Biome> SALTGLASS_FLATS = key("saltglass_flats");
	public static final ResourceKey<Biome> BOTTLETREE_SAVANNA = key("bottletree_savanna");
	public static final List<ResourceKey<Biome>> SUNSPAN = List.of(DUNE_SEA, HIDDEN_SPRING, SALTGLASS_FLATS, BOTTLETREE_SAVANNA);
	public static final ResourceKey<Biome> RUBBERWOOD_JUNGLE = key("rubberwood_jungle");
	public static final ResourceKey<Biome> FERN_GORGE = key("fern_gorge");
	public static final ResourceKey<Biome> MISTFALL_BASIN = key("mistfall_basin");
	public static final ResourceKey<Biome> LOTUS_DELTA = key("lotus_delta");
	public static final List<ResourceKey<Biome>> GREENDEEP = List.of(RUBBERWOOD_JUNGLE, FERN_GORGE, MISTFALL_BASIN, LOTUS_DELTA);
	public static final ResourceKey<Biome> GLOWCAP_HOLLOW = key("glowcap_hollow");
	public static final ResourceKey<Biome> WISTERIA_COURT = key("wisteria_court");
	public static final ResourceKey<Biome> DRIFTING_ISLES = key("drifting_isles");
	public static final ResourceKey<Biome> STARFALL_CRATER = key("starfall_crater");
	public static final List<ResourceKey<Biome>> RARE_FINDS = List.of(GLOWCAP_HOLLOW, WISTERIA_COURT, DRIFTING_ISLES, STARFALL_CRATER);
	public static final ResourceKey<Biome> METEOR_FIELDS = key("meteor_fields");
	public static final ResourceKey<Biome> WRECKFALL_BARRENS = key("wreckfall_barrens");
	public static final ResourceKey<Biome> LUMEN_THICKET = key("lumen_thicket");
	public static final ResourceKey<Biome> CRYSTAL_SHELF = key("crystal_shelf");
	public static final List<ResourceKey<Biome>> SKYFALL = List.of(METEOR_FIELDS, WRECKFALL_BARRENS, LUMEN_THICKET, CRYSTAL_SHELF);
	public static final ResourceKey<Biome> ROOT_CELLARS = key("root_cellars");
	public static final ResourceKey<Biome> GLIMMER_LAKES = key("glimmer_lakes");
	public static final ResourceKey<Biome> TINSTONE_GALLERIES = key("tinstone_galleries");
	public static final ResourceKey<Biome> BOILER_DEEPS = key("boiler_deeps");
	public static final ResourceKey<Biome> PALE_HOLLOWS = key("pale_hollows");
	public static final List<ResourceKey<Biome>> CAVES = List.of(ROOT_CELLARS, GLIMMER_LAKES, TINSTONE_GALLERIES, BOILER_DEEPS, PALE_HOLLOWS);
	/** Every biome on the surface. */
	public static final List<ResourceKey<Biome>> ALL = Stream.of(
		HEARTHLANDS, AMBERWOOD, HIGHCROWN, COASTS, NORTHREACH, EMBERLANDS, SUNSPAN, GREENDEEP, RARE_FINDS, SKYFALL
	).flatMap(List::stream).toList();

	private static final Climate.Parameter FROZEN = Climate.Parameter.span(-1.0F, -0.45F);
	private static final Climate.Parameter WARM = Climate.Parameter.span(0.2F, 1.0F);
	private static final Climate.Parameter COOL = Climate.Parameter.span(-0.45F, -0.15F);
	private static final Climate.Parameter MILD = Climate.Parameter.span(-0.15F, 0.2F);
	private static final Climate.Parameter BALMY = Climate.Parameter.span(0.2F, 0.55F);
	private static final Climate.Parameter HOT = Climate.Parameter.span(0.55F, 1.0F);
	private static final long MOUNTAINS = Climate.quantizeCoord(-0.37F);
	/** What the warm climate of the game has on dry land. Its rivers, beaches and broken hills stay. */
	private static final Set<ResourceKey<Biome>> WARM_LAND = Set.of(
		Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.STONY_PEAKS, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.FOREST, Biomes.PLAINS
	);
	private static final Climate.Parameter SHORE = Climate.Parameter.span(-0.19F, -0.11F);
	private static final long CLIFFS = Climate.quantizeCoord(-0.22F);
	private static final long MID_INLAND = Climate.quantizeCoord(0.03F);
	private static final long PARCHED = Climate.quantizeCoord(-0.5F);
	private static final long SOAKED = Climate.quantizeCoord(0.5F);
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
			if (biome == Biomes.DEEP_DARK) {
				// The game lists its caves here, each once.
				output.accept(entry);
				caves(output);
			} else if (biome == Biomes.DARK_FOREST && point.temperature().equals(MILD) && nearSide(point)) {
				// The wettest corner of the dark forest.
				output.accept(Pair.of(with(point, MILD, new Climate.Parameter(point.humidity().min(), SOAKED)), biome));
				output.accept(Pair.of(with(point, MILD, new Climate.Parameter(SOAKED, point.humidity().max())), GLOWCAP_HOLLOW));
			} else if (biome == Biomes.SWAMP) {
				// One entry covers cool and mild land, dry and wet, so it is split between the swamp and our two wetlands.
				output.accept(Pair.of(with(point, COOL, DRY), biome));
				output.accept(Pair.of(with(point, COOL, WET), CRANBERRY_BOG));
				output.accept(Pair.of(with(point, MILD, point.humidity()), WILLOWMERE));
			} else if (biome == Biomes.RIVER && point.continentalness().max() > SHORE.max() && point.erosion().max() > CLIFFS && point.humidity().min() < PARCHED) {
				// A river ends where it meets the rim of the crater.
				if (point.continentalness().min() < SHORE.max()) {
					output.accept(Pair.of(between(point, new Climate.Parameter(point.continentalness().min(), SHORE.max())), biome));
					point = between(point, new Climate.Parameter(SHORE.max(), point.continentalness().max()));
				}
				output.accept(Pair.of(with(point, new Climate.Parameter(point.temperature().min(), MILD.min()), point.humidity()), biome));
				output.accept(Pair.of(with(point, new Climate.Parameter(MILD.max(), point.temperature().max()), point.humidity()), biome));
				output.accept(Pair.of(with(point, MILD, new Climate.Parameter(PARCHED, point.humidity().max())), biome));
				output.accept(Pair.of(with(point, MILD, new Climate.Parameter(point.humidity().min(), PARCHED)), STARFALL_CRATER));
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
				ResourceKey<Biome> ours = mild ? mild(point, biome) : cool(point, biome);
				if (mild && REPLACED.contains(biome) && point.humidity().min() < PARCHED && point.erosion().min() >= CLIFFS) {
					// The driest spots are round, which suits a crater.
					output.accept(Pair.of(with(inland, MILD, new Climate.Parameter(point.humidity().min(), PARCHED)), STARFALL_CRATER));
					inland = with(inland, MILD, new Climate.Parameter(PARCHED, point.humidity().max()));
				}
				output.accept(Pair.of(inland, ours));
			} else if (biome == Biomes.MANGROVE_SWAMP) {
				output.accept(Pair.of(with(point, BALMY, point.humidity()), LOTUS_DELTA));
				output.accept(Pair.of(with(point, HOT, point.humidity()), biome));
			} else if (point.temperature().equals(BALMY) && WARM_LAND.contains(biome)) {
				output.accept(Pair.of(point, warm(point, biome)));
			} else if (point.temperature().equals(HOT) && biome == Biomes.DESERT && point.continentalness().max() > SHORE.max()) {
				output.accept(Pair.of(point, hot(point, biome)));
			} else if (point.temperature().equals(FROZEN)) {
				output.accept(Pair.of(point, frozen(point, biome)));
			} else {
				output.accept(entry);
			}
		};
	}

	private static void caves(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> output) {
		Climate.Parameter any = Climate.Parameter.span(-1.0F, 1.0F);
		Climate.Parameter notLush = Climate.Parameter.span(-1.0F, 0.7F);
		Climate.Parameter land = Climate.Parameter.span(-0.11F, 1.0F);
		Climate.Parameter gentle = new Climate.Parameter(COOL.min(), MILD.max());
		cave(output, ROOT_CELLARS, gentle, notLush, land, Climate.Parameter.span(-0.22F, 0.55F), Climate.Parameter.span(0.15F, 0.45F), Climate.Parameter.span(-1.0F, -0.2F));
		cave(output, TINSTONE_GALLERIES, gentle, notLush, Climate.Parameter.span(0.03F, 1.0F), Climate.Parameter.span(-1.0F, -0.45F), Climate.Parameter.span(0.35F, 1.0F), any);
		cave(output, BOILER_DEEPS, BALMY, DRY, land, any, Climate.Parameter.span(0.45F, 1.0F), any);
		cave(output, GLIMMER_LAKES, BALMY, Climate.Parameter.span(0.1F, 0.7F), land, any, Climate.Parameter.span(0.35F, 0.95F), any);
		cave(output, GLIMMER_LAKES, MILD, notLush, SHORE, any, Climate.Parameter.span(0.35F, 0.85F), Climate.Parameter.span(0.0F, 1.0F));
		cave(output, PALE_HOLLOWS, any, any, land, Climate.Parameter.span(0.05F, 1.0F), Climate.Parameter.span(0.98F, 1.5F), Climate.Parameter.span(0.1F, 1.0F));
	}

	/** The last number makes a cave lose against the land above and below it once its climate no longer fits, which keeps caves from spreading far. */
	private static void cave(
		Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> output, ResourceKey<Biome> biome, Climate.Parameter temperature, Climate.Parameter humidity,
		Climate.Parameter continentalness, Climate.Parameter erosion, Climate.Parameter depth, Climate.Parameter weirdness
	) {
		output.accept(Pair.of(Climate.parameters(temperature, humidity, continentalness, erosion, depth, weirdness, 0.22F), biome));
	}

	private static ResourceKey<Biome> warm(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = humidity(point);
		if (humidity < Climate.quantizeCoord(-0.1F)) {
			if (point.erosion().max() <= MOUNTAINS) {
				return CINDER_RIDGE;
			} else if (flat) {
				return nearSide(point) ? STEAM_VENT_BASIN : humidity < Climate.quantizeCoord(-0.35F) ? JUNIPER_SCRUB : vanilla;
			} else {
				return nearSide(point) || humidity < Climate.quantizeCoord(-0.35F) ? OCHRE_STEPS : JUNIPER_SCRUB;
			}
		} else if (humidity < Climate.quantizeCoord(0.1F)) {
			// Skyfall lies between the dry and the wet land.
			return flat ? nearSide(point) ? METEOR_FIELDS : WRECKFALL_BARRENS : nearSide(point) && point.erosion().max() > CLIFFS ? LUMEN_THICKET : CRYSTAL_SHELF;
		} else if (flat) {
			return lowland(point) ? LOTUS_DELTA : nearSide(point) ? RUBBERWOOD_JUNGLE : vanilla;
		} else if (humidity < Climate.quantizeCoord(0.3F)) {
			return FERN_GORGE;
		} else {
			return point.erosion().max() <= CLIFFS ? MISTFALL_BASIN : RUBBERWOOD_JUNGLE;
		}
	}

	private static ResourceKey<Biome> hot(Climate.ParameterPoint point, ResourceKey<Biome> vanilla) {
		boolean flat = point.erosion().min() >= FLAT;
		long humidity = humidity(point);
		if (humidity < Climate.quantizeCoord(-0.35F)) {
			return flat && nearSide(point) ? SALTGLASS_FLATS : DUNE_SEA;
		} else if (humidity < Climate.quantizeCoord(-0.1F)) {
			return DUNE_SEA;
		} else if (humidity < Climate.quantizeCoord(0.3F)) {
			return flat && lowland(point) ? HIDDEN_SPRING : humidity > Climate.quantizeCoord(0.1F) ? BOTTLETREE_SAVANNA : vanilla;
		} else {
			return BOTTLETREE_SAVANNA;
		}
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
			return nearSide(point) && humidity(point) > Climate.quantizeCoord(0.1F) ? DRIFTING_ISLES : CLOUDREST_MEADOWS;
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
			return nearSide ? BLUEBELL_WOOD : flat ? WISTERIA_COURT : Biomes.OLD_GROWTH_BIRCH_FOREST;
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
