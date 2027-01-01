"""Writes every model, recipe, drop and world generation file of the world part.

Run from the worldgen folder: python3 tools/data.py <vanilla data folder> <vanilla assets folder>
Both are the "minecraft" folders from inside the game's own jar. The sets of wood follow the game's poplar set file by file.
"""
import json
import re
import shutil
import sys
from pathlib import Path

import guide
from cottage import write_cottage, write_structure
from places import hot_spring_bath, lighthouse, standing_stones, engine, windmill, workshop, wreck

VANILLA_DATA, VANILLA_ASSETS = Path(sys.argv[1]), Path(sys.argv[2])
ROOT = Path("src/main/resources")
ASSETS, DATA = ROOT / "assets/bigfatmod", ROOT / "data/bigfatmod"
WOODS = ("willow", "maple", "larch", "palm", "rubberwood", "wisteria", "lumen")
LEAVES = {"willow_leaves": 0x9DB858, "red_maple_leaves": 0xD0432B, "orange_maple_leaves": 0xEE8A2C, "larch_leaves": 0xE3B23A, "hoarfrost_leaves": 0xE4F1F7,
          "palm_leaves": 0x9BBF4A, "rubberwood_leaves": 0x3F8038, "juniper_leaves": 0x8AA878, "wisteria_leaves": 0xB48CE0, "lumen_leaves": 0x5A78F0}
# Full cubes with the same picture on every side, and trees that grow from our sapling but use wood of the game.
CUBES = ("salt_crust", "hot_spring_stone", "glowcap_block", "glowcap_stem", "hollow_stone", "rich_tin_ore", "novium_ore", "novium_block", "hull_plating", "scorched_hull", "hull_light", "ash", "sky_crystal", "lumen_moss")
TOUGH = ("novium_ore", "novium_block", "hull_plating", "scorched_hull", "hull_light", "sky_crystal")
STRANDS = ("wisteria_strands", "lumen_strands")
SPROUTS = ("glowcap", "pale_sprout", "lumen_bulb", "lumen_grass", "sky_shards")
WATER_FLOWERS = ("lotus", "glimmer_lily")
SMALL_TREES = ("juniper",)
STONES = ("chalk", "ochre_stone", "cinder_rock", "meteor_rock")
# Small things that lie on the ground in any direction.
DETAILS = ("pebbles", "starfish")
FOLIAGE = 0x48B518 - 0x1000000
FRUITS = ("apple", "pear", "plum")
HEARTHLANDS = ("hedgerow_vale", "old_orchard", "bluebell_wood", "willowmere", "thatch_downs")
AMBERWOOD = ("copperleaf_forest", "larch_slopes", "cranberry_bog", "smoky_hollow")
HIGHCROWN = ("heather_moor", "terrace_falls", "cloudrest_meadows", "greywall_peaks")
COASTS = ("pebble_cove", "chalk_headland", "tidepool_shore", "sea_stack_coast")
NORTHREACH = ("hoarfrost_wood", "snowbound_pines", "stillwater_tarns", "frostfern_glade")
EMBERLANDS = ("steam_vent_basin", "cinder_ridge", "ochre_steps", "juniper_scrub")
SUNSPAN = ("dune_sea", "hidden_spring", "saltglass_flats", "bottletree_savanna")
GREENDEEP = ("rubberwood_jungle", "fern_gorge", "mistfall_basin", "lotus_delta")
RARE_FINDS = ("glowcap_hollow", "wisteria_court", "drifting_isles", "starfall_crater")
SKYFALL = ("meteor_fields", "wreckfall_barrens", "lumen_thicket", "crystal_shelf")
CAVES = ("root_cellars", "glimmer_lakes", "tinstone_galleries", "boiler_deeps", "pale_hollows")
BIOMES = (*HEARTHLANDS, *AMBERWOOD, *HIGHCROWN, *COASTS, *NORTHREACH, *EMBERLANDS, *SUNSPAN, *GREENDEEP, *RARE_FINDS, *SKYFALL)
# The lowest block of every terrace on the mild mountains, and how far it is to the next one.
TERRACES, TERRACE = range(88, 270, 13), 13


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def vanilla(path):
    return json.loads((VANILLA_DATA / f"{path}.json").read_text())


def mod(name):
    return f"bigfatmod:{name}"


def mc(name):
    return f"minecraft:{name}"


# ---------------------------------------------------------------- the sets of wood

def to_wood(text, wood):
    return re.sub(r"minecraft:([a-z_/]*poplar[a-z_]*)", lambda m: "bigfatmod:" + m[1].replace("poplar", wood), text).replace("has_stripped_poplar", f"has_stripped_{wood}")


def copy_wood():
    sources = [(VANILLA_ASSETS, ASSETS, ("blockstates", "items", "models")), (VANILLA_DATA, DATA, ("advancement", "loot_table", "recipe", "tags"))]
    for source, target, folders in sources:
        for folder in folders:
            for file in (source / folder).rglob("*poplar*.json"):
                if re.search(r"boat|red_|yellow|orange|ambience|attached_rot$", file.name):
                    continue
                for wood in WOODS:
                    path = target / str(file.relative_to(source)).replace("poplar", wood)
                    path.parent.mkdir(parents=True, exist_ok=True)
                    path.write_text(to_wood(file.read_text(), wood))


def to_stone(text, full, single):
    """The game's mud bricks have every shape we want, so each stone follows their files."""
    swap = lambda name: name.replace("mud_bricks", full).replace("mud_brick", single)
    return swap(re.sub(r"minecraft:([a-z_/]*mud_brick[a-z_]*)", lambda m: "bigfatmod:" + m[1], text))


def stone_shapes():
    return [pair for stone in STONES for pair in ((stone, stone), (f"{stone}_bricks", f"{stone}_brick"))]


def copy_stone():
    for source, target, folders in ((VANILLA_ASSETS, ASSETS, ("blockstates", "items", "models")), (VANILLA_DATA, DATA, ("advancement", "loot_table", "recipe"))):
        for folder in folders:
            for file in (source / folder).rglob("*mud_brick*.json"):
                if folder in ("recipe", "advancement") and file.stem == "mud_bricks":
                    continue
                for full, single in stone_shapes():
                    path = target / to_stone(str(file.relative_to(source)), full, single)
                    path.parent.mkdir(parents=True, exist_ok=True)
                    path.write_text(to_stone(file.read_text(), full, single))
    for stone in STONES:
        bricks = mod(f"{stone}_bricks")
        recipe(f"{stone}_bricks", shaped(["##", "##"], mod(stone), bricks, 4), mod(stone), "building_blocks")
        recipe(f"{stone}_bricks_from_stonecutting", {"type": "minecraft:stonecutting", "ingredient": mod(stone), "result": {"count": 1, "id": bricks}}, mod(stone), "building_blocks")


# ---------------------------------------------------------------- models

def blockstate(name, variants):
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})


def model(name, parent, **textures):
    write(ASSETS / f"models/{name}.json", {"parent": mc(parent), "textures": {k: mod(f"block/{v}") for k, v in textures.items()}})


def item(name, target, tint=None):
    value = {"type": "minecraft:model", "model": mod(target)}
    if tint is not None:
        value["tints"] = [{"type": "minecraft:constant", "value": tint}]
    write(ASSETS / f"items/{name}.json", {"model": value})


def flat_item(name, texture, tint=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": mod(texture)}})
    item(name, f"item/{name}", tint)


def box(start, end, texture="#all", tint=None, cull=True, sides=("down", "up", "north", "south", "west", "east")):
    faces = {}
    for side in sides:
        x0, y0, z0, x1, y1, z1 = *start, *end
        uv = {"down": [x0, z0, x1, z1], "up": [x0, z0, x1, z1], "west": [z0, 16 - y1, z1, 16 - y0], "east": [z0, 16 - y1, z1, 16 - y0]}
        face = {"uv": uv.get(side, [x0, 16 - y1, x1, 16 - y0]), "texture": texture}
        edge = {"down": y0 == 0, "up": y1 == 16, "north": z0 == 0, "south": z1 == 16, "west": x0 == 0, "east": x1 == 16}
        if cull and edge[side]:
            face["cullface"] = side
        if tint is not None:
            face["tintindex"] = tint
        faces[side] = face
    return {"from": start, "to": end, "faces": faces}


def overlaid(name, base, overlay):
    """A coloured cube with an uncoloured picture on top of it."""
    write(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "#all", "all": mod(f"block/{base}"), "overlay": mod(f"block/{overlay}")},
        "elements": [box([0, 0, 0], [16, 16, 16], tint=0), box([0, 0, 0], [16, 16, 16], "#overlay")],
    })


def models():
    for leaves, color in LEAVES.items():
        blockstate(leaves, {"": {"model": mod(f"block/{leaves}")}})
        model(f"block/{leaves}", "block/leaves", all=leaves)
        item(leaves, f"block/{leaves}", color - 0x1000000)
    blockstate("willow_strands", {"tip=false": {"model": mod("block/willow_strands")}, "tip=true": {"model": mod("block/willow_strands_tip")}})
    for name in ("willow_strands", "willow_strands_tip"):
        model(f"block/{name}", "block/tinted_cross", cross=name)
    for strands in STRANDS:
        blockstate(strands, {"tip=false": {"model": mod(f"block/{strands}")}, "tip=true": {"model": mod(f"block/{strands}_tip")}})
        for name in (strands, f"{strands}_tip"):
            model(f"block/{name}", "block/cross", cross=name)
        flat_item(strands, f"block/{strands}_tip")
    for name in ("raw_novium", "novium_ingot", "strange_circuit"):
        flat_item(name, f"item/{name}")
    for name in SPROUTS:
        blockstate(name, {"": {"model": mod(f"block/{name}")}})
        model(f"block/{name}", "block/cross", cross=name)
        flat_item(name, f"block/{name}")
    flat_item("willow_strands", "block/willow_strands_tip", LEAVES["willow_leaves"] - 0x1000000)

    for fruit in FRUITS:
        leaves = f"{fruit}_leaves"
        blockstate(leaves, {f"age={age}": {"model": mod(f"block/{leaves}{end}")} for age, end in enumerate(("", "_blossom", "_ripe"))})
        model(f"block/{leaves}", "block/leaves", all=leaves)
        for stage in ("blossom", "ripe"):
            overlaid(f"{leaves}_{stage}", leaves, f"{leaves}_{stage}")
        item(leaves, f"block/{leaves}_ripe", FOLIAGE)
        cross_plant(f"{fruit}_sapling")
    cross_plant("bluebells"), cross_plant("heather"), cross_plant("frostfern")
    for tree in SMALL_TREES:
        cross_plant(f"{tree}_sapling")
    for name in CUBES:
        blockstate(name, {"": {"model": mod(f"block/{name}")}})
        model(f"block/{name}", "block/cube_all", all=name)
        item(name, f"block/{name}")
    blockstate("steam_vent", {"": {"model": mod("block/steam_vent")}})
    model("block/steam_vent", "block/cube_bottom_top", top="steam_vent_top", side="cinder_rock", bottom="cinder_rock")
    item("steam_vent", "block/steam_vent")
    # Twice as big as a block, so a few of them fill a gorge.
    blade = lambda start, end: {"from": start, "to": end, "shade": False, "rotation": {"origin": [8, 0, 8], "axis": "y", "angle": 45, "rescale": True}, "faces": {s: {"uv": [0, 0, 16, 16], "texture": "#all"} for s in (("north", "south") if start[2] == end[2] else ("west", "east"))}}
    write(ASSETS / "models/block/giant_fern.json", {"ambientocclusion": False, "textures": {"particle": "#all", "all": mod("block/giant_fern")}, "elements": [blade([-8, 0, 8], [24, 30, 8]), blade([8, 0, -8], [8, 30, 24])]})
    blockstate("giant_fern", {"": {"model": mod("block/giant_fern")}})
    flat_item("giant_fern", "block/giant_fern")
    layer = lambda y, a, b, texture: {"from": [a, y, a], "to": [b, y, b], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": texture}, "down": {"uv": [0, 16, 16, 0], "texture": texture}}}
    petals = [{"from": [3, 0.5, 8], "to": [13, 8.5, 8], "rotation": {"origin": [8, 0, 8], "axis": "y", "angle": a, "rescale": False}, "shade": False, "faces": {s: {"uv": [0, 0, 16, 16], "texture": "#flower"} for s in ("north", "south")}} for a in (45, -45)]
    for name in WATER_FLOWERS:
        write(ASSETS / f"models/block/{name}.json", {"ambientocclusion": False, "textures": {"particle": "#pad", "pad": mod(f"block/{name}_pad"), "flower": mod(f"block/{name}_flower")}, "elements": [layer(0.25, 0, 16, "#pad"), *petals]})
        blockstate(name, {"": [{"model": mod(f"block/{name}"), **({"y": turn} if turn else {})} for turn in (0, 90, 180, 270)]})
        flat_item(name, f"block/{name}_flower")
    for name in DETAILS:
        blockstate(name, {"": [{"model": mod(f"block/{name}"), **({"y": turn} if turn else {})} for turn in (0, 90, 180, 270)]})
    flat = {"from": [0, 0.3, 0], "to": [16, 0.3, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#all"}, "down": {"uv": [0, 16, 16, 0], "texture": "#all"}}}
    write(ASSETS / "models/block/starfish.json", {"ambientocclusion": False, "textures": {"particle": "#all", "all": mod("block/starfish")}, "elements": [flat]})
    flat_item("starfish", "block/starfish")
    write(ASSETS / "models/block/pebbles.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#all", "all": mod("block/pebbles")},
        "elements": [box(a, b) for a, b in (([2, 0, 3], [6, 2, 7]), ([9, 0, 2], [12, 1, 5]), ([8, 0, 9], [13, 3, 13]), ([3, 0, 11], [5, 1, 13]), ([13, 0, 6], [15, 1, 8]))],
    })
    flat_item("pebbles", "item/pebbles")
    blockstate("driftwood", {"axis=y": {"model": mod("block/driftwood")}, "axis=x": {"model": mod("block/driftwood"), "x": 90, "y": 90}, "axis=z": {"model": mod("block/driftwood"), "x": 90}})
    # Thinner than a full block, because the sea has worn it down.
    write(ASSETS / "models/block/driftwood.json", {
        "parent": "minecraft:block/block", "textures": {"particle": "#side", "side": mod("block/driftwood"), "end": mod("block/driftwood_top")},
        "elements": [{**box([0, 0, 0], [16, 16, 16], "#side"), "faces": {k: {**v, "texture": "#end" if k in ("up", "down") else "#side"} for k, v in box([0, 0, 0], [16, 16, 16])["faces"].items()}}],
    })
    item("driftwood", "block/driftwood")
    blockstate("cranberry_mat", {f"age={age}": [{"model": mod(f"block/cranberry_mat_{age}"), "y": turn} if turn else {"model": mod(f"block/cranberry_mat_{age}")} for turn in (0, 90, 180, 270)] for age in range(3)})
    for age in range(3):
        write(ASSETS / f"models/block/cranberry_mat_{age}.json", {
            "ambientocclusion": False, "textures": {"particle": "#mat", "mat": mod(f"block/cranberry_mat_{age}")},
            # Two layers, so the mat looks thick from the side.
            "elements": [{"from": [0, y, 0], "to": [16, y, 16], "faces": {s: {"uv": uv, "texture": "#mat"} for s in ("up", "down")}} for y, uv in ((1, [16, 16, 0, 0]), (3, [0, 0, 16, 16]))],
        })
    flat_item("cranberries", "item/cranberries")
    for fruit in ("pear", "plum"):
        flat_item(fruit, f"item/{fruit}")

    blockstate("hedge", {"": {"model": mod("block/hedge")}})
    model("block/hedge", "block/leaves", all="hedge")
    item("hedge", "block/hedge", FOLIAGE)
    blockstate("flowering_hedge", {"": {"model": mod("block/flowering_hedge")}})
    overlaid("flowering_hedge", "hedge", "hedge_flowers")
    item("flowering_hedge", "block/flowering_hedge", FOLIAGE)

    blockstate("thatch_grass", {"": {"model": mod("block/thatch_grass")}})
    model("block/thatch_grass", "block/cross", cross="thatch_grass")
    flat_item("thatch_grass", "block/thatch_grass")
    blockstate("reeds", {"half=lower": {"model": mod("block/reeds_bottom")}, "half=upper": {"model": mod("block/reeds_top")}})
    for half in ("reeds_bottom", "reeds_top"):
        model(f"block/{half}", "block/cross", cross=half)
    flat_item("reeds", "item/reeds")

    clover = (VANILLA_ASSETS / "blockstates/pink_petals.json").read_text().replace("minecraft:block/pink_petals", "bigfatmod:block/clover")
    write(ASSETS / "blockstates/clover.json", json.loads(clover))
    for count in range(1, 5):
        write(ASSETS / f"models/block/clover_{count}.json", {
            "parent": f"minecraft:block/flowerbed_{count}",
            "textures": {"flowerbed": "bigfatmod:block/clover", "stem": "minecraft:block/pink_petals_stem"},
        })
    flat_item("clover", "item/clover")

    def wall(name, *boxes):
        write(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block", "textures": {"particle": "#all", "all": "bigfatmod:block/low_stone_wall"}, "elements": list(boxes),
        })

    wall("low_stone_wall_post", box([4, 0, 4], [12, 11, 12]))
    wall("low_stone_wall_side", box([4.5, 0, 0], [11.5, 10, 4], sides=("down", "up", "north", "west", "east")))
    wall("low_stone_wall_inventory", box([4, 0, 4], [12, 11, 12]), box([4.5, 0, 0], [11.5, 10, 4]), box([4.5, 0, 12], [11.5, 10, 16]))
    parts = [{"apply": {"model": mod("block/low_stone_wall_post")}}]
    for side, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        apply = {"model": mod("block/low_stone_wall_side"), "uvlock": True}
        parts.append({"apply": {**apply, "y": turn} if turn else apply, "when": {side: "true"}})
    write(ASSETS / "blockstates/low_stone_wall.json", {"multipart": parts})
    item("low_stone_wall", "block/low_stone_wall_inventory")

    blockstate("thatch", {"": {"model": mod("block/thatch")}})
    model("block/thatch", "block/cube_all", all="thatch")
    item("thatch", "block/thatch")
    for shape in ("stairs", "slab"):
        for folder, file in (("blockstates", shape), ("items", shape), *(("models/block", s) for s in {"stairs": ("stairs", "stairs_inner", "stairs_outer"), "slab": ("slab", "slab_top")}[shape])):
            text = to_wood((VANILLA_ASSETS / f"{folder}/poplar_{file}.json").read_text(), "willow")
            write(ASSETS / f"{folder}/thatch_{file}.json", json.loads(text.replace("willow_planks", "thatch").replace("willow_", "thatch_")))


