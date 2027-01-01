"""The Exploration tab beside the other advancements. It works as the guide to the world: one line for each region, with a step for each biome."""

# region key, title, icon, what the region is, then a step for each of its biomes: biome, icon, what you see there
REGIONS = (
    ("hearthlands", "Hearthlands", "willow_sapling", "Mild, gentle land. The best place to build a first house.", (
        ("hedgerow_vale", "flowering_hedge", "Small meadows between hedges and mossy walls."),
        ("old_orchard", "pear", "Fruit trees gone wild. Pick the fruit and it grows back."),
        ("bluebell_wood", "bluebells", "Tall trees over a blue carpet of flowers."),
        ("willowmere", "willow_strands", "Slow streams and ponds under hanging willows."),
        ("thatch_downs", "thatch_grass", "Golden hills with wide views. Old windmills stand here."))),
    ("amberwood", "Amberwood", "red_maple_leaves", "Cool woods where it is always autumn.", (
        ("copperleaf_forest", "orange_maple_leaves", "Red and orange maples."),
        ("larch_slopes", "larch_leaves", "Golden larches on steep hillsides."),
        ("cranberry_bog", "cranberries", "Dark pools, old boardwalks and berries to plant."),
        ("smoky_hollow", "minecraft:brown_mushroom", "Misty dales full of mushrooms and ferns."))),
    ("highcrown", "Highcrown", "minecraft:stone", "The great mountains, high above the mild land.", (
        ("heather_moor", "heather", "Purple uplands with standing stones."),
        ("terrace_falls", "minecraft:water_bucket", "Water drops from ledge to ledge."),
        ("cloudrest_meadows", "minecraft:cornflower", "Flower fields above the valleys."),
        ("greywall_peaks", "minecraft:snow_block", "Sheer stone walls with snow on top."))),
    ("northreach", "Northreach", "hoarfrost_leaves", "Snow and quiet.", (
        ("hoarfrost_wood", "minecraft:snowball", "Every branch is white with frost."),
        ("snowbound_pines", "minecraft:spruce_sapling", "Giant pines with snow piled beneath."),
        ("stillwater_tarns", "minecraft:ice", "Dozens of small frozen lakes."),
        ("frostfern_glade", "frostfern", "A green clearing that never freezes."))),
    ("coasts", "Coasts", "chalk", "Where the land meets the sea. Look for lighthouses, they hold a sea map.", (
        ("pebble_cove", "driftwood", "Small bays with driftwood."),
        ("chalk_headland", "chalk_bricks", "White cliffs with grass on top."),
        ("tidepool_shore", "starfish", "Flat rock with pools and starfish."),
        ("sea_stack_coast", "minecraft:cobblestone", "Stone towers standing in the surf."))),
    ("emberlands", "Emberlands", "cinder_rock", "Warm, dry and volcanic.", (
        ("steam_vent_basin", "steam_vent", "Hissing vents and hot pools. Sit in a hot pool to heal."),
        ("cinder_ridge", "minecraft:magma_block", "A sleeping volcano with black slopes."),
        ("ochre_steps", "ochre_stone", "Banded yellow and rust-coloured terraces."),
        ("juniper_scrub", "juniper_leaves", "Twisted little trees on red soil."))),
    ("sunspan", "Sunspan", "palm_sapling", "Hot and open.", (
        ("dune_sea", "minecraft:sand", "Dunes tall enough to climb."),
        ("hidden_spring", "palm_log", "Palms around clear water."),
        ("saltglass_flats", "salt_crust", "Dead-flat white ground with mirror pools."),
        ("bottletree_savanna", "minecraft:acacia_sapling", "Fat-trunked trees in gold grass."))),
    ("greendeep", "Greendeep", "rubberwood_leaves", "Hot and wet.", (
        ("rubberwood_jungle", "rubberwood_log", "Tall trunks with big roots, and little light."),
        ("fern_gorge", "giant_fern", "A deep gorge with giant ferns."),
        ("mistfall_basin", "minecraft:moss_block", "Waterfalls all around a green bowl."),
        ("lotus_delta", "lotus", "River channels, reed islands and floating flowers."))),
    ("rare_finds", "Rare Finds", "wisteria_strands", "Small places that are worth a story.", (
        ("glowcap_hollow", "glowcap", "Giant glowing mushrooms in a dark dell."),
        ("wisteria_court", "wisteria_sapling", "Purple blossom around still water."),
        ("drifting_isles", "minecraft:vine", "Islands that float in the sky."),
        ("starfall_crater", "meteor_rock", "One big meteorite made this crater."))),
    ("skyfall", "Skyfall", "sky_shards", "Things came down here, and the land changed.", (
        ("meteor_fields", "novium_ore", "Cooling craters. Dig in the middle for novium."),
        ("wreckfall_barrens", "scorched_hull", "Torn hull plates and engines in the ash."),
        ("lumen_thicket", "lumen_strands", "Alien plants that glow in the dark."),
        ("crystal_shelf", "sky_crystal", "Huge crystals on dark ground."))),
    ("underground", "Below the Regions", "hollow_stone", "What is above hints at what is below.", (
        ("root_cellars", "minecraft:hanging_roots", "Warm caves held up by roots, under the mild land."),
        ("glimmer_lakes", "glimmer_lily", "Still lakes lit by plants, under jungle and coast."),
        ("tinstone_galleries", "rich_tin_ore", "Pillared halls with rich tin, under the mountains."),
        ("boiler_deeps", "minecraft:lava_bucket", "Hot rock, vents and lava, under the Emberlands."),
        ("pale_hollows", "pale_sprout", "A faint green glow, very deep, under any land."))),
)
# structures, title, icon, text
PLACES = (
    ("cottage", ("cottage",), "Nobody Home", "willow_door", "Find an empty cottage. It is yours if you want it."),
    ("windmill", ("windmill",), "Still Turning?", "minecraft:white_wool", "Find an old windmill on the downs or the moor."),
    ("workshop", ("workshop",), "Someone Was Building", "minecraft:blast_furnace", "Find a ruined workshop in the Emberlands or the mountains."),
    ("lighthouse", ("lighthouse",), "A Light on the Shore", "minecraft:sea_lantern", "Find a lighthouse on the coast."),
    ("standing_stones", ("standing_stones",), "Older Than the Moor", "minecraft:chiseled_stone_bricks", "Find the standing stones."),
    ("wreck", ("wreck", "lone_wreck"), "Not From Here", "hull_plating", "Find a crashed spacecraft."),
)
ITEMS = (
    ("raw_novium", "wreck", "Fallen Metal", "raw_novium", "Mine novium from a meteorite. They come down in any region."),
    ("strange_circuit", "raw_novium", "Somebody's Spare Part", "strange_circuit", "Take a strange circuit from a crashed spacecraft."),
)