def cross_plant(name):
    blockstate(name, {"": {"model": mod(f"block/{name}")}})
    model(f"block/{name}", "block/cross", cross=name)
    flat_item(name, f"block/{name}")
    blockstate(f"potted_{name}", {"": {"model": mod(f"block/potted_{name}")}})
    model(f"block/potted_{name}", "block/flower_pot_cross", plant=name)


def language():
    names = {
        "itemGroup.bigfatmod.world": "The Big Fat Mod: World",
        "item.bigfatmod.pear": "Pear", "item.bigfatmod.plum": "Plum",
        "item.bigfatmod.raw_novium": "Raw Novium", "item.bigfatmod.novium_ingot": "Novium Ingot", "item.bigfatmod.strange_circuit": "Strange Circuit",
        "block.bigfatmod.cranberries": "Cranberries",
    }
    blocks = [f"{w}_{p}" for w in WOODS for p in (
        "planks log wood sapling stairs slab fence fence_gate door trapdoor pressure_plate button sign hanging_sign shelf"
    ).split()]
    blocks += [f"stripped_{w}_{p}" for w in WOODS for p in ("log", "wood")]
    blocks += [*LEAVES, "willow_strands", "heather", "cranberry_mat", "frostfern", "driftwood", *DETAILS, *CUBES, "steam_vent", "giant_fern", *WATER_FLOWERS, *SPROUTS, *STRANDS, *(f"{t}_sapling" for t in SMALL_TREES)]
    blocks += [n for full, single in stone_shapes() for n in (full, *(f"{single}_{shape}" for shape in ("stairs", "slab", "wall")))]
    blocks += [f"{f}_{p}" for f in FRUITS for p in ("leaves", "sapling")]
    blocks += ["hedge", "flowering_hedge", "low_stone_wall", "bluebells", "clover", "reeds", "thatch_grass", "thatch", "thatch_stairs", "thatch_slab"]
    blocks += [f"potted_{p}" for p in (*(f"{t}_sapling" for t in (*WOODS, *FRUITS, *SMALL_TREES)), "bluebells", "heather", "frostfern")]
    for name in blocks:
        names[f"block.bigfatmod.{name}"] = name.replace("_", " ").title()
    for name in (*BIOMES, *CAVES):
        names[f"biome.bigfatmod.{name}"] = name.replace("_", " ").title()
    steps, texts = guide.advancements(mod, (*BIOMES, *CAVES))
    names |= texts
    for name, step in steps.items():
        write(DATA / f"advancement/exploration/{name}.json", step)
    write(ASSETS / "lang/en_us.json", dict(sorted(names.items())))


# ---------------------------------------------------------------- drops, recipes and tags

SURVIVES = {"type": "minecraft:survives_explosion"}
SHEARS = {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}


def loot(name, *pools):
    write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": list(pools), "random_sequence": mod(f"blocks/{name}")})


def drops(name, condition=SURVIVES):
    return {"condition": condition, "entries": [{"type": "minecraft:item", "name": name}], "rolls": 1}


def when_block(name, **state):
    return {"type": "minecraft:match_block", "blocks": mod(name), "state": state}


def drop_tables():
    for name in ("low_stone_wall", "bluebells", "heather", "frostfern", "driftwood", *DETAILS, *(c for c in CUBES if c not in ("glowcap_block", "rich_tin_ore", "novium_ore")), "steam_vent", "giant_fern", *WATER_FLOWERS, *SPROUTS, *(f"{t}_sapling" for t in SMALL_TREES), "thatch", "thatch_stairs", "hedge", "flowering_hedge", "apple_sapling", "pear_sapling", "plum_sapling"):
        loot(name, drops(mod(name)))
    for name in ("willow_strands", *STRANDS, "thatch_grass"):
        loot(name, drops(mod(name), SHEARS if name.endswith("strands") else SURVIVES))
    either = lambda whole, part: {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [{"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": mod(whole)}, part]}]}
    amount = lambda low, high: {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}
    loot("glowcap_block", either("glowcap_block", {"type": "minecraft:item", "name": mod("glowcap"), "modifier": amount(0, 2)}))
    metal = {"type": "minecraft:item", "name": mod("raw_novium"), "modifier": [{"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"type": "minecraft:explosion_decay"}]}
    loot("novium_ore", either("novium_ore", metal))
    # Raw tin belongs to the technology part. Without it the game leaves this table out.
    ore = {"type": "minecraft:item", "name": mod("raw_tin"), "modifier": [amount(2, 4), {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"type": "minecraft:explosion_decay"}]}
    loot("rich_tin_ore", either("rich_tin_ore", ore))
    table = DATA / "loot_table/blocks/rich_tin_ore.json"
    write(table, {"fabric:load_conditions": [{"condition": "fabric:all_mods_loaded", "values": ["bigfatmod"]}], **json.loads(table.read_text())})
    loot("reeds", drops(mod("reeds"), {"type": "minecraft:all_of", "terms": [SURVIVES, when_block("reeds", half="lower")]}))
    for plant in ("apple_sapling", "pear_sapling", "plum_sapling", *(f"{t}_sapling" for t in SMALL_TREES), "bluebells", "heather", "frostfern"):
        loot(f"potted_{plant}", drops("minecraft:flower_pot"), drops(mod(plant)))
    berries = {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}
    loot("cranberry_mat", drops(mod("cranberries")), {
        "condition": when_block("cranberry_mat", age="2"), "rolls": 1, "entries": [{"type": "minecraft:item", "name": mod("cranberries"), "modifier": berries}],
    })
    for source, name in (("pink_petals", "clover"),):
        write(DATA / f"loot_table/blocks/{name}.json", json.loads((VANILLA_DATA / f"loot_table/blocks/{source}.json").read_text().replace(f"minecraft:blocks/{source}", mod(f"blocks/{name}")).replace(f"minecraft:{source}", mod(name))))
    slab = (DATA / "loot_table/blocks/willow_slab.json").read_text()
    write(DATA / "loot_table/blocks/thatch_slab.json", json.loads(slab.replace("willow_slab", "thatch_slab")))

    leaves = (VANILLA_DATA / "loot_table/blocks/yellow_poplar_leaves.json").read_text()
    for block, tree in {"willow_leaves": "willow", "red_maple_leaves": "maple", "orange_maple_leaves": "maple", "larch_leaves": "larch", "hoarfrost_leaves": "spruce", "palm_leaves": "palm", "rubberwood_leaves": "rubberwood", "juniper_leaves": "juniper", "wisteria_leaves": "wisteria", "lumen_leaves": "lumen", **{f"{f}_leaves": f for f in FRUITS}}.items():
        table = json.loads(leaves.replace("minecraft:blocks/yellow_poplar_leaves", mod(f"blocks/{block}")).replace("minecraft:yellow_poplar_leaves", mod(block)).replace("minecraft:poplar_sapling", "minecraft:spruce_sapling" if tree == "spruce" else mod(f"{tree}_sapling")))
        if tree in FRUITS:
            fruit = "minecraft:apple" if tree == "apple" else mod(tree)
            table["pools"].append(drops(fruit, {"type": "minecraft:all_of", "terms": [when_block(block, age="2"), {"type": "minecraft:inverted", "term": SHEARS}]}))
        write(DATA / f"loot_table/blocks/{block}.json", table)


def recipe(name, value, needs, category="decorations"):
    write(DATA / f"recipe/{name}.json", value)
    write(DATA / f"advancement/recipes/{category}/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_item": {"conditions": {"items": [{"items": needs}]}, "trigger": "minecraft:inventory_changed"},
            "has_the_recipe": {"conditions": {"recipes": mod(name)}, "trigger": "minecraft:recipe_unlocked"},
        },
        "requirements": [["has_the_recipe", "has_item"]],
        "rewards": {"recipes": [mod(name)]},
    })


def shaped(pattern, key, result, count=1, **extra):
    return {"type": "minecraft:crafting_shaped", **extra, "key": {"#": key}, "pattern": pattern, "result": {"count": count, "id": result}}


def shapeless(ingredients, result, count=1):
    return {"type": "minecraft:crafting_shapeless", "ingredients": ingredients, "result": {"count": count, "id": result}}


def recipes():
    ingot, block = mod("novium_ingot"), mod("novium_block")
    recipe("novium_block", shaped(["###"] * 3, ingot, block), ingot, "building_blocks")
    recipe("novium_ingot_from_novium_block", shapeless([block], ingot, 9), block, "misc")
    for source in ("raw_novium", "novium_ore"):
        for kind, ticks in (("smelting", 200), ("blasting", 100)):
            recipe(f"novium_ingot_from_{kind}_{source}", {"type": f"minecraft:{kind}", "category": "misc", "ingredient": mod(source), "result": {"id": ingot}, "experience": 1.5, "cookingtime": ticks}, mod(source), "misc")
    recipe("hull_light", shapeless([mod("hull_plating"), "minecraft:glowstone_dust"], mod("hull_light")), mod("hull_plating"), "building_blocks")
    recipe("cyan_dye_from_sky_shards", shapeless([mod("sky_shards")], "minecraft:cyan_dye"), mod("sky_shards"))
    recipe("magenta_dye_from_lumen_bulb", shapeless([mod("lumen_bulb")], "minecraft:magenta_dye"), mod("lumen_bulb"))
    thatch = mod("thatch")
    for plant in ("thatch_grass", "reeds"):
        recipe(f"thatch_from_{plant}", shaped(["##", "##"], mod(plant), thatch), mod(plant), "building_blocks")
    recipe("thatch_stairs", shaped(["#  ", "## ", "###"], thatch, mod("thatch_stairs"), 4), thatch, "building_blocks")
    recipe("thatch_slab", shaped(["###"], thatch, mod("thatch_slab"), 6), thatch, "building_blocks")
    recipe("low_stone_wall", shaped(["# #", "###"], "minecraft:cobblestone", mod("low_stone_wall"), 8), "minecraft:cobblestone")
    recipe("low_stone_wall_from_stonecutting", {
        "type": "minecraft:stonecutting", "ingredient": "minecraft:cobblestone", "result": {"count": 2, "id": mod("low_stone_wall")},
    }, "minecraft:cobblestone")
    recipe("hedge", shaped(["##", "##"], "#minecraft:leaves", mod("hedge"), 2), "#minecraft:leaves")
    recipe("flowering_hedge", shapeless([mod("hedge"), "#minecraft:small_flowers"], mod("flowering_hedge")), mod("hedge"))
    recipe("blue_dye_from_bluebells", shapeless([mod("bluebells")], "minecraft:blue_dye"), mod("bluebells"))
    recipe("purple_dye_from_heather", shapeless([mod("heather")], "minecraft:purple_dye"), mod("heather"))
    recipe("red_dye_from_cranberries", shapeless([mod("cranberries")], "minecraft:red_dye"), mod("cranberries"))
    recipe("light_blue_dye_from_frostfern", shapeless([mod("frostfern")], "minecraft:light_blue_dye"), mod("frostfern"))
    recipe("orange_dye_from_starfish", shapeless([mod("starfish")], "minecraft:orange_dye"), mod("starfish"))
    recipe("pink_dye_from_lotus", shapeless([mod("lotus")], "minecraft:pink_dye"), mod("lotus"))
    recipe("white_dye_from_salt", shapeless([mod("salt_crust")], "minecraft:white_dye", 2), mod("salt_crust"))
    recipe("cobblestone_from_pebbles", shaped(["##", "##"], mod("pebbles"), "minecraft:cobblestone"), mod("pebbles"), "building_blocks")
    recipe("sticks_from_driftwood", shapeless([mod("driftwood")], "minecraft:stick", 6), mod("driftwood"))
    recipe("pink_dye_from_clover", shapeless([mod("clover")], "minecraft:pink_dye"), mod("clover"))


def tag(path, *names, namespace="minecraft"):
    write(ROOT / f"data/{namespace}/tags/{path}.json", {"values": [n if ":" in n else mod(n) for n in names]})


def tags():
    extra = {
        "leaves": [f"{f}_leaves" for f in FRUITS] + list(LEAVES),
        "saplings": [f"{f}_sapling" for f in (*FRUITS, *SMALL_TREES)],
        "flower_pots": [f"potted_{f}_sapling" for f in (*FRUITS, *SMALL_TREES)] + ["potted_bluebells", "potted_heather", "potted_frostfern"],
    }
    for kind in ("block", "item"):
        members = {}
        for file in (VANILLA_DATA / f"tags/{kind}").rglob("*.json"):
            found = [v for v in json.loads(file.read_text())["values"] if isinstance(v, str) and "poplar" in v]
            name = str(file.relative_to(VANILLA_DATA / f"tags/{kind}"))[:-5]
            ours = [to_wood(v, w) for w in WOODS for v in found if not re.search("boat|_leaves", v)]
            ours += extra.get(name, []) if found else []
            if "sulfur" not in name:
                ours += [to_stone(v, *pair) for pair in stone_shapes() for v in json.loads(file.read_text())["values"] if isinstance(v, str) and "mud_brick" in v]
            if ours and name != "poplar_logs":
                members[name] = ours
        for name in ("small_flowers",):
            members[name] = ["bluebells", "heather", "frostfern"]
        members["flowers"] = ["clover"]
        if kind == "block":
            members |= {
                "bee_attractive": ["bluebells", "clover", "heather"],
                "inside_step_sound_blocks": ["clover"],
                "replaceable": ["thatch_grass", "lumen_grass"],
                "replaceable_by_trees": ["thatch_grass", "reeds", "giant_fern"],
                "dirt": ["lumen_moss"],
                "supports_vegetation": ["lumen_moss", "ash"],
                "sword_efficient": ["hedge", "flowering_hedge", "willow_strands"],
                "mineable/pickaxe": [*members["mineable/pickaxe"], "low_stone_wall", "pebbles", "salt_crust", "steam_vent", "hot_spring_stone", "hollow_stone", "rich_tin_ore", *TOUGH],
                "needs_iron_tool": [t for t in TOUGH if t != "sky_crystal"],
                "mineable/shovel": ["ash"],
                "needs_stone_tool": ["rich_tin_ore"],
                # Ores and other things of the underground go into our stone as well.
                "stone_ore_replaceables": ["chalk", "ochre_stone", "cinder_rock", "hollow_stone"],
                "mineable/hoe": ["lumen_moss", "hedge", "flowering_hedge", "thatch", "thatch_stairs", "thatch_slab"],
            }
            members["mineable/axe"] = [*members.get("mineable/axe", []), "driftwood", "glowcap_block", "glowcap_stem"]
            members["blocks_motion_no_leaves"] += ["low_stone_wall", "hedge", "flowering_hedge", "thatch", "thatch_stairs", "thatch_slab", "driftwood", "salt_crust", "steam_vent", "hot_spring_stone", "glowcap_block", "glowcap_stem", "hollow_stone", "rich_tin_ore", "ash", "lumen_moss", *TOUGH]
        members["stairs"] += ["thatch_stairs"]
        members["slabs"] += ["thatch_slab"]
        for name, values in members.items():
            tag(f"{kind}/{name}", *values)
    # The Create World screen offers what is in these lists, "extended" while Alt is held.
    for name in ("normal", "extended"):
        write(ROOT / f"data/minecraft/tags/worldgen/world_preset/{name}.json", {"replace": True, "values": ["minecraft:normal"]})


# ---------------------------------------------------------------- the shape of the land

def add(left, right):
    return {"type": "minecraft:add", "left": left, "right": right}


def mul(left, right):
    return {"type": "minecraft:mul", "left": left, "right": right}


def curve(coordinate, *points):
    """Goes smoothly through (input, output) points."""
    return {"type": "minecraft:spline", "spline": {"coordinate": coordinate, "points": [{"derivative": 0.0, "location": x, "value": y} for x, y in points]}}


def where(value, low, high, then, otherwise=0.0):
    """Only works out the land of a region where the climate fits. The game checks this for a whole chunk at once."""
    return {"type": "minecraft:range_choice", "input": value, "min_inclusive": low, "max_exclusive": high, "when_in_range": then, "when_out_of_range": otherwise}


def stairs():
    """Turns a height into the height of the terrace it is on. Each terrace is flat for most of its height and then climbs steeply."""
    level = lambda y: (y - 128) / 128
    points = [{"derivative": 1.0, "location": level(TERRACES[0] - 4), "value": level(TERRACES[0] - 4)}]
    for y in TERRACES:
        points += [{"derivative": 0.0, "location": level(y + 0.5), "value": level(y)}, {"derivative": 0.0, "location": level(y + TERRACE - 1.5), "value": level(y + 1.5)}]
    points.append({"derivative": 1.0, "location": level(TERRACES[-1] + TERRACE + 10), "value": level(TERRACES[-1] + TERRACE + 10)})
    return {"type": "minecraft:spline", "spline": {"coordinate": mod("overworld/rolling"), "points": points}}


def land_shape():
    overworld = ROOT / "data/minecraft/worldgen/density_function/overworld"
    # Smaller numbers make climates, continents and rivers wider. The game uses 0.25 for all of them.
    for name, scale in (("temperature", 0.17), ("vegetation", 0.21), ("continents", 0.2), ("erosion", 0.21), ("ridges", 0.21)):
        function = vanilla(f"worldgen/density_function/overworld/{name}")
        function.get("input", function)["xz_scale"] = scale
        if name == "erosion":
            # Low erosion is where mountains stand. This gives more of them without losing the flat land.
            function["input"] = add(mul(1.25, function["input"]), -0.11)
        if name == "temperature":
            # The game has five times as much frozen land as desert. This evens it out a little.
            function = add(mul(1.1, function), 0.04)
        if name in ("temperature", "vegetation"):
            # The game reads these once, but the land shape below needs them many times.
            function = {"type": "minecraft:cache", "input": function}
        write(overworld / f"{name}.json", function)

    write(DATA / "worldgen/noise/hills.json", {"base_amplitude": 1.1, "base_octave": -7, "octave_count": 2})
    rolling = add(0.018, mul(0.05, {"type": "minecraft:noise", "noise": mod("hills"), "xz_scale": 1.0, "y_scale": 0.0}))
    # Hills fade out towards coasts, rivers and swamps, and are almost twice as high on dry land.
    mask = mul(
        mul(curve("minecraft:overworld/continents", (-0.12, 0.0), (0.04, 1.0)), curve("minecraft:overworld/ridges_folded", (-0.8, 0.0), (-0.25, 1.0))),
        mul(curve("minecraft:overworld/erosion", (-0.5, 0.4), (-0.2, 1.0), (0.42, 1.0), (0.54, 0.0)), curve("minecraft:overworld/vegetation", (-0.45, 1.8), (-0.25, 1.0))),
    )
    # The mountains of the mild climate reach higher, and go up in terraces.
    mild = curve("minecraft:overworld/temperature", (-0.2, 0.0), (-0.14, 1.0), (0.19, 1.0), (0.25, 0.0))
    inland = curve("minecraft:overworld/continents", (-0.12, 0.0), (-0.04, 1.0))
    peaks = mul(mul(mild, inland), mul(curve("minecraft:overworld/erosion", (-0.85, 1.0), (-0.55, 0.0)), curve("minecraft:overworld/ridges_folded", (0.0, 0.0), (0.5, 1.0))))
    height = add(add("minecraft:overworld/offset", mul(mask, rolling)), mul(0.25, peaks))
    # Cool and mild coasts: a cliff right behind the beach where the land is steep, and bays where it is flat.
    coastal = curve("minecraft:overworld/temperature", (-0.5, 0.0), (-0.43, 1.0), (0.18, 1.0), (0.25, 0.0))
    away_from_rivers = curve("minecraft:overworld/ridges_folded", (-0.85, 0.0), (-0.6, 1.0))
    cliff = mul(mul(curve("minecraft:overworld/continents", (-0.172, 0.0), (-0.164, 1.0), (-0.1, 0.7), (0.06, 0.0)), away_from_rivers), curve("minecraft:overworld/erosion", (-0.32, 1.0), (-0.2, 0.0)))
    bays = mul(curve("minecraft:overworld/continents", (-0.24, 0.0), (-0.18, 1.0), (-0.12, 0.7), (-0.05, 0.0)), {"type": "minecraft:noise", "noise": mod("hills"), "xz_scale": 2.6, "y_scale": 0.0})
    height = add(height, mul(coastal, add(mul(0.15, cliff), mul(0.04, bays))))
    write(DATA / "worldgen/density_function/overworld/land.json", {"type": "minecraft:cache", "input": height})

    def noise(name, octave, xz_scale=1.0):
        write(DATA / f"worldgen/noise/{name}.json", {"base_amplitude": 1.0, "base_octave": octave, "octave_count": 1})
        return {"type": "minecraft:noise", "noise": mod(name), "xz_scale": xz_scale, "y_scale": 0.0}

    # Each of these regions replaces the land of the game in its own climate. A mask says how much, from 0 to 1.
    heat, rain, erosion = "minecraft:overworld/temperature", "minecraft:overworld/vegetation", "minecraft:overworld/erosion"
    warm = mul(curve(heat, (0.2, 0.0), (0.25, 1.0), (0.53, 1.0), (0.55, 0.0)), mul(inland, curve("minecraft:overworld/ridges_folded", (-0.9, 0.0), (-0.6, 1.0))))
    hot = mul(curve(heat, (0.55, 0.0), (0.57, 1.0)), mul(inland, curve("minecraft:overworld/ridges_folded", (-0.95, 0.0), (-0.75, 1.0))))
    dry = curve(rain, (-0.17, 1.0), (-0.1, 0.0))
    level = lambda y: (y - 128) / 128
    swap = lambda mask, target: mul(mask, add(target, mul(-1.0, mod("overworld/land"))))
    volcano = swap(mul(mul(warm, dry), curve(erosion, (-0.44, 1.0), (-0.37, 0.0))), add(add(level(82), mul(0.1, noise("hills_small", -6))),
                   curve(noise("volcanoes", -8), (-0.25, 0.0), (0.05, 0.16), (0.42, 0.74), (0.5, 0.72), (0.62, 0.4))))
    bowl = swap(mul(mul(warm, curve(rain, (0.3, 0.0), (0.36, 1.0))), curve(erosion, (-0.28, 1.0), (-0.22, 0.0))),
                add(level(92), curve(noise("bowls", -8, 1.3), (-0.2, 0.0), (0.05, 0.34), (0.12, 0.34), (0.2, -0.2))))
    gorge = swap(mul(mul(warm, curve(rain, (0.1, 0.0), (0.14, 1.0), (0.27, 1.0), (0.3, 0.0))), curve(erosion, (-0.02, 1.0), (0.05, 0.0))),
                 add(add(level(98), mul(0.08, noise("hills_small", -6))), curve(noise("gorges", -8, 1.4), (-0.13, 0.0), (-0.05, -0.29), (0.05, -0.29), (0.13, 0.0))))
    salt = mul(mul(hot, curve(rain, (-0.37, 1.0), (-0.35, 0.0))), mul(curve(erosion, (0.05, 0.0), (0.075, 1.0)), curve("minecraft:overworld/ridges", (-0.06, 1.0), (0.0, 0.0))))
    write(DATA / "worldgen/density_function/overworld/salt.json", {"type": "minecraft:cache", "input": where(heat, 0.55, 9.0, salt)})
    flats = swap(mod("overworld/salt"), level(66.5))
    # Islands of reeds with water all around them.
    marsh = mul(mul(warm, curve(rain, (0.1, 0.0), (0.14, 1.0))), mul(curve(erosion, (0.05, 0.0), (0.09, 1.0)), curve("minecraft:overworld/ridges", (-0.27, 0.0), (-0.22, 1.0), (0.22, 1.0), (0.27, 0.0))))
    write(DATA / "worldgen/density_function/overworld/marsh.json", {"type": "minecraft:cache", "input": where(heat, 0.2, 0.55, marsh)})
    delta = swap(mod("overworld/marsh"), add(level(62.3), mul(0.035, noise("hills_small", -6))))
    # Dunes rise slowly on one side and fall steeply on the other.
    dunes = mul(mul(mul(hot, dry), add(1.0, mul(-1.0, mod("overworld/salt")))), mul(0.17, curve(noise("dunes", -6), (-0.6, 0.0), (0.0, 1.0), (0.12, 0.3), (0.6, 0.0))))
    ochre = mul(mul(warm, dry), curve(erosion, (-0.37, 0.0), (-0.31, 1.0), (-0.02, 1.0), (0.05, 0.0)))
    write(DATA / "worldgen/density_function/overworld/ochre.json", {"type": "minecraft:cache", "input": where(heat, 0.2, 0.55, ochre)})
    mesas = mul(mod("overworld/ochre"), curve({"type": "minecraft:noise", "noise": mod("hills"), "xz_scale": 0.9, "y_scale": 0.0}, (-0.3, 0.02), (0.0, 0.14), (0.4, 0.42)))
    # Skyfall lies between the dry and the wet land. Its shelves climb in high steps.
    fallen = mul(warm, curve(rain, (-0.1, 0.0), (-0.07, 1.0), (0.07, 1.0), (0.1, 0.0)))
    shelves = swap(mul(fallen, mul(curve(erosion, (-0.02, 1.0), (0.05, 0.0)), curve("minecraft:overworld/ridges", (0.0, 0.0), (0.06, 1.0)))),
                   add(level(84), curve(noise("shelves", -7), (-0.45, 0.0), (-0.4, 0.14), (-0.1, 0.17), (-0.05, 0.32), (0.22, 0.34), (0.27, 0.5))))
    # The meteor fields and the barrens are open and nearly level, so that craters and wreckage show from far away.
    plains = mul(fallen, curve(erosion, (0.05, 0.0), (0.09, 1.0)))
    write(DATA / "worldgen/density_function/overworld/ash_plains.json", {"type": "minecraft:cache", "input": where(heat, 0.2, 0.55, plains)})
    ashes = swap(mod("overworld/ash_plains"), add(level(74), mul(0.045, noise("hills_small", -6))))
    # The driest spots of the mild land are round. One big meteorite made each of them.
    bowl_mask = mul(mul(mild, inland), mul(curve(rain, (-0.5, 1.0), (-0.44, 0.0)), curve(erosion, (-0.28, 0.0), (-0.2, 1.0))))
    write(DATA / "worldgen/density_function/overworld/crater.json", {"type": "minecraft:cache", "input": where(heat, -0.2, 0.25, bowl_mask)})
    crater = swap(mod("overworld/crater"),
                  curve(rain, (-0.68, level(65)), (-0.575, level(68)), (-0.53, level(84)), (-0.5, level(104)), (-0.48, level(100)), (-0.44, level(76))))
    height = mod("overworld/land")
    def total(first, *rest):
        for other in rest:
            first = add(first, other)
        return first

    warm_land = where(rain, -9.0, -0.1, total(volcano, mesas), where(rain, -0.1, 0.1, total(shelves, ashes), total(bowl, gorge, delta)))
    height = add(height, where(heat, 0.2, 0.55, warm_land, where(heat, 0.55, 9.0, total(flats, dunes))))
    height = add(height, where(heat, -0.2, 0.25, crater))
    write(DATA / "worldgen/density_function/overworld/rolling.json", {"type": "minecraft:cache", "input": height})
    terraced = add(mod("overworld/ochre"), mul(mul(mild, inland), curve("minecraft:overworld/erosion", (-0.36, 1.0), (-0.28, 0.0))))
    write(DATA / "worldgen/density_function/overworld/offset.json", {
        "type": "minecraft:cache", "input": add(mod("overworld/rolling"), mul(terraced, add(stairs(), mul(-1.0, mod("overworld/rolling"))))),
    })
    # The higher the factor, the less the ground is broken up. The salt flats and the delta have to be really flat.
    steady = add(mod("overworld/salt"), mod("overworld/marsh"))
    write(overworld / "factor.json", add(vanilla("worldgen/density_function/overworld/factor"), mul(14.0, add(steady, mul(0.6, add(mod("overworld/ash_plains"), mod("overworld/crater")))))))
    # Caves stay below this lid of solid ground, so that the water above them does not drain away.
    least = lambda left, right: {"type": "minecraft:min", "left": left, "right": right}
    lid = least(least("minecraft:overworld/depth", add(steady, -0.5)), {"type": "minecraft:gradient", "axis": "y", "from_coordinate": 42, "from_value": -1.0, "to_coordinate": 46, "to_value": 1.0})
    final = vanilla("worldgen/density_function/overworld/final_density")
    inside = final["left"]["left"]["input"]["input"]["left"]
    inside["input"] = hollowed(inside["input"], noise, least)
    final["left"] = {"type": "minecraft:max", "left": final["left"], "right": lid}
    write(overworld / "final_density.json", final)
    for name in ("depth", "preliminary_surface_level"):
        text = (VANILLA_DATA / f"worldgen/density_function/overworld/{name}.json").read_text()
        write(overworld / f"{name}.json", json.loads(text.replace("minecraft:overworld/offset", "bigfatmod:overworld/offset")))

    settings = vanilla("worldgen/noise_settings/overworld")
    settings["material_rule"] = "bigfatmod:overworld"
    for target in settings["spawn_target"]:
        target["minecraft:overworld/temperature"] = [-0.15, 0.2]
    # Under the wet lands the caves hold water up to one level, so the lakes are still. The game sets its levels in steps of 40 blocks: this one is -20.
    wet = mul(mod("overworld/lakes"), mul({"type": "minecraft:gradient", "axis": "y", "from_coordinate": -6, "from_value": 1.0, "to_coordinate": -2, "to_value": 0.0},
                                          {"type": "minecraft:gradient", "axis": "y", "from_coordinate": -42, "from_value": 0.0, "to_coordinate": -40, "to_value": 1.0}))
    aquifers = settings["aquifers"]
    dry = add(1.0, mul(-1.0, mod("overworld/lakes")))
    aquifers["fluid_level_floodedness"] = add(mul(dry, aquifers["fluid_level_floodedness"]), add(mul(0.62, wet), mul(-1.0, add(mod("overworld/lakes"), mul(-1.0, wet)))))
    # The game reads these two by cell and not by place: the height of a level in a cell, and lava in place of water.
    # So they change everywhere: levels no longer differ between neighbours, and only the lowest cell keeps its lava.
    aquifers["fluid_level_spread"] = 0.0
    aquifers["lava"] = mul({"type": "minecraft:gradient", "axis": "y", "from_coordinate": -2, "from_value": 1.0, "to_coordinate": -1, "to_value": 0.0}, aquifers["lava"])
    write(ROOT / "data/minecraft/worldgen/noise_settings/overworld.json", settings)
    write(DATA / "worldgen/material_rule/overworld.json", ground())


def hollowed(density, noise, least):
    """Adds the big caves of our own cave biomes and the floating islands. Positive is rock and negative is air."""
    heat, rain, continents, erosion, folds = (f"minecraft:overworld/{n}" for n in ("temperature", "vegetation", "continents", "erosion", "ridges"))
    most = lambda left, right: {"type": "minecraft:max", "left": left, "right": right}
    size = lambda value: {"type": "minecraft:abs", "input": value}
    height = lambda middle: size({"type": "minecraft:gradient", "axis": "y", "from_coordinate": middle - 256, "from_value": -256.0, "to_coordinate": middle + 256, "to_value": 256.0})
    keep = lambda name, value: (write(DATA / f"worldgen/density_function/overworld/{name}.json", {"type": "minecraft:cache", "input": value}), mod(f"overworld/{name}"))[1]
    hall = lambda middle, half: mul(0.04, add(height(middle), mul(-1.0, half)))

    balmy = curve(heat, (0.2, 0.0), (0.24, 1.0), (0.51, 1.0), (0.55, 0.0))
    gentle = curve(heat, (-0.45, 0.0), (-0.41, 1.0), (0.16, 1.0), (0.2, 0.0))
    inland = curve(continents, (-0.11, 0.0), (-0.07, 1.0))
    jungle = mul(mul(balmy, inland), curve(rain, (0.1, 0.0), (0.15, 1.0), (0.65, 1.0), (0.7, 0.0)))
    shore = mul(mul(curve(heat, (-0.15, 0.0), (-0.11, 1.0), (0.16, 1.0), (0.2, 0.0)), curve(folds, (0.0, 0.0), (0.06, 1.0))), curve(continents, (-0.19, 0.0), (-0.17, 1.0), (-0.13, 1.0), (-0.11, 0.0)))
    lakes = keep("lakes", add(jungle, shore))
    only = lambda mask, value, otherwise=5.0: where(mask, 1.0e-6, 99.0, value, otherwise)
    density = least(density, only(lakes, hall(-16, keep("lake_halls", add(-5.0, mul(lakes, add(15.0, mul(16.0, noise("lake_halls", -6)))))))))
    highlands = keep("highlands", mul(mul(gentle, curve(continents, (0.03, 0.0), (0.07, 1.0))), curve(erosion, (-0.5, 1.0), (-0.45, 0.0))))
    galleries = keep("galleries", add(-5.0, mul(highlands, add(19.0, mul(-48.0, size(noise("galleries", -7)))))))
    density = least(density, only(highlands, most(hall(44, galleries), mul(1.6, add(noise("gallery_pillars", -4), -0.42)))))
    hot = keep("hot_rock", mul(mul(balmy, inland), curve(rain, (-0.14, 1.0), (-0.1, 0.0))))
    density = least(density, only(hot, hall(-45, keep("boilers", add(-5.0, mul(hot, add(15.0, mul(18.0, noise("boilers", -6)))))))))
    # Round rooms not far below the grass.
    homely = keep("cellars", mul(mul(gentle, inland), mul(curve(erosion, (-0.22, 0.0), (-0.18, 1.0), (0.5, 1.0), (0.55, 0.0)), curve(folds, (-0.27, 1.0), (-0.2, 0.0)))))
    room = {"type": "minecraft:noise", "noise": mod("cellars"), "xz_scale": 1.0, "y_scale": 1.3}
    noise("cellars", -5)
    density = least(density, only(homely, add(add(0.5, mul(-1.0, room)), add(mul(3.5, size(add("minecraft:overworld/depth", -0.27))), mul(2.0, add(1.0, mul(-1.0, homely)))))))

    # Floating islands: flat on top and pointed below.
    sky = keep("isle_sky", mul(mul(curve(heat, (-0.15, 0.0), (-0.12, 1.0), (0.17, 1.0), (0.2, 0.0)), curve(rain, (0.1, 0.0), (0.14, 1.0))),
              mul(mul(curve(erosion, (-0.8, 0.0), (-0.72, 1.0), (-0.3, 1.0), (-0.22, 0.0)), curve(folds, (-0.1, 1.0), (0.0, 0.0))), curve(continents, (0.03, 0.0), (0.1, 1.0)))))
    for name, middle, octave, rare in (("low_isles", 176, -6, 0.2), ("high_isles", 212, -5, 0.36)):
        wide = keep(name, add(mul(sky, add(noise(name, octave), 1.0)), -1.0 - rare))
        top = {"type": "minecraft:gradient", "axis": "y", "from_coordinate": middle - 128, "from_value": 128.0, "to_coordinate": middle + 128, "to_value": -128.0}
        lift = mul(9.0, noise("isle_heights", -7))
        over = add(top, lift)
        density = most(density, only(sky, least(mul(2.0, wide), mul(0.05, least(over, add(mul(55.0, wide), mul(-1.0, over))))), -5.0))
    return density


def ground():
    def when(condition, *then):
        return {"type": "minecraft:condition", "if_true": condition, "then_run": then[0] if len(then) == 1 else {"type": "minecraft:sequence", "sequence": list(then)}}

    def biome(*names):
        return {"type": "minecraft:biome", "biome_is": [mod(n) for n in names]}

    def noise(low, high=1.0e9, name="minecraft:surface"):
        return {"type": "minecraft:noise_threshold", "min_threshold": low, "max_threshold": high, "noise": name}

    def above(y):
        return {"type": "minecraft:y_above", "add_stone_depth": False, "anchor": {"absolute": y}, "surface_depth_multiplier": 0}

    def block(name):
        return {"type": "minecraft:block", "result_state": mc(name)}

    def own(name):
        return {"type": "minecraft:block", "result_state": mod(name)}

    STEEP = {"type": "bigfatmod:cliff", "rise": 3}

    def below(y):
        return {"type": "minecraft:not", "invert": above(y)}

    def by_biome(*rules):
        """Joins rules that each start with a biome, so that the game looks the biome up once."""
        found = {}
        for rule in rules:
            for name in rule["if_true"]["biome_is"]:
                found.setdefault(name, []).append(rule["then_run"])
        return {"type": "bigfatmod:by_biome", "rules": [
            {"biome_is": [name], "then_run": then[0] if len(then) == 1 else {"type": "minecraft:sequence", "sequence": then}} for name, then in found.items()
        ]}

    swamp = "minecraft:surface_swamp"
    patches = when({"type": "minecraft:above_preliminary_surface"}, when(
        "minecraft:on_floor",
        by_biome(
        when(biome("willowmere"), when(above(62), when({"type": "minecraft:not", "invert": above(63)}, when(noise(0.0, name=swamp), block("water"))))),
        when(biome("lotus_delta"), when(above(62), when(below(63), when(noise(-0.05, name=swamp), block("water"))))),
        when(biome("cranberry_bog"), when(above(62), when(below(63), when(noise(-0.12, name=swamp), block("water"))))),
        ), when("minecraft:not_underwater", by_biome(
            when(biome("willowmere"), when(noise(0.45), when({"type": "minecraft:not", "invert": above(66)}, block("mud")))),
            when(biome("thatch_downs"), when(noise(0.5), block("coarse_dirt"))),
            when(biome("old_orchard"), when(noise(0.62), block("coarse_dirt"))),
            when(biome("bluebell_wood"), when(noise(0.42), block("podzol")), when(noise(-1.0e9, -0.6), block("moss_block"))),
            when(biome("copperleaf_forest"), when(noise(0.5), block("podzol")), when(noise(-1.0e9, -0.72), block("coarse_dirt"))),
            when(biome("larch_slopes"), when(noise(0.3), block("podzol")), when(noise(-1.0e9, -0.55), block("coarse_dirt"))),
            when(biome("cranberry_bog"), when(below(66), when(noise(0.35), block("mud"))), when(noise(-1.0e9, -0.45), block("podzol"))),
            when(biome("smoky_hollow"), when(noise(0.15), block("podzol")), when(noise(-1.0e9, -0.3), block("moss_block"))),
            when(biome("heather_moor"), when(STEEP, block("stone")), when(noise(0.48), block("coarse_dirt")), when(noise(-1.0e9, -0.7), block("stone"))),
            when(biome("cloudrest_meadows"), when(STEEP, block("stone"))),
            when(biome("hoarfrost_wood"), when(noise(0.5), block("snow_block"))),
            when(biome("snowbound_pines"), when(noise(0.25), block("snow_block")), when(noise(-1.0e9, -0.3), block("podzol"))),
            when(biome("stillwater_tarns"), when(STEEP, block("stone")), when(noise(0.45), block("stone")), when(noise(-1.0e9, -0.55), block("gravel"))),
            when(biome("frostfern_glade"), when(noise(0.3), block("moss_block")), when(noise(-1.0e9, -0.5), block("podzol"))),
            when(biome("steam_vent_basin"), when(noise(0.15), block("calcite")), when(noise(-0.25, 0.0), own("ochre_stone")), when(noise(-1.0e9, -0.45), block("coarse_dirt"))),
            when(biome("juniper_scrub"), when(noise(0.25), block("red_sand")), when(noise(-1.0e9, -0.45), block("coarse_dirt"))),
            when(biome("bottletree_savanna"), when(noise(0.45), block("coarse_dirt")), when(noise(-1.0e9, -0.65), block("red_sand"))),
            when(biome("hidden_spring"), when(noise(0.25), block("sand")), when(noise(-1.0e9, -0.6), block("sand"))),
            when(biome("rubberwood_jungle"), when(noise(0.2), block("podzol")), when(noise(-1.0e9, -0.5), block("moss_block"))),
            when(biome("fern_gorge"), when(STEEP, block("stone")), when(noise(0.2), block("moss_block")), when(noise(-1.0e9, -0.5), block("podzol"))),
            when(biome("mistfall_basin"), when(STEEP, block("stone")), when(noise(0.3), block("moss_block"))),
            when(biome("lotus_delta"), when(below(65), when(noise(0.3), block("mud")))),
            when(biome("glowcap_hollow"), when(noise(0.1), block("podzol")), when(noise(-1.0e9, -0.25), block("moss_block"))),
            when(biome("wisteria_court"), when(noise(0.5), block("moss_block"))),
            when(biome("sea_stack_coast"), when(STEEP, block("stone")), when(below(64), block("gravel")), when(noise(0.5), block("stone"))),
            when(biome("chalk_headland"), when(STEEP, own("chalk")), when(below(64), own("chalk"))),
            when(biome("terrace_falls"), when(STEEP, block("stone")), when(noise(0.6), block("moss_block"))),
        )),
    ), when(
        "minecraft:under_floor", by_biome(
        when(biome("pebble_cove"), when(below(68), when(noise(0.35), block("sand")), when(noise(-1.0e9, -0.6), block("stone")), block("gravel"))),
        when(biome("tidepool_shore"), when(below(67),
             when("minecraft:on_floor", when(above(62), when(below(63), when(noise(0.1, name=swamp), block("water"))))),
             when(noise(0.3), block("sand")), when(noise(-1.0e9, -0.45), block("tuff")), block("stone"))),
        when(biome("sea_stack_coast"), when(STEEP, block("stone"))),
        when(biome("chalk_headland"), when(STEEP, own("chalk"))),
        when(biome("dune_sea"), block("sand")),
        when(biome("saltglass_flats"), when("minecraft:on_floor", own("salt_crust")), block("calcite")),
        when(biome("hidden_spring"), when(noise(0.25), block("sand")), when(noise(-1.0e9, -0.6), block("sand"))),
        when(biome("steam_vent_basin"), when(noise(-0.25, 0.0), own("ochre_stone")), when(noise(0.15), block("calcite"))),
        when(biome("juniper_scrub"), block("terracotta")),
        when(biome("fern_gorge", "mistfall_basin"), when(STEEP, block("stone"))),
        when(biome("heather_moor", "terrace_falls", "cloudrest_meadows"), when(STEEP, block("stone"))),
        when(biome("greywall_peaks"),
             when("minecraft:on_floor", when({"type": "minecraft:not", "invert": STEEP}, when(above(178), when(noise(-0.35), block("snow_block"))))),
             when(noise(0.35), block("andesite")), when(noise(-1.0e9, -0.5), block("calcite")), block("stone")),
    )))
    # The whole headland is chalk, so every cliff is white from top to bottom.
    bands = ("ochre_stone", "ochre_stone", "ochre_stone", "orange_terracotta", "ochre_stone", "yellow_terracotta", "ochre_stone", "brown_terracotta", "red_sandstone", "ochre_stone", "ochre_stone", "orange_terracotta", "white_terracotta")
    color = lambda name: own(name) if name == "ochre_stone" else block(name)
    banded = [when(above(y), color(bands[y % len(bands)])) for y in range(190, 58, -1) if bands[y % len(bands)] != bands[(y - 1) % len(bands)] or y == 59]
    ochre = when(biome("ochre_steps"), when("minecraft:on_floor", when(noise(0.35), when({"type": "minecraft:not", "invert": STEEP}, block("red_sand")))), when(above(59), *banded))
    cinder = when(biome("cinder_ridge"), when("minecraft:on_floor", when(noise(0.55), block("gravel")), when(noise(-0.02, 0.008), block("magma_block")), when(noise(-1.0e9, -0.5), block("smooth_basalt"))), when(above(40), own("cinder_rock")))
    dunes = when(biome("dune_sea"), when("minecraft:very_deep_under_floor", when({"type": "minecraft:not", "invert": "minecraft:under_floor"}, block("sandstone"))))
    caves = [
        when(biome("boiler_deeps"), when("minecraft:on_floor", when(noise(0.35), block("magma_block"))), when(noise(-0.035, 0.035), block("magma_block")), when(noise(-1.0e9, -0.5), block("smooth_basalt")), own("cinder_rock")),
        when(biome("tinstone_galleries"), when(noise(-0.05, 0.05), block("calcite")), when(noise(0.5), block("andesite")), block("tuff")),
        when(biome("pale_hollows"), when(noise(0.0), own("hollow_stone"))),
    ]
    skyfall = [
        when(biome("meteor_fields"), when("minecraft:under_floor", when(noise(0.55), own("meteor_rock")), when(noise(-0.03, 0.02), block("magma_block")), when(noise(-0.06, 0.05), block("basalt")), when(noise(-1.0e9, -0.45), block("coarse_dirt")), own("ash"))),
        when(biome("wreckfall_barrens"), when("minecraft:under_floor", when(noise(0.4), block("gravel")), when(noise(-1.0e9, -0.6), block("basalt")), own("ash"))),
        when(biome("lumen_thicket"), when(STEEP, own("meteor_rock")), when("minecraft:on_floor", own("lumen_moss"))),
        when(biome("crystal_shelf"), when("minecraft:on_floor", when({"type": "minecraft:not", "invert": STEEP}, when(noise(0.35), own("ash")), when(noise(-1.0e9, -0.5), own("lumen_moss")))), when(above(50), when(noise(-0.1, 0.1), own("meteor_rock")), block("blackstone"))),
        when(biome("starfall_crater"), when("minecraft:under_floor", when(noise(0.3), own("ash")), when(noise(-0.02, 0.01), block("magma_block")), when(noise(-1.0e9, -0.35), block("tuff")), own("meteor_rock"))),
    ]
    isles = when(biome("drifting_isles"), when("minecraft:on_ceiling", when(above(130), when(noise(0.2), block("moss_block")))))
    chalk = when(biome("chalk_headland"), when(above(36), when({"type": "minecraft:not", "invert": "minecraft:under_floor"}, own("chalk"))))
    return {"type": "minecraft:sequence", "sequence": [patches, by_biome(chalk, ochre, cinder, dunes, isles, *skyfall, *caves), "minecraft:overworld"]}


# ---------------------------------------------------------------- what grows where

AIR = {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}
IN_BIOME, SQUARE = {"type": "minecraft:biome"}, {"type": "minecraft:in_square"}
DRY = {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}


def height(kind):
    return {"type": "minecraft:heightmap", "heightmap": kind}


def count(n):
    return {"type": "minecraft:count", "count": n}


def sometimes(*options):
    return count({"type": "minecraft:weighted_list", "distribution": [{"data": n, "weight": w} for n, w in options]})


def rarity(n):
    return {"type": "minecraft:rarity_filter", "chance": n}


def only_if(predicate):
    return {"type": "minecraft:block_predicate_filter", "predicate": predicate}


def survives(state):
    return {"type": "minecraft:would_survive", "state": state}


def around(xz, y=3):
    spread = lambda n: {"type": "minecraft:trapezoid", "max": n, "min": -n, "plateau": 0}
    return {"type": "minecraft:offset", "x": spread(xz), "y": spread(y), "z": spread(xz)}


def patches(amount, tries, xz=7, y=3):
    """Patches of a plant. The amount is the number of patches, or the placements that pick it."""
    start = amount if isinstance(amount, list) else [count(amount)]
    return [*start, SQUARE, height("MOTION_BLOCKING"), IN_BIOME, count(tries), around(xz, y), only_if(AIR)]


def trees(amount, sapling="minecraft:oak_sapling"):
    return [amount, SQUARE, DRY, height("OCEAN_FLOOR"), IN_BIOME, only_if(survives(sapling))]


def feature(name, value):
    write(DATA / f"worldgen/feature/{name}.json", value)


def placed(name, what, placement):
    write(DATA / f"worldgen/placed_feature/{name}.json", {"feature": what, "placement": placement})


def simple(state):
    return {"type": "minecraft:simple_block", "to_place": {"id": state} if isinstance(state, str) else state}


def mix(*options):
    return {"type": "minecraft:weighted", "entries": [{"data": s, "weight": w} for s, w in options]}


def one_of(default, *options):
    inline = lambda f: {"feature": f, "placement": []}
    return {"type": "minecraft:random_selector", "default": inline(default), "features": [{"chance": c, "feature": inline(f)} for c, f in options]}


def tree(leaves, log, trunk, foliage, decorators=(), limit=1):
    provider = leaves if isinstance(leaves, dict) else leaf_state(leaves)
    return {
        "type": "minecraft:tree", "below_trunk_provider": "minecraft:soil_beneath_tree", "decorators": list(decorators), "foliage_placer": foliage,
        "foliage_provider": provider, "ignore_vines": True, "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": limit, "upper_size": 2 if limit > 1 else 1},
        "trunk_placer": trunk, "trunk_provider": {"id": log, "properties": {"axis": "y"}},
    }