def advancements(mod, land):
    """Returns the steps by file name, and their texts."""
    steps, texts = {}, {}
    full = lambda name: name if ":" in name else mod(name)

    def at(**where):
        return {"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:location": where}}}}

    def step(name, parent, icon, title, text, criteria, any_of=True, **display):
        key = f"advancements.bigfatmod.exploration.{name}"
        texts[f"{key}.title"], texts[f"{key}.description"] = title, text
        steps[name] = {
            **({"parent": mod(f"exploration/{parent}")} if parent else {}),
            "criteria": criteria,
            "requirements": [list(criteria)] if any_of else [[c] for c in criteria],
            "display": {"icon": {"id": full(icon)}, "title": {"translate": f"{key}.title"}, "description": {"translate": f"{key}.description"}, **display},
        }

    step("root", None, "bluebells", "Exploration", "The regions of this world, and what to look for in each.", {"joined": {"trigger": "minecraft:tick"}},
         background=mod("gui/advancements/backgrounds/exploration"), show_toast=False, announce_to_chat=False)
    everything = {}
    for key, title, icon, text, biomes in REGIONS:
        step(key, "root", icon, title, text, {"here": at(biomes=[mod(b[0]) for b in biomes])}, announce_to_chat=False)
        parent = key
        for name, biome_icon, seen in biomes:
            step(name, parent, biome_icon, name.replace("_", " ").title(), seen, {"here": at(biomes=mod(name))}, show_toast=False, announce_to_chat=False)
            parent = name
            everything[name] = at(biomes=mod(name))
    parent = "root"
    for key, structures, title, icon, text in PLACES:
        step(key, parent, icon, title, text, {"here": at(structures=[mod(s) for s in structures])})
        parent = key
    for name, parent, title, icon, text in ITEMS:
        step(f"get_{name}", f"get_{parent}" if parent == "raw_novium" else parent, icon, title, text, {"got": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": mod(name)}]}}})
    assert set(everything) == set(land), set(everything) ^ set(land)
    step("everywhere", "root", "minecraft:filled_map", "Every Corner of the Map", "Visit every new biome, above and below the ground.", everything, any_of=False, frame="challenge")
    steps["everywhere"]["rewards"] = {"experience": 1000}
    return steps, texts