def leaf_state(name, **extra):
    return {"id": name, "properties": {**extra, "distance": "7", "persistent": "false", "waterlogged": "false"}}


def straight(base, rand):
    return {"type": "minecraft:straight_trunk_placer", "base_height": base, "height_rand_a": rand, "height_rand_b": 0}


def blob(radius, high):
    return {"type": "minecraft:blob_foliage_placer", "height": high, "offset": 0, "radius": radius}


def ball(radius, half_height):
    return {"type": "bigfatmod:round_foliage_placer", "radius": radius, "offset": 0, "half_height": half_height}


def features():
    litter = [d for d in vanilla("worldgen/feature/oak_bees_0002_leaf_litter")["decorators"] if d["type"] == "minecraft:place_on_ground"]
    between = lambda low, high: {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high}

    feature("willow_tree", tree(
        mod("willow_leaves"), mod("willow_log"),
        {
            "type": "minecraft:cherry_trunk_placer", "base_height": 7, "height_rand_a": 2, "height_rand_b": 0,
            "branch_count": {"type": "minecraft:weighted_list", "distribution": [{"data": n, "weight": w} for n, w in ((1, 1), (2, 2), (3, 3))]},
            "branch_horizontal_length": between(2, 4), "branch_start_offset_from_top": {"min_inclusive": -4, "max_inclusive": -3},
            "branch_end_offset_from_top": between(-1, 0),
        },
        {"type": "bigfatmod:willow_foliage_placer", "radius": between(3, 4), "offset": 0},
        [{"type": "bigfatmod:hanging_strands", "block": mod("willow_strands"), "probability": 0.45, "max_length": 5}],
    ))
    for fruit in FRUITS:
        name = mod(f"{fruit}_leaves")
        bees = [{"type": "minecraft:beehive", "probability": 0.04}]
        shape = (straight(4, 1), blob(2, 3))
        # A tree from a sapling starts without fruit. Trees in the wild are at different stages.
        feature(f"{fruit}_tree", tree(leaf_state(name, age="0"), "minecraft:oak_log", *shape))
        feature(f"orchard_{fruit}_tree", tree(mix(*((leaf_state(name, age=str(a)), w) for a, w in enumerate((5, 3, 3)))), "minecraft:oak_log", *shape, bees))
    feature("orchard_trees", {"type": "bigfatmod:patchwork", "features": [mod(f"orchard_{f}_tree") for f in FRUITS], "patch_size": 40})
    feature("tall_oak", tree("minecraft:oak_leaves", "minecraft:oak_log", straight(9, 4), blob(3, 5), litter))
    feature("bluebell_wood_trees", one_of(
        mod("tall_oak"), (0.015, "minecraft:fallen_oak_tree"), (0.3, "minecraft:super_birch_bees_0002"), (0.15, "minecraft:birch_bees_0002"), (0.12, "minecraft:fancy_oak_bees_0002_leaf_litter"),
    ))
    feature("vale_trees", one_of("minecraft:oak_bees_002", (0.4, "minecraft:fancy_oak_bees_002"), (0.2, mod("orchard_apple_tree"))))

    crown = lambda base, rand, branches: {
        "type": "minecraft:cherry_trunk_placer", "base_height": base, "height_rand_a": rand, "height_rand_b": 0, "branch_count": branches,
        "branch_horizontal_length": between(2, 3), "branch_start_offset_from_top": {"min_inclusive": -4, "max_inclusive": -3}, "branch_end_offset_from_top": between(-1, 0),
    }
    for color in ("red", "orange"):
        feature(f"{color}_maple_tree", tree(mod(f"{color}_maple_leaves"), mod("maple_log"), crown(6, 3, between(2, 3)), ball(3, 2.4)))
        feature(f"wild_{color}_maple_tree", tree(mod(f"{color}_maple_leaves"), mod("maple_log"), crown(7, 4, between(1, 3)), ball(between(2, 3), 2.6), litter))
    feature("maple_tree", one_of(mod("orange_maple_tree"), (0.5, mod("red_maple_tree"))))
    fallen = vanilla("worldgen/feature/fallen_poplar_tree")
    for wood in ("maple", "larch"):
        fallen["trunk_provider"]["id"] = mod(f"{wood}_log")
        feature(f"fallen_{wood}_tree", fallen)
    feature("copperleaf_trees", one_of(mod("wild_orange_maple_tree"), (0.02, mod("fallen_maple_tree")), (0.5, mod("wild_red_maple_tree")), (0.12, "minecraft:birch_leaf_litter")))
    cone = {"type": "minecraft:spruce_foliage_placer", "offset": between(0, 2), "radius": between(2, 3), "trunk_height": between(2, 4)}
    feature("larch_tree", tree(mod("larch_leaves"), mod("larch_log"), straight(9, 5), cone, limit=2))
    feature("larch_trees", one_of(mod("larch_tree"), (0.02, mod("fallen_larch_tree")), (0.08, "minecraft:spruce")))
    feature("hollow_trees", one_of("minecraft:spruce", (0.05, mod("fallen_maple_tree")), (0.3, mod("wild_orange_maple_tree")), (0.2, "minecraft:mega_spruce"), (0.1, mod("larch_tree"))))
    feature("hollow_mushrooms", one_of("minecraft:huge_brown_mushroom", (0.4, "minecraft:huge_red_mushroom")))
    feature("cranberries", simple(mix(*(({"id": mod("cranberry_mat"), "properties": {"age": str(a)}}, w) for a, w in ((0, 1), (1, 1), (2, 5))))))
    feature("heather", simple(mod("heather")))
    feature("waterfall", {"type": "bigfatmod:waterfall", "min_drop": 5, "tries": 20})
    feature("boardwalk", {"type": "bigfatmod:boardwalk"})
    feature("cloud_flowers", simple(mix(("minecraft:oxeye_daisy", 3), ("minecraft:azure_bluet", 3), ("minecraft:pink_tulip", 2), ("minecraft:white_tulip", 2), ("minecraft:cornflower", 2), (mod("bluebells"), 1))))

    clover = mix(*(({"id": mod("clover"), "properties": {"facing": f, "flower_amount": str(n)}}, 1) for f in ("north", "east", "south", "west") for n in (2, 3, 4)))
    feature("fields", {"type": "bigfatmod:fields", "crop_density": 0.62, "crops": [
        clover,
        mix((mod("thatch_grass"), 1)),
        mix(("minecraft:poppy", 3), ("minecraft:short_grass", 2), ("minecraft:cornflower", 1)),
        mix(("minecraft:oxeye_daisy", 2), ("minecraft:short_grass", 3), ("minecraft:dandelion", 1)),
        mix(("minecraft:allium", 1)),
        mix(("minecraft:short_grass", 1)),
    ]})
    feature("clover", simple(clover))
    feature("bluebells", simple(mod("bluebells")))
    feature("thatch_grass", simple(mod("thatch_grass")))
    feature("reeds", simple({"id": mod("reeds"), "properties": {"half": "lower", "waterlogged": "false"}}))
    feature("meadow_flowers", simple(mix(("minecraft:oxeye_daisy", 3), ("minecraft:cornflower", 2), ("minecraft:dandelion", 2), ("minecraft:poppy", 1), ("minecraft:allium", 1))))
    feature("boulder", {"type": "minecraft:block_blob", "can_place_on": {"type": "minecraft:matching_block_tag", "tag": "minecraft:forest_rock_can_place_on"}, "state": "minecraft:andesite"})

    frosted = lambda log, *shape, limit=1: tree(mod("hoarfrost_leaves"), log, *shape, limit=limit)
    feature("frosted_spruce", frosted("minecraft:spruce_log", straight(6, 4), {**cone, "trunk_height": between(1, 2)}, limit=2))
    feature("frosted_birch", frosted("minecraft:birch_log", straight(6, 3), ball(2, 2.3)))
    feature("hoarfrost_trees", one_of(mod("frosted_spruce"), (0.35, mod("frosted_birch")), (0.02, "minecraft:fallen_birch_tree"), (0.1, "minecraft:spruce")))
    feature("snowbound_trees", one_of("minecraft:mega_spruce", (0.35, "minecraft:mega_pine"), (0.02, "minecraft:fallen_spruce_tree"), (0.35, "minecraft:spruce"), (0.1, mod("frosted_spruce"))))
    feature("frostfern", simple(mod("frostfern")))
    feature("snow_heap", simple(mix(*(({"id": "minecraft:snow", "properties": {"layers": str(n)}}, w) for n, w in ((2, 4), (3, 3), (4, 2), (6, 1))))))
    soft = mix(("minecraft:gravel", 2), ("minecraft:sand", 1))
    wet = lambda name, **extra: {"id": name, "properties": {**extra, "waterlogged": "true"}}
    feature("tarn", {"type": "bigfatmod:pool", "radius": between(4, 8), "depth": 4, "roughness": 4, "floor": mix(("minecraft:gravel", 2), ("minecraft:stone", 1)), "rim": mix(("minecraft:stone", 3), ("minecraft:snow_block", 3), ("minecraft:andesite", 1))})
    feature("glade_pool", {"type": "bigfatmod:pool", "radius": between(2, 5), "depth": 2, "roughness": 3, "floor": mix(("minecraft:clay", 1), ("minecraft:moss_block", 2)), "content": mix(("minecraft:seagrass", 1)), "chance": 0.3})
    feature("tidepool", {
        "type": "bigfatmod:pool", "radius": between(1, 4), "depth": 2, "roughness": 2, "floor": soft, "chance": 0.45,
        "content": mix(("minecraft:seagrass", 4), (wet(mod("starfish")), 3), (wet("minecraft:sea_pickle", pickles="2"), 2), (wet("minecraft:sea_pickle", pickles="1"), 1), (wet(mod("pebbles")), 1)),
    })
    feature("pebbles", simple(mod("pebbles")))
    feature("starfish", simple(mod("starfish")))
    log = lambda axis, direction: {"type": "minecraft:block_column", "allowed_placement": AIR, "direction": direction, "prioritize_tip": False, "layers": [{"height": between(2, 5), "provider": {"id": mod("driftwood"), "properties": {"axis": axis}}}]}
    feature("driftwood_x", log("x", "east")), feature("driftwood_z", log("z", "south"))
    feature("driftwood", one_of(mod("driftwood_x"), (0.5, mod("driftwood_z"))))
    feature("sea_stack", {"type": "bigfatmod:sea_stack", "height": between(8, 26), "radius": between(2, 4), "rock": mix(("minecraft:stone", 6), ("minecraft:andesite", 2), ("minecraft:cobblestone", 1)), "top": mix(("minecraft:grass_block", 3), ("minecraft:stone", 1))})
    feature("chalk_stack", {"type": "bigfatmod:sea_stack", "height": between(8, 20), "radius": between(2, 4), "rock": {"id": mod("chalk")}, "top": {"id": "minecraft:grass_block"}})

    palm = lambda *shape: tree(mod("palm_leaves"), mod("palm_log"), *shape)
    fronds = {"type": "bigfatmod:palm_foliage_placer", "radius": between(3, 4), "offset": 0}
    feature("palm_tree", palm(straight(6, 3), fronds))
    feature("leaning_palm_tree", palm({"type": "minecraft:forking_trunk_placer", "base_height": 6, "height_rand_a": 2, "height_rand_b": 1}, fronds))
    feature("palm_trees", one_of(mod("palm_tree"), (0.4, mod("leaning_palm_tree"))))
    roots = [{"type": "bigfatmod:buttress", "root": {"id": mod("rubberwood_wood"), "properties": {"axis": "y"}}}]
    vines = [{"type": "minecraft:leave_vine", "probability": 0.12}]
    feature("rubberwood_tree", tree(mod("rubberwood_leaves"), mod("rubberwood_log"), straight(9, 4), ball(3, 2.2), roots))
    feature("tall_rubberwood_tree", tree(mod("rubberwood_leaves"), mod("rubberwood_log"), straight(16, 8), ball(between(3, 4), 2.6), [*roots, *vines]))
    feature("rubberwood_trees", one_of(mod("tall_rubberwood_tree"), (0.3, mod("rubberwood_tree")), (0.25, "minecraft:jungle_bush")))
    feature("juniper_tree", tree(mod("juniper_leaves"), "minecraft:oak_log", {"type": "minecraft:bending_trunk_placer", "base_height": 3, "bend_length": between(1, 2), "height_rand_a": 2, "height_rand_b": 0, "min_height_for_leaves": 3}, {**ball(2, 1.9), "offset": 1}))
    feature("bottletree", tree("minecraft:acacia_leaves", "minecraft:acacia_log", {"type": "bigfatmod:bottle_trunk_placer", "base_height": 7, "height_rand_a": 3, "height_rand_b": 0}, ball(2, 1.4)))
    feature("giant_fern", simple(mod("giant_fern")))
    feature("lotus", simple(mod("lotus")))
    feature("dune_grass", simple(mix(("minecraft:short_dry_grass", 3), ("minecraft:tall_dry_grass", 2), ("minecraft:dead_bush", 1))))
    feature("steam_vent", {"type": "minecraft:simple_block", "to_place": {"id": mod("steam_vent")}})
    hot_floor = mix((mod("hot_spring_stone"), 2), ("minecraft:light_blue_terracotta", 1), ("minecraft:calcite", 2))
    feature("mineral_pool", {"type": "bigfatmod:pool", "radius": between(3, 8), "depth": 3, "roughness": 3, "floor": hot_floor, "rim": mix(("minecraft:yellow_terracotta", 2), ("minecraft:orange_terracotta", 2), (mod("ochre_stone"), 3), ("minecraft:white_terracotta", 1))})
    feature("lava_pool", {"type": "bigfatmod:pool", "radius": between(3, 6), "depth": 2, "roughness": 3, "floor": mix(("minecraft:magma_block", 1)), "rim": mix((mod("cinder_rock"), 3), ("minecraft:magma_block", 1)), "fluid": {"id": "minecraft:lava"}})
    feature("mirror_pool", {"type": "bigfatmod:pool", "radius": between(4, 9), "depth": 1, "roughness": 1, "floor": mix((mod("salt_crust"), 1))})
    feature("spring_pool", {"type": "bigfatmod:pool", "radius": between(6, 9), "depth": 4, "roughness": 5, "floor": mix(("minecraft:sand", 3), ("minecraft:clay", 1)), "rim": mix(("minecraft:grass_block", 3), ("minecraft:smooth_sandstone", 1)), "content": mix(("minecraft:seagrass", 1)), "chance": 0.25})
    feature("spring_rocks", {"type": "minecraft:block_blob", "can_place_on": {"type": "minecraft:solid"}, "state": "minecraft:smooth_sandstone"})
    feature("cinder_spire", {"type": "minecraft:block_blob", "can_place_on": {"type": "minecraft:solid"}, "state": mod("cinder_rock")})

    feature("wisteria_tree", tree(
        mod("wisteria_leaves"), mod("wisteria_log"), crown(6, 2, between(2, 3)), ball(between(3, 4), 1.9),
        [{"type": "bigfatmod:hanging_strands", "block": mod("wisteria_strands"), "probability": 0.6, "max_length": 6}],
    ))
    giant = lambda *size: {"type": "bigfatmod:giant_cap", "height": between(*size[:2]), "radius": between(*size[2:]), "stem": {"id": mod("glowcap_stem")}, "cap": {"id": mod("glowcap_block")}}
    feature("giant_glowcap", giant(8, 15, 3, 5)), feature("small_glowcap", giant(3, 6, 2, 3)), feature("cave_glowcap", giant(3, 7, 1, 3))
    feature("glowcap_trees", one_of(mod("giant_glowcap"), (0.35, mod("small_glowcap"))))
    feature("glowcap", simple(mod("glowcap")))
    feature("pale_sprout", simple(mod("pale_sprout")))
    feature("glimmer_lily", simple(mod("glimmer_lily")))
    feature("root_pillar", {"type": "bigfatmod:root_pillar", "root": {"id": "minecraft:oak_wood", "properties": {"axis": "y"}}, "max_height": 14})
    hang = lambda name: {"feature": {"type": "minecraft:simple_block", "to_place": {"id": name}}, "placement": []}
    patch = lambda surface, ground, chance, plant, depth=1, reach=5: {
        "type": "minecraft:vegetation_patch", "depth": depth, "extra_bottom_block_chance": 0.0, "extra_edge_column_chance": 0.3, "ground_state": ground, "replaceable": "#minecraft:lush_ground_replaceable",
        "surface": surface, "vegetation_chance": chance, "vegetation_feature": plant, "vertical_range": reach, "xz_radius": between(3, 6),
    }
    growing = lambda *options: {"feature": simple(mix(*options)), "placement": []}
    feature("cellar_floor", patch("floor", mix(("minecraft:rooted_dirt", 3), ("minecraft:coarse_dirt", 2), ("minecraft:moss_block", 2)), 0.22, growing(("minecraft:brown_mushroom", 4), ("minecraft:red_mushroom", 2), ("minecraft:moss_carpet", 4), (mod("glowcap"), 2))))
    feature("cellar_roof", patch("ceiling", mix(("minecraft:rooted_dirt", 1)), 0.3, hang("minecraft:hanging_roots")))
    feature("cellar_clay", patch("floor", mix(("minecraft:clay", 1)), 0.0, growing(("minecraft:moss_carpet", 1)), 2))
    feature("lake_shore", patch("floor", mix(("minecraft:moss_block", 3), ("minecraft:clay", 1)), 0.3, growing((mod("glowcap"), 3), ("minecraft:moss_carpet", 3), ("minecraft:azalea", 1), ("minecraft:short_grass", 2))))
    stone_target = lambda *states: [{"state": state, "target": {"predicate_type": "minecraft:tag_match", "tag": f"minecraft:{rock}_ore_replaceables"}} for state in states for rock in ("stone", "deepslate", "height_specific")]
    feature("ore_rich_tin", {"type": "minecraft:ore", "discard_chance_on_air_exposure": 0.0, "size": 9, "targets": stone_target(mod("rich_tin_ore"))})
    feature("deep_lava_fall", {"type": "minecraft:spring_feature", "state": {"id": "minecraft:lava", "properties": {"level": "8", "source": "true"}}, "valid_blocks": [mod("cinder_rock"), "minecraft:smooth_basalt", "minecraft:magma_block", "minecraft:deepslate", "minecraft:stone"]})

    brick = lambda kind: mix((f"minecraft:stone_brick{kind}", 5), (f"minecraft:mossy_stone_brick{kind}", 3), (f"minecraft:cobblestone{'' if kind == 's' else kind}", 1))
    feature("stone_bridge", {"type": "bigfatmod:bridge", "land": mod("has_bridges"), "longest": 28, "stone": brick("s"), "slab": brick("_slab"), "rail": brick("_wall")})
    feature("lumen_tree", tree(
        mod("lumen_leaves"), mod("lumen_log"), {"type": "minecraft:bending_trunk_placer", "base_height": 8, "bend_length": between(2, 3), "height_rand_a": 5, "height_rand_b": 0, "min_height_for_leaves": 7}, ball(between(2, 3), 2.2),
        [{"type": "bigfatmod:hanging_strands", "block": mod("lumen_strands"), "probability": 0.35, "max_length": 7}],
    ))
    feature("lumen_plants", simple(mix((mod("lumen_grass"), 7), (mod("lumen_bulb"), 2))))
    feature("sky_shards", simple(mod("sky_shards")))
    crust = mix((mod("meteor_rock"), 16), ("minecraft:magma_block", 1))
    rock = mix((mod("meteor_rock"), 6), (mod("novium_ore"), 1), ("minecraft:magma_block", 1))
    heart = mix((mod("meteor_rock"), 1), (mod("novium_ore"), 2))
    crater = lambda low, high, rough: {"type": "bigfatmod:crater", "radius": between(low, high), "roughness": rough, "floor": crust, "rock": rock, "heart": heart}
    feature("meteorite", crater(4, 8, 6)), feature("field_crater", crater(8, 14, 9)), feature("small_crater", crater(3, 5, 4)), feature("great_meteorite", crater(13, 14, 20))
    feature("crystal", {"type": "bigfatmod:crystal", "length": between(7, 26), "radius": between(1, 3), "crystal": {"id": mod("sky_crystal")}})
    feature("small_crystal", {"type": "bigfatmod:crystal", "length": between(3, 7), "radius": 1, "crystal": {"id": mod("sky_crystal")}})
    feature("hull_scrap", {"type": "minecraft:block_blob", "can_place_on": {"type": "minecraft:solid"}, "state": mod("scorched_hull")})
    feature("burnt_spike", {"type": "bigfatmod:crystal", "length": between(3, 9), "radius": between(1, 2), "crystal": mix((mod("hull_plating"), 1), (mod("scorched_hull"), 12))})
    feature("hull_spike", {"type": "bigfatmod:crystal", "length": between(4, 12), "radius": between(1, 2), "crystal": mix((mod("hull_plating"), 12), (mod("scorched_hull"), 1))})

    pond = vanilla("worldgen/feature/lake_lava")
    # Without a rim block the pond keeps the soil around it.
    pond["barrier"], pond["fluid"]["id"] = {"id": "minecraft:air"}, "minecraft:water"
    feature("pond", pond)

    placed("ponds", mod("pond"), [rarity(3), SQUARE, height("WORLD_SURFACE_WG"), IN_BIOME])
    placed("ponds_rare", mod("pond"), [rarity(30), SQUARE, height("WORLD_SURFACE_WG"), IN_BIOME])
    placed("fields", mod("fields"), [])
    placed("orchard_trees", mod("orchard_trees"), [{"type": "bigfatmod:rows", "spacing": 7, "missing": 0.14, "crooked": 0.3}, DRY, height("OCEAN_FLOOR"), IN_BIOME, only_if(survives("minecraft:oak_sapling"))])
    placed("vale_trees", mod("vale_trees"), trees(sometimes((0, 3), (1, 2))))
    placed("bluebell_wood_trees", mod("bluebell_wood_trees"), trees(sometimes((6, 3), (7, 1))))
    placed("willow_trees", mod("willow_tree"), trees(sometimes((1, 2), (2, 2), (3, 1)), mod("willow_sapling")))
    placed("lone_oaks", "minecraft:fancy_oak_bees_002", trees(rarity(5)))
    placed("vale_hay", "minecraft:pile_hay", [rarity(14), SQUARE, DRY, height("OCEAN_FLOOR"), IN_BIOME])
    placed("downs_boulders", mod("boulder"), [rarity(7), SQUARE, height("MOTION_BLOCKING"), IN_BIOME])
    placed("bluebell_wood_rocks", "minecraft:forest_rock", [rarity(9), SQUARE, height("MOTION_BLOCKING"), IN_BIOME])

    placed("waterfalls", mod("waterfall"), [count(3), SQUARE, height("OCEAN_FLOOR_WG"), IN_BIOME])
    placed("waterfalls_rare", mod("waterfall"), [rarity(2), SQUARE, height("OCEAN_FLOOR_WG"), IN_BIOME])
    placed("boardwalks", mod("boardwalk"), [rarity(4), SQUARE, height("WORLD_SURFACE_WG"), IN_BIOME])
    placed("copperleaf_trees", mod("copperleaf_trees"), trees(sometimes((7, 3), (8, 1))))
    placed("larch_trees", mod("larch_trees"), trees(sometimes((8, 3), (10, 1)), mod("larch_sapling")))
    placed("bog_trees", mod("larch_tree"), trees(sometimes((0, 1), (1, 2)), mod("larch_sapling")))
    placed("hollow_trees", mod("hollow_trees"), trees(sometimes((6, 3), (8, 1)), "minecraft:spruce_sapling"))
    placed("crown_trees", mod("larch_tree"), trees(sometimes((0, 2), (1, 2), (3, 1)), mod("larch_sapling")))
    placed("hollow_mushrooms", mod("hollow_mushrooms"), [rarity(2), SQUARE, DRY, height("OCEAN_FLOOR"), IN_BIOME])
    placed("moor_boulders", mod("boulder"), [rarity(3), SQUARE, height("MOTION_BLOCKING"), IN_BIOME])
    placed("cranberries", mod("cranberries"), patches(9, 90, 6, 1))
    placed("heather_dense", mod("heather"), patches(12, 110, 8, 3))
    placed("heather_sparse", mod("heather"), patches([rarity(2)], 40, 6, 3))
    placed("leaf_litter", "minecraft:leaf_litter", patches(4, 48, 8, 2))
    placed("cloud_flowers", mod("cloud_flowers"), patches(9, 64, 8, 2))
    placed("ferns", "minecraft:taiga_grass", patches(8, 40))
    placed("large_ferns", "minecraft:large_fern", patches(2, 24))

    surface = [SQUARE, height("OCEAN_FLOOR"), IN_BIOME]
    placed("hoarfrost_trees", mod("hoarfrost_trees"), trees(sometimes((7, 3), (9, 1)), "minecraft:spruce_sapling"))
    placed("snowbound_trees", mod("snowbound_trees"), trees(sometimes((5, 3), (7, 1)), "minecraft:spruce_sapling"))
    placed("glade_trees", "minecraft:spruce", trees(sometimes((1, 2), (2, 1)), "minecraft:spruce_sapling"))
    placed("frostfern_dense", mod("frostfern"), patches(7, 60, 7, 2))
    placed("frostfern_sparse", mod("frostfern"), patches([rarity(2)], 30, 6, 2))
    placed("snow_heaps", mod("snow_heap"), [*patches(4, 70, 6, 2), only_if(survives("minecraft:snow"))])
    placed("tarns", mod("tarn"), [count(2), *surface])
    placed("glade_pools", mod("glade_pool"), [rarity(2), *surface])
    placed("tidepools", mod("tidepool"), [count(7), *surface])
    lying = lambda amount, name: [*amount, SQUARE, height("OCEAN_FLOOR"), IN_BIOME, count(14), around(5, 1), only_if(AIR), only_if(survives(mod(name)))]
    placed("pebbles", mod("pebbles"), lying([count(5)], "pebbles"))
    placed("starfish", mod("starfish"), lying([rarity(2)], "starfish"))
    placed("driftwood", mod("driftwood"), [rarity(3), SQUARE, DRY, height("OCEAN_FLOOR"), IN_BIOME])
    placed("sea_stacks", mod("sea_stack"), [rarity(3), SQUARE, height("OCEAN_FLOOR_WG"), IN_BIOME])
    placed("chalk_stacks", mod("chalk_stack"), [rarity(9), SQUARE, height("OCEAN_FLOOR_WG"), IN_BIOME])

    on_land = [SQUARE, DRY, height("OCEAN_FLOOR"), IN_BIOME]
    sandy = only_if(survives(mod("palm_sapling")))
    placed("palm_trees", mod("palm_trees"), [sometimes((1, 1), (2, 1)), *on_land, sandy])
    placed("rubberwood_trees", mod("rubberwood_trees"), trees(sometimes((9, 3), (11, 1))))
    placed("gorge_trees", mod("rubberwood_tree"), trees(sometimes((1, 2), (3, 1))))
    placed("delta_trees", mod("rubberwood_tree"), trees(sometimes((0, 1), (1, 1))))
    placed("juniper_trees", mod("juniper_tree"), [sometimes((3, 2), (5, 1)), *on_land])
    placed("ochre_trees", mod("juniper_tree"), [sometimes((0, 1), (1, 2)), *on_land])
    placed("bottletrees", mod("bottletree"), trees(sometimes((0, 3), (1, 2))))
    placed("giant_ferns", mod("giant_fern"), patches(7, 44, 7, 4))
    placed("giant_ferns_sparse", mod("giant_fern"), patches(2, 24, 7, 3))
    placed("lotus", mod("lotus"), [count(5), SQUARE, height("WORLD_SURFACE_WG"), IN_BIOME, count(12), around(7), only_if(AIR), only_if(survives(mod("lotus")))])
    placed("dune_grass", mod("dune_grass"), patches([rarity(3)], 12, 6, 2))
    placed("dry_grass", mod("dune_grass"), patches(2, 26, 7, 2))
    flat_ground = {"type": "minecraft:offset", "x": 0, "y": -1, "z": 0}
    placed("steam_vents", mod("steam_vent"), [count(2), *on_land, flat_ground])
    placed("mineral_pools", mod("mineral_pool"), [count(2), *surface])
    placed("lava_pools", mod("lava_pool"), [rarity(2), *surface])
    placed("mirror_pools", mod("mirror_pool"), [rarity(2), *surface])
    placed("spring_pools", mod("spring_pool"), [rarity(2), *surface])
    placed("spring_rocks", mod("spring_rocks"), [rarity(2), *on_land])
    placed("cinder_spires", mod("cinder_spire"), [rarity(3), *on_land])
    placed("wisteria_trees", mod("wisteria_tree"), trees(sometimes((2, 1), (3, 2)), mod("wisteria_sapling")))
    placed("glowcap_trees", mod("glowcap_trees"), [sometimes((5, 2), (7, 1)), *on_land])
    placed("glowcaps", mod("glowcap"), patches(4, 30, 7, 2))
    placed("stone_bridges", mod("stone_bridge"), [rarity(10), SQUARE, height("OCEAN_FLOOR"), IN_BIOME])
    placed("lumen_trees", mod("lumen_tree"), [sometimes((7, 2), (9, 1)), *on_land])
    placed("lumen_plants", mod("lumen_plants"), patches(9, 50, 7, 3))
    placed("lumen_plants_sparse", mod("lumen_plants"), patches([rarity(2)], 24, 6, 3))
    placed("crystals", mod("crystal"), [sometimes((0, 2), (1, 1)), *on_land])
    placed("small_crystals", mod("small_crystal"), [sometimes((0, 1), (1, 1)), *on_land])
    placed("sky_shards", mod("sky_shards"), patches(3, 24, 6, 3))
    placed("field_craters", mod("field_crater"), [rarity(5), *on_land])
    placed("small_craters", mod("small_crater"), [rarity(3), *on_land])
    placed("burnt_spikes", mod("burnt_spike"), [rarity(7), *on_land])
    placed("meteorites", mod("meteorite"), [rarity(260), *on_land])
    placed("great_meteorites", mod("great_meteorite"), [rarity(10), *on_land])
    placed("hull_scraps", mod("hull_scrap"), [rarity(3), *on_land])
    placed("hull_spikes", mod("hull_spike"), [rarity(7), *on_land])
    placed("isle_trees", "minecraft:fancy_oak_bees_0002_leaf_litter", trees(sometimes((0, 1), (1, 2), (2, 1))))

    def in_cave(amount, low, high, direction="down", steps=12):
        """Somewhere on the floor or under the roof of a cave."""
        solid = {"type": "minecraft:solid"} if direction == "down" else {"type": "minecraft:has_sturdy_face", "direction": "down"}
        return [count(amount), SQUARE, {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": high}}},
                {"type": "minecraft:environment_scan", "allowed_search_condition": AIR, "direction_of_search": direction, "max_steps": steps, "target_condition": solid},
                {"type": "minecraft:offset", "x": 0, "y": 1 if direction == "down" else -1, "z": 0}, IN_BIOME]

    placed("isle_vines", "minecraft:cave_vine", in_cave(60, 130, 215, "up", 24))
    placed("cellar_floor", mod("cellar_floor"), in_cave(60, 0, 100))
    placed("cellar_roof", mod("cellar_roof"), in_cave(60, 0, 100, "up"))
    placed("cellar_clay", mod("cellar_clay"), in_cave(6, 0, 100))
    placed("root_pillars", mod("root_pillar"), in_cave(40, 0, 100, "up"))
    placed("lake_shore", mod("lake_shore"), in_cave(40, -24, 30))
    placed("lake_vines", "minecraft:cave_vine", in_cave(70, -20, 30, "up", 32))
    on_lake = {"type": "minecraft:all_of", "predicates": [AIR, {"type": "minecraft:matching_fluids", "fluids": "minecraft:water", "offset": [0, -1, 0]}]}
    placed("glimmer_lilies", mod("glimmer_lily"), [count(5), SQUARE, {"type": "minecraft:height_range", "height": {"type": "minecraft:constant", "value": {"absolute": -20}}}, IN_BIOME, count(14), {"type": "minecraft:offset", "x": around(6)["x"], "y": 0, "z": around(6)["z"]}, only_if(on_lake)])
    placed("ore_rich_tin", mod("ore_rich_tin"), [count(26), SQUARE, {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 15}, "max_inclusive": {"absolute": 75}}}, IN_BIOME])
    placed("cave_vents", mod("steam_vent"), [*in_cave(40, -60, 30), {"type": "minecraft:offset", "x": 0, "y": -1, "z": 0}])
    placed("deep_lava_falls", mod("deep_lava_fall"), [count(30), SQUARE, {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": -50}, "max_inclusive": {"absolute": 10}}}, IN_BIOME])
    placed("pale_sprouts", mod("pale_sprout"), [*in_cave(30, -62, 0), count(8), around(4, 1), only_if(AIR), only_if(survives(mod("pale_sprout")))])
    placed("cave_glowcaps", mod("cave_glowcap"), in_cave(8, -24, 60))
    placed("jungle_grass", "minecraft:grass_jungle", patches(12, 32))

    def water(x, y, z):
        return {"type": "minecraft:matching_fluids", "fluids": "minecraft:water", "offset": [x, y, z]}

    bank = {"type": "minecraft:all_of", "predicates": [AIR, {"type": "minecraft:any_of", "predicates": [water(1, -1, 0), water(-1, -1, 0), water(0, -1, 1), water(0, -1, -1)]}]}
    shallow = {"type": "minecraft:all_of", "predicates": [water(0, 0, 0), {**AIR, "offset": [0, 1, 0]}]}
    for name, amount in (("reeds_dense", [count(5)]), ("reeds_sparse", [rarity(3)])):
        placed(name, mod("reeds"), [*amount, SQUARE, height("OCEAN_FLOOR"), IN_BIOME, count(30), around(5, 1), only_if({"type": "minecraft:any_of", "predicates": [bank, shallow]}), only_if(survives(mod("reeds")))])

    placed("bluebells", mod("bluebells"), patches(10, 110, 8, 2))
    placed("clover", mod("clover"), patches(2, 40, 6, 2))
    placed("orchard_flowers", mod("meadow_flowers"), patches(2, 24, 7, 2))
    placed("thatch_grass_dense", mod("thatch_grass"), patches(14, 64))
    placed("thatch_grass_sparse", mod("thatch_grass"), patches([rarity(3)], 32))
    placed("meadow_flowers_sparse", mod("meadow_flowers"), patches([rarity(3)], 20, 6, 2))
    placed("grass_light", "minecraft:grass", patches(5, 32))
    placed("grass_thick", "minecraft:grass", patches(9, 32))
    placed("willowmere_lilies", "minecraft:waterlily", [count(4), SQUARE, height("WORLD_SURFACE_WG"), IN_BIOME, count(10), around(7), only_if(AIR)])


# ---------------------------------------------------------------- the biomes

def spawn(name, weight, low, high=None):
    return {"type": mc(name), "count": low if high is None else {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high}, "weight": weight}


# One shared order for everything that grows. The game refuses biomes that disagree on the order.
GROWTH = (
    "fields orchard_trees vale_trees bluebell_wood_trees willow_trees lone_oaks vale_hay downs_boulders bluebell_wood_rocks reeds_dense reeds_sparse "
    "bluebells clover orchard_flowers thatch_grass_dense thatch_grass_sparse meadow_flowers_sparse grass_light grass_thick willowmere_lilies "
    "waterfalls waterfalls_rare boardwalks copperleaf_trees larch_trees bog_trees hollow_trees crown_trees hollow_mushrooms moor_boulders "
    "cranberries heather_dense heather_sparse leaf_litter cloud_flowers ferns large_ferns "
    "tarns glade_pools tidepools hoarfrost_trees snowbound_trees glade_trees frostfern_dense frostfern_sparse snow_heaps "
    "pebbles starfish driftwood sea_stacks chalk_stacks "
    "mineral_pools lava_pools mirror_pools spring_pools steam_vents spring_rocks cinder_spires palm_trees rubberwood_trees gorge_trees delta_trees juniper_trees ochre_trees bottletrees "
    "giant_ferns giant_ferns_sparse lotus dune_grass dry_grass jungle_grass "
    "wisteria_trees glowcap_trees glowcaps isle_trees isle_vines "
    "field_craters small_craters great_meteorites hull_scraps hull_spikes burnt_spikes lumen_trees lumen_plants lumen_plants_sparse crystals small_crystals sky_shards"
).split()


def biome(name, base, growth, creatures, temperature, downfall, sky, music=None, fog=None, fog_end=110.0, **effects):
    value = vanilla(f"worldgen/biome/{base}")
    spawns = value["attributes"]["minecraft:gameplay/natural_mob_spawns"]["argument"]["spawns_by_category"]
    spawns["creature"] = creatures
    spawns["monster"] = [m for m in spawns["monster"] if m["type"] not in ("minecraft:bogged", "minecraft:zombie_horse")]
    value["attributes"]["minecraft:visual/sky_color"] = sky
    if music:
        value["attributes"]["minecraft:audio/background_music"] = {"default": {"max_delay": 24000, "min_delay": 12000, "sound": f"minecraft:music.overworld.{music}"}}
    value["effects"] = {"water_color": "#3f86d8", **effects}
    value["temperature"], value["downfall"] = temperature, downfall
    if fog:
        value["attributes"] |= {"minecraft:visual/fog_color": fog, "minecraft:visual/fog_start_distance": 8.0, "minecraft:visual/fog_end_distance": fog_end}
    plants = value["features"][9]
    tail = plants[min((plants.index(p) for p in plants if "mushroom_normal" in p), default=len(plants)):]
    assert set(growth) <= set(GROWTH), growth
    value["features"][9] = ["minecraft:glow_lichen", *(mod(g) for g in GROWTH if g in growth), *tail]
    # Ponds take the place of the lava lakes on the surface.
    value["features"][1] = ["minecraft:lake_lava_underground", mod("ponds" if name in ("willowmere", "cranberry_bog") else "ponds_rare")]
    value["features"][3] = [f for f in value["features"][3] if "fossil" not in f]
    write(DATA / f"worldgen/biome/{name}.json", value)


def cave(name, growth, music="dripstone_caves", ores=(), **effects):
    """A biome that is only found underground. Its own things come in the step that the game keeps for caves."""
    value = vanilla("worldgen/biome/dripstone_caves")
    spawns = value["attributes"]["minecraft:gameplay/natural_mob_spawns"]["argument"]["spawns_by_category"]
    spawns["creature"] = []
    value["attributes"]["minecraft:audio/background_music"]["default"]["sound"] = f"minecraft:music.overworld.{music}"
    value["effects"] = {"water_color": "#3f76e4", **effects}
    value["features"][2] = [f for f in value["features"][2] if "dripstone" not in f]
    value["features"][6] = ["minecraft:ore_copper" if f == "minecraft:ore_copper_large" else f for f in value["features"][6]] + [mod(o) for o in ores]
    value["features"][7] = [mod(g) for g in growth]
    write(DATA / f"worldgen/biome/{name}.json", value)


def biomes():
    sheep, cow, pig, chicken = spawn("sheep", 12, 4), spawn("cow", 8, 4), spawn("pig", 10, 4), spawn("chicken", 10, 4)
    rabbit = spawn("rabbit", 6, 2, 3)
    biome("hedgerow_vale", "plains", ["fields", "vale_trees", "vale_hay", "reeds_sparse", "meadow_flowers_sparse", "grass_light"],
          [spawn("sheep", 16, 4), spawn("cow", 10, 4), chicken, spawn("horse", 4, 2, 4), rabbit], 0.75, 0.6, "#7fb2ff", "meadow",
          grass_color="#84b64f", foliage_color="#6ca03c")
    biome("old_orchard", "plains", ["orchard_trees", "reeds_sparse", "clover", "orchard_flowers", "grass_thick"],
          [spawn("pig", 14, 4), chicken, sheep, rabbit], 0.75, 0.7, "#82b4ff", "flower_forest", grass_color="#96bf56", foliage_color="#78ad42")
    biome("bluebell_wood", "birch_forest", ["bluebell_wood_trees", "bluebell_wood_rocks", "reeds_sparse", "bluebells", "grass_light"],
          [rabbit, spawn("fox", 6, 2, 3), spawn("wolf", 3, 2, 4), sheep, pig], 0.65, 0.8, "#7eaaff", "forest", grass_color="#6fb05a", foliage_color="#5c9e44")
    biome("willowmere", "swamp", ["willow_trees", "reeds_dense", "clover", "grass_light", "willowmere_lilies"],
          [spawn("frog", 12, 2, 5), sheep, cow, chicken, rabbit], 0.75, 0.9, "#86b4f5", "meadow",
          water_color="#4f9aa0", grass_color="#86ab58", foliage_color="#7ba04a")
    biome("thatch_downs", "plains", ["lone_oaks", "downs_boulders", "reeds_sparse", "thatch_grass_dense", "meadow_flowers_sparse", "grass_light"],
          [sheep, spawn("horse", 8, 2, 6), spawn("donkey", 2, 1, 3), cow, rabbit], 0.85, 0.35, "#8bbcff", "meadow", grass_color="#b9b45c", foliage_color="#a0a84a")

    goat, fox, wolf, deer = spawn("goat", 8, 1, 3), spawn("fox", 8, 2, 4), spawn("wolf", 6, 2, 4), rabbit
    biome("copperleaf_forest", "forest", ["copperleaf_trees", "reeds_sparse", "leaf_litter", "grass_light"],
          [sheep, pig, fox, rabbit], 0.45, 0.6, "#9db7e8", "forest", grass_color="#b59a45", foliage_color="#c47a2e", dry_foliage_color="#b4501e")
    biome("larch_slopes", "taiga", ["waterfalls_rare", "larch_trees", "moor_boulders", "heather_sparse", "leaf_litter", "grass_light"],
          [wolf, fox, sheep, rabbit], 0.4, 0.5, "#a0bbec", "old_growth_taiga", grass_color="#a9a04a", foliage_color="#b98f35", dry_foliage_color="#c99a3a")
    biome("cranberry_bog", "swamp", ["reeds_dense", "boardwalks", "bog_trees", "cranberries", "heather_sparse", "ferns"],
          [spawn("frog", 10, 2, 5), fox, rabbit], 0.45, 0.9, "#a7b4cf", "swamp",
          water_color="#4a3d2c", grass_color="#8f8240", foliage_color="#a5772f", dry_foliage_color="#8c5524")
    biome("smoky_hollow", "taiga", ["bluebell_wood_rocks", "hollow_trees", "hollow_mushrooms", "leaf_litter", "ferns", "large_ferns"],
          [wolf, fox, rabbit, pig], 0.4, 0.85, "#a9b3bd", "old_growth_taiga", fog="#b3b7b4",
          water_color="#4d6a6e", grass_color="#7d8a4a", foliage_color="#7f7c3c", dry_foliage_color="#96602c")
    biome("heather_moor", "meadow", ["moor_boulders", "heather_dense", "ferns", "grass_light"],
          [sheep, rabbit, spawn("horse", 3, 2, 4), goat], 0.4, 0.7, "#9ab4e0", "meadow", grass_color="#8d9a55", foliage_color="#7f8f48")
    biome("terrace_falls", "meadow", ["waterfalls", "crown_trees", "meadow_flowers_sparse", "ferns", "grass_light"],
          [goat, sheep, rabbit], 0.5, 0.8, "#83b0ff", "meadow", water_color="#3fa0d8", grass_color="#7cb45a", foliage_color="#68a048")
    biome("cloudrest_meadows", "meadow", ["clover", "lone_oaks", "cloud_flowers", "grass_thick"],
          [sheep, cow, rabbit, spawn("donkey", 2, 1, 2)], 0.5, 0.8, "#86b6ff", "meadow", grass_color="#83bb62", foliage_color="#70a74e")
    biome("greywall_peaks", "jagged_peaks", ["waterfalls_rare"], [goat], 0.2, 0.7, "#8fb4f4", "jagged_peaks")

    gull, hare = spawn("chicken", 6, 2, 3), spawn("rabbit", 10, 2, 3)
    biome("pebble_cove", "beach", ["reeds_sparse", "pebbles", "driftwood"], [rabbit], 0.45, 0.6, "#8fb0e6", None, water_color="#3d7fb0", grass_color="#9aa05a")
    biome("tidepool_shore", "beach", ["tidepools", "pebbles", "starfish", "driftwood"], [spawn("turtle", 5, 1, 3)], 0.7, 0.6, "#80b2ff", None, water_color="#3fa3c4", grass_color="#84b04f")
    biome("chalk_headland", "stony_shore", ["meadow_flowers_sparse", "clover", "lone_oaks", "grass_thick", "chalk_stacks"],
          [sheep, rabbit, gull], 0.65, 0.6, "#80b2ff", "meadow", water_color="#46a5cf", grass_color="#86b856", foliage_color="#6fa545")
    biome("sea_stack_coast", "stony_shore", ["moor_boulders", "heather_sparse", "ferns", "grass_light", "pebbles", "sea_stacks"],
          [sheep, goat, rabbit], 0.4, 0.8, "#98aed2", "meadow", water_color="#376f92", grass_color="#839a55", foliage_color="#758c48")
    biome("hoarfrost_wood", "snowy_taiga", ["hoarfrost_trees", "frostfern_sparse", "snow_heaps"], [fox, wolf, hare], -0.5, 0.5, "#b9cfee", "grove", fog="#d8e4ee",
          water_color="#4f7fb5", grass_color="#a9c4b4", foliage_color="#b6d0c8")
    biome("snowbound_pines", "snowy_taiga", ["moor_boulders", "snowbound_trees", "snow_heaps"], [wolf, fox, hare], -0.4, 0.6, "#9fbbe8", "old_growth_taiga",
          water_color="#4373ad", grass_color="#80a58c", foliage_color="#5f8f74")
    biome("stillwater_tarns", "snowy_plains", ["moor_boulders", "tarns", "frostfern_sparse"], [hare, goat, spawn("polar_bear", 1, 1, 2)], -0.3, 0.5, "#a6c3f2", "snowy_slopes",
          water_color="#3f78b8", grass_color="#93b3a0", foliage_color="#8aae9c")
    biome("frostfern_glade", "taiga", ["ferns", "large_ferns", "glade_pools", "glade_trees", "frostfern_dense", "grass_thick"], [fox, hare, spawn("frog", 4, 2, 3), sheep], 0.35, 0.8, "#93bdf2", "grove",
          water_color="#4fb0b8", grass_color="#6fb586", foliage_color="#5da578")

    camel, parrot, armadillo = spawn("camel", 4, 1, 2), spawn("parrot", 20, 1, 2), spawn("armadillo", 8, 2, 3)
    warm_chicken, desert_rabbit = spawn("chicken", 10, 4), spawn("rabbit", 8, 2, 3)
    biome("steam_vent_basin", "badlands", ["mineral_pools", "steam_vents", "dry_grass"], [armadillo, desert_rabbit], 1.2, 0.0, "#a8c4e8", None, fog="#d5dbd6", fog_end=170.0,
          water_color="#2fd0c2", grass_color="#b5a860", foliage_color="#a09a50")
    biome("cinder_ridge", "stony_peaks", ["lava_pools", "cinder_spires", "steam_vents"], [], 1.4, 0.0, "#9fa6b8", "badlands", fog="#a89f9c", fog_end=260.0, water_color="#4a7a80")
    biome("ochre_steps", "badlands", ["ochre_trees", "dry_grass"], [armadillo, desert_rabbit], 1.5, 0.0, "#8fc0ff", "badlands", water_color="#4a9ca8", grass_color="#b0a050", foliage_color="#9c9648")
    biome("juniper_scrub", "savanna", ["juniper_trees", "downs_boulders", "dry_grass", "grass_light"], [armadillo, sheep, desert_rabbit, spawn("horse", 3, 2, 4)], 1.3, 0.0, "#8abaff", "badlands",
          water_color="#4a9ca8", grass_color="#b3a455", foliage_color="#9c9a52")
    biome("dune_sea", "desert", ["dune_grass"], [desert_rabbit, camel], 2.0, 0.0, "#8ec1ff", "desert")
    biome("hidden_spring", "desert", ["spring_pools", "spring_rocks", "palm_trees", "reeds_sparse", "grass_thick"], [camel, desert_rabbit, spawn("frog", 6, 2, 3), parrot], 1.6, 0.0, "#7fbcff", "desert",
          water_color="#2fc4d6", grass_color="#8fc04a", foliage_color="#86b544")
    biome("saltglass_flats", "desert", ["mirror_pools"], [desert_rabbit], 1.8, 0.0, "#b4d4ff", "desert", water_color="#9fdcec")
    biome("bottletree_savanna", "savanna", ["downs_boulders", "bottletrees", "thatch_grass_dense", "dry_grass", "grass_light"], [armadillo, spawn("horse", 4, 2, 6), cow, sheep, spawn("llama", 3, 2, 4)], 1.8, 0.0, "#86baff", "desert",
          grass_color="#cdb24e", foliage_color="#a5a845")
    jungle = [parrot, warm_chicken, pig, spawn("ocelot", 4, 1, 3)]
    biome("rubberwood_jungle", "jungle", ["rubberwood_trees", "giant_ferns_sparse", "jungle_grass"], [*jungle, spawn("panda", 2, 1, 2)], 0.95, 0.9, "#7fae9e", "jungle", fog="#9fbfa4",
          water_color="#2f9a7a", grass_color="#4f9e3c", foliage_color="#3f8f30")
    biome("fern_gorge", "jungle", ["waterfalls_rare", "gorge_trees", "giant_ferns", "ferns", "large_ferns", "jungle_grass"], jungle, 0.95, 0.9, "#86b4d8", "jungle", water_color="#2f9f88", grass_color="#58a844", foliage_color="#469638")
    biome("mistfall_basin", "jungle", ["waterfalls", "gorge_trees", "giant_ferns_sparse", "orchard_flowers", "jungle_grass"], jungle, 0.95, 0.9, "#9fc4dc", "jungle", fog="#c4dad8", fog_end=230.0,
          water_color="#36b0a8", grass_color="#5cb04a", foliage_color="#4a9c3c")
    biome("lotus_delta", "mangrove_swamp", ["reeds_dense", "delta_trees", "giant_ferns_sparse", "lotus", "jungle_grass"], [spawn("frog", 12, 2, 5), *jungle], 0.9, 0.9, "#8cc0e4", "jungle",
          water_color="#3aa08c", grass_color="#6cb04a", foliage_color="#569c3c")

    biome("glowcap_hollow", "dark_forest", ["glowcap_trees", "glowcaps", "hollow_mushrooms", "ferns", "large_ferns"], [rabbit, fox, pig], 0.6, 0.9, "#5f7f96", "old_growth_taiga", fog="#5d7f8c", fog_end=130.0,
          water_color="#2f8fa0", grass_color="#4f8f6a", foliage_color="#3f7f5c")
    biome("wisteria_court", "flower_forest", ["glade_pools", "wisteria_trees", "clover", "orchard_flowers", "grass_light"], [sheep, rabbit], 0.7, 0.8, "#a9b4ff", "cherry_grove",
          water_color="#5f8fe0", grass_color="#8cc07a", foliage_color="#7cb069")
    biome("drifting_isles", "meadow", ["waterfalls", "isle_trees", "isle_vines", "cloud_flowers", "grass_thick"], [sheep, rabbit, goat], 0.5, 0.8, "#8fc4ff", "meadow",
          water_color="#4fc0e8", grass_color="#74c46a", foliage_color="#62b058")

    biome("starfall_crater", "badlands", ["great_meteorites", "small_craters", "small_crystals", "sky_shards"], [], 0.8, 0.1, "#8f86c8", None, fog="#9f93b8", fog_end=220.0, water_color="#6f8fe0", grass_color="#8c8a6a", foliage_color="#7f7f66")
    biome("meteor_fields", "badlands", ["field_craters", "small_craters", "dry_grass"], [], 1.1, 0.0, "#c08a86", None, fog="#b98f84", fog_end=230.0, water_color="#7a5f78", grass_color="#8f7f5c", foliage_color="#857654")
    biome("wreckfall_barrens", "badlands", ["hull_scraps", "hull_spikes", "burnt_spikes", "dry_grass"], [], 1.0, 0.0, "#9aa4b4", None, fog="#a3a8ae", fog_end=190.0, water_color="#56707c", grass_color="#85836a", foliage_color="#7b7a62")
    biome("lumen_thicket", "dark_forest", ["lumen_trees", "lumen_plants"], [], 0.9, 0.4, "#5f5fb8", None, fog="#4f4f9c", fog_end=170.0, water_color="#5f4fe0", grass_color="#4f86a8", foliage_color="#4a78a8")
    biome("crystal_shelf", "badlands", ["crystals", "small_crystals", "sky_shards", "lumen_plants_sparse"], [], 0.9, 0.2, "#6fa0c8", None, fog="#7fa9bf", fog_end=300.0, water_color="#3fd0e0", grass_color="#5f9a98", foliage_color="#568c8c")

    cave("root_cellars", ["cellar_clay", "cellar_floor", "cellar_roof", "root_pillars"], "lush_caves")
    cave("glimmer_lakes", ["lake_shore", "lake_vines", "glimmer_lilies", "cave_glowcaps"], "lush_caves", water_color="#2fb8c8")
    cave("tinstone_galleries", [], ores=["ore_rich_tin"])
    cave("boiler_deeps", ["deep_lava_falls", "cave_vents"], "deep_dark")
    cave("pale_hollows", ["pale_sprouts"], "deep_dark", water_color="#7fb88a")

    vale, orchard, wood, mere, downs = HEARTHLANDS
    copper, larch, bog, hollow = AMBERWOOD
    moor, terraces, cloudrest, greywall = HIGHCROWN
    cove, chalk, tidepool, stacks = COASTS
    hoarfrost, pines, tarns, glade = NORTHREACH
    vents, cinder, ochre, juniper = EMBERLANDS
    dunes, spring, salt, bottletrees = SUNSPAN
    rubber, gorge, basin, delta = GREENDEEP
    glowcaps, wisteria, isles, starfall = RARE_FINDS
    fields, barrens, thicket, shelf = SKYFALL
    snowy = (hoarfrost, pines, tarns)
    groups = {
        "is_overworld": (*BIOMES, *CAVES), "is_forest": (wood, copper, larch, hollow, hoarfrost, pines), "is_beach": (cove, tidepool), "is_taiga": (pines,), "is_jungle": GREENDEEP, "is_savanna": (bottletrees, juniper), "spawns_warm_variant_farm_animals": (*EMBERLANDS, *SUNSPAN, *GREENDEEP), "spawns_warm_variant_frogs": (*SUNSPAN, *GREENDEEP),
        "spawns_gold_rabbits": (*EMBERLANDS, *SUNSPAN), "has_structure/village_desert": (dunes, salt), "has_structure/desert_pyramid": (dunes,), "has_structure/village_savanna": (bottletrees,), "has_structure/jungle_temple": (rubber,),
        "has_structure/ruined_portal_desert": SUNSPAN, "has_structure/ruined_portal_jungle": GREENDEEP,
        "is_mountain": (moor, terraces, cloudrest, greywall, cinder, isles),
        "stronghold_biased_to": (vale, orchard, wood, downs, copper, larch, hollow, *HIGHCROWN, chalk, *NORTHREACH, juniper, bottletrees, rubber), "spawns_cold_variant_farm_animals": (larch, moor, greywall, stacks, *NORTHREACH),
        "spawns_snow_foxes": snowy, "spawns_white_rabbits": snowy, "spawns_cold_variant_frogs": NORTHREACH, "has_structure/igloo": snowy, "has_structure/village_snowy": (tarns,),
        "allows_surface_slime_spawns": (mere, bog, delta), "water_on_map_outlines": (mere, bog, delta),
        "has_structure/mineshaft": (*BIOMES, *CAVES), "has_structure/trial_chambers": (*BIOMES, *CAVES),
        "has_structure/village_plains": (vale, orchard, downs, cloudrest), "has_structure/pillager_outpost": (downs, *HIGHCROWN, tarns), "has_structure/village_taiga": (copper,),
        "has_structure/ruined_portal_standard": (vale, orchard, downs), "has_structure/ruined_portal_swamp": (mere, bog), "has_structure/ruined_portal_mountain": HIGHCROWN,
        "has_structure/swamp_hut": (mere, bog), "has_structure/abandoned_camp_snowy_taiga": (hoarfrost, pines), "has_structure/abandoned_camp_forest": (wood, copper),
    }
    for name, members in groups.items():
        tag(f"worldgen/biome/{name}", *members)
    tag("worldgen/biome/has_structure/cottage", vale, orchard, wood, downs, copper, larch, namespace="bigfatmod")
    tag("worldgen/biome/has_bridges", *HEARTHLANDS, *AMBERWOOD, "minecraft:plains", "minecraft:forest", "minecraft:flower_forest", "minecraft:birch_forest", "minecraft:old_growth_birch_forest", "minecraft:dark_forest", namespace="bigfatmod")
    tag("worldgen/biome/has_structure/engine", barrens, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/wreck", barrens, namespace="bigfatmod")
    dry_land = [b for b in BIOMES if b not in (*COASTS, barrens, mere, bog, delta, gorge, basin, greywall, terraces, cinder, isles, starfall)]
    tag("worldgen/biome/has_structure/lone_wreck", *dry_land, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/standing_stones", moor, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/lighthouse", *COASTS, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/workshop", *EMBERLANDS, *HIGHCROWN, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/hot_spring_bath", vents, *NORTHREACH, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/windmill", downs, moor, namespace="bigfatmod")


# ---------------------------------------------------------------- the cottage

def place(name, spacing, separation, salt, pool=None):
    """Lets the game put a building on the ground of the biomes in its tag."""
    write(DATA / f"worldgen/template_pool/{name}.json", {
        "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": mod(f"{pool or name}/{pool or name}"), "processors": {"processors": []}, "projection": "rigid"}}],
    })
    write(DATA / f"worldgen/structure/{name}.json", {
        "type": "minecraft:jigsaw", "biomes": f"#bigfatmod:has_structure/{name}", "max_distance_from_center": 80, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1, "spawn_overrides": {}, "start_height": {"absolute": 0}, "start_pool": mod(name), "step": "surface_structures",
        "terrain_adaptation": "beard_thin", "use_expansion_hack": False,
    })
    write(DATA / f"worldgen/structure_set/{'cottages' if name == 'cottage' else name}.json", {
        "placement": {"type": "minecraft:random_spread", "salt": salt, "spacing": spacing, "separation": separation}, "structures": [{"structure": mod(name), "weight": 1}],
    })


def buildings():
    write_cottage(DATA / "structure/cottage/cottage.nbt")
    write_structure(DATA / "structure/standing_stones/standing_stones.nbt", *standing_stones())
    write_structure(DATA / "structure/windmill/windmill.nbt", *windmill())
    write_structure(DATA / "structure/lighthouse/lighthouse.nbt", *lighthouse())
    write_structure(DATA / "structure/workshop/workshop.nbt", *workshop())
    write_structure(DATA / "structure/hot_spring_bath/hot_spring_bath.nbt", *hot_spring_bath())
    place("workshop", 20, 7, 173205080), place("hot_spring_bath", 18, 6, 223606797)
    write_structure(DATA / "structure/wreck/wreck.nbt", *wreck())
    write_structure(DATA / "structure/engine/engine.nbt", *engine())
    place("engine", 4, 2, 300000007)
    place("wreck", 9, 4, 264575131), place("lone_wreck", 46, 16, 282842712, "wreck")
    place("lighthouse", 14, 5, 141421356)
    place("cottage", 20, 7, 271828183), place("standing_stones", 18, 6, 314159265), place("windmill", 24, 8, 161803398)

    def item_entry(name, weight, low, high):
        return {"type": "minecraft:item", "name": name, "weight": weight, "modifier": {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}}

    write(DATA / "loot_table/chests/cottage.json", {"type": "minecraft:chest", "random_sequence": mod("chests/cottage"), "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [
            item_entry("minecraft:bread", 10, 1, 4), item_entry("minecraft:apple", 8, 1, 5), item_entry(mod("pear"), 8, 1, 5), item_entry(mod("plum"), 8, 1, 5),
            item_entry("minecraft:honey_bottle", 4, 1, 2), item_entry("minecraft:string", 5, 1, 4), item_entry("minecraft:candle", 5, 1, 3), item_entry("minecraft:iron_ingot", 3, 1, 3),
            item_entry("minecraft:emerald", 2, 1, 2),
        ]},
        {"rolls": 1, "entries": [item_entry(mod(f"{t}_sapling"), 1, 1, 2) for t in (*WOODS, *FRUITS)]},
    ]})
    write(DATA / "loot_table/chests/windmill.json", {"type": "minecraft:chest", "random_sequence": mod("chests/windmill"), "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8}, "entries": [
            item_entry("minecraft:wheat", 12, 3, 9), item_entry("minecraft:bread", 8, 1, 4), item_entry("minecraft:wheat_seeds", 8, 2, 8), item_entry("minecraft:string", 6, 2, 5),
            item_entry("minecraft:white_wool", 5, 1, 4), item_entry("minecraft:iron_ingot", 6, 1, 4), item_entry("minecraft:copper_ingot", 6, 2, 6), item_entry("minecraft:lead", 3, 1, 2),
        ]},
    ]})


def sea_chest():
    count_of = lambda low, high: {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}
    write(DATA / "loot_table/chests/workshop.json", {"type": "minecraft:chest", "random_sequence": mod("chests/workshop"), "pools": [{
        "rolls": {"type": "minecraft:uniform", "min": 5, "max": 9},
        "entries": [{"type": "minecraft:item", "name": f"minecraft:{n}", "weight": w, "modifier": count_of(a, b)} for n, w, a, b in (
            ("iron_ingot", 12, 1, 5), ("copper_ingot", 12, 3, 9), ("coal", 10, 2, 8), ("redstone", 8, 2, 8), ("iron_nugget", 8, 4, 14), ("bucket", 3, 1, 1), ("iron_chain", 5, 1, 4), ("gold_ingot", 3, 1, 3), ("smooth_stone", 5, 2, 6),
        )],
    }]})

    write(DATA / "loot_table/chests/wreck.json", {"type": "minecraft:chest", "random_sequence": mod("chests/wreck"), "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": mod("strange_circuit"), "modifier": count_of(1, 3)}]},
        {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [{"type": "minecraft:item", "name": n, "weight": w, "modifier": count_of(a, b)} for n, w, a, b in (
            (mod("raw_novium"), 10, 1, 4), (mod("novium_ingot"), 4, 1, 2), (mod("hull_plating"), 10, 2, 7), (mod("sky_shards"), 6, 1, 4), ("minecraft:redstone", 8, 3, 9), ("minecraft:glowstone_dust", 8, 2, 7),
            ("minecraft:iron_ingot", 8, 2, 6), ("minecraft:gold_ingot", 5, 1, 4), ("minecraft:ender_pearl", 3, 1, 2), ("minecraft:diamond", 1, 1, 2),
        )]},
    ]})

    chest = vanilla("loot_table/chests/shipwreck_map")
    chest["random_sequence"] = mod("chests/lighthouse")
    write(DATA / "loot_table/chests/lighthouse.json", chest)


def check_models():
    """Stops when a model points at a picture or model that does not exist."""
    for file in ASSETS.rglob("*.json"):
        for name in re.findall(r'"bigfatmod:((?:block|item)/[a-z_0-9]+)"', file.read_text()):
            if not (ASSETS / f"models/{name}.json").exists() and not (ASSETS / f"textures/{name}.png").exists():
                sys.exit(f"{file} needs {name}")
    for file in (ASSETS / "blockstates").glob("*.json"):
        for name in re.findall(r'"bigfatmod:(block/[a-z_0-9]+)"', file.read_text()):
            assert (ASSETS / f"models/{name}.json").exists(), (file, name)


for folder in (ASSETS / "blockstates", ASSETS / "items", ASSETS / "models", ROOT / "data"):
    shutil.rmtree(folder, ignore_errors=True)
copy_wood(), copy_stone(), models(), language(), drop_tables(), recipes(), tags(), land_shape(), features(), biomes(), buildings(), sea_chest(), check_models()
print(sum(1 for _ in ROOT.rglob("*.json")), "files")
