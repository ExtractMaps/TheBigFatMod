"""Writes every model, recipe, drop and world generation file of the world part.

Run from the worldgen folder: python3 tools/data.py <vanilla data folder> <vanilla assets folder>
Both are the "minecraft" folders from inside the game's own jar. The sets of wood follow the game's poplar set file by file.
"""
import json
import re
import shutil
import sys
from pathlib import Path

from cottage import write_cottage, write_structure
from places import lighthouse, standing_stones, windmill

VANILLA_DATA, VANILLA_ASSETS = Path(sys.argv[1]), Path(sys.argv[2])
ROOT = Path("src/main/resources")
ASSETS, DATA = ROOT / "assets/bigfatmod", ROOT / "data/bigfatmod"
WOODS = ("willow", "maple", "larch")
LEAVES = {"willow_leaves": 0x9DB858, "red_maple_leaves": 0xD0432B, "orange_maple_leaves": 0xEE8A2C, "larch_leaves": 0xE3B23A, "hoarfrost_leaves": 0xE4F1F7}
STONES = ("chalk",)
# Small things that lie on the ground in any direction.
DETAILS = ("pebbles", "starfish")
FOLIAGE = 0x48B518 - 0x1000000
FRUITS = ("apple", "pear", "plum")
HEARTHLANDS = ("hedgerow_vale", "old_orchard", "bluebell_wood", "willowmere", "thatch_downs")
AMBERWOOD = ("copperleaf_forest", "larch_slopes", "cranberry_bog", "smoky_hollow")
HIGHCROWN = ("heather_moor", "terrace_falls", "cloudrest_meadows", "greywall_peaks")
COASTS = ("pebble_cove", "chalk_headland", "tidepool_shore", "sea_stack_coast")
NORTHREACH = ("hoarfrost_wood", "snowbound_pines", "stillwater_tarns", "frostfern_glade")
BIOMES = (*HEARTHLANDS, *AMBERWOOD, *HIGHCROWN, *COASTS, *NORTHREACH)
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
        "block.bigfatmod.cranberries": "Cranberries",
    }
    blocks = [f"{w}_{p}" for w in WOODS for p in (
        "planks log wood sapling stairs slab fence fence_gate door trapdoor pressure_plate button sign hanging_sign shelf"
    ).split()]
    blocks += [f"stripped_{w}_{p}" for w in WOODS for p in ("log", "wood")]
    blocks += [*LEAVES, "willow_strands", "heather", "cranberry_mat", "frostfern", "driftwood", *DETAILS]
    blocks += [n for full, single in stone_shapes() for n in (full, *(f"{single}_{shape}" for shape in ("stairs", "slab", "wall")))]
    blocks += [f"{f}_{p}" for f in FRUITS for p in ("leaves", "sapling")]
    blocks += ["hedge", "flowering_hedge", "low_stone_wall", "bluebells", "clover", "reeds", "thatch_grass", "thatch", "thatch_stairs", "thatch_slab"]
    blocks += [f"potted_{p}" for p in (*(f"{t}_sapling" for t in (*WOODS, *FRUITS)), "bluebells", "heather", "frostfern")]
    for name in blocks:
        names[f"block.bigfatmod.{name}"] = name.replace("_", " ").title()
    for name in BIOMES:
        names[f"biome.bigfatmod.{name}"] = name.replace("_", " ").title()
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
    for name in ("low_stone_wall", "bluebells", "heather", "frostfern", "driftwood", *DETAILS, "thatch", "thatch_stairs", "hedge", "flowering_hedge", "apple_sapling", "pear_sapling", "plum_sapling"):
        loot(name, drops(mod(name)))
    for name in ("willow_strands", "thatch_grass"):
        loot(name, drops(mod(name), SHEARS if name == "willow_strands" else SURVIVES))
    loot("reeds", drops(mod("reeds"), {"type": "minecraft:all_of", "terms": [SURVIVES, when_block("reeds", half="lower")]}))
    for plant in ("apple_sapling", "pear_sapling", "plum_sapling", "bluebells", "heather", "frostfern"):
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
    for block, tree in {"willow_leaves": "willow", "red_maple_leaves": "maple", "orange_maple_leaves": "maple", "larch_leaves": "larch", "hoarfrost_leaves": "spruce", **{f"{f}_leaves": f for f in FRUITS}}.items():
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
    recipe("cobblestone_from_pebbles", shaped(["##", "##"], mod("pebbles"), "minecraft:cobblestone"), mod("pebbles"), "building_blocks")
    recipe("sticks_from_driftwood", shapeless([mod("driftwood")], "minecraft:stick", 6), mod("driftwood"))
    recipe("pink_dye_from_clover", shapeless([mod("clover")], "minecraft:pink_dye"), mod("clover"))


def tag(path, *names, namespace="minecraft"):
    write(ROOT / f"data/{namespace}/tags/{path}.json", {"values": [n if ":" in n else mod(n) for n in names]})


def tags():
    extra = {
        "leaves": [f"{f}_leaves" for f in FRUITS] + list(LEAVES),
        "saplings": [f"{f}_sapling" for f in FRUITS],
        "flower_pots": [f"potted_{f}_sapling" for f in FRUITS] + ["potted_bluebells", "potted_heather", "potted_frostfern"],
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
                "replaceable": ["thatch_grass"],
                "replaceable_by_trees": ["thatch_grass", "reeds"],
                "sword_efficient": ["hedge", "flowering_hedge", "willow_strands"],
                "mineable/pickaxe": [*members["mineable/pickaxe"], "low_stone_wall", "pebbles"],
                "mineable/hoe": ["hedge", "flowering_hedge", "thatch", "thatch_stairs", "thatch_slab"],
            }
            members["mineable/axe"] = [*members.get("mineable/axe", []), "driftwood"]
            members["blocks_motion_no_leaves"] += ["low_stone_wall", "hedge", "flowering_hedge", "thatch", "thatch_stairs", "thatch_slab", "driftwood"]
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
    write(DATA / "worldgen/density_function/overworld/rolling.json", {"type": "minecraft:cache", "input": height})
    terraced = mul(mul(mild, inland), curve("minecraft:overworld/erosion", (-0.36, 1.0), (-0.28, 0.0)))
    write(DATA / "worldgen/density_function/overworld/offset.json", {
        "type": "minecraft:cache", "input": add(mod("overworld/rolling"), mul(terraced, add(stairs(), mul(-1.0, mod("overworld/rolling"))))),
    })
    for name in ("depth", "preliminary_surface_level"):
        text = (VANILLA_DATA / f"worldgen/density_function/overworld/{name}.json").read_text()
        write(overworld / f"{name}.json", json.loads(text.replace("minecraft:overworld/offset", "bigfatmod:overworld/offset")))

    settings = vanilla("worldgen/noise_settings/overworld")
    settings["material_rule"] = "bigfatmod:overworld"
    for target in settings["spawn_target"]:
        target["minecraft:overworld/temperature"] = [-0.15, 0.2]
    write(ROOT / "data/minecraft/worldgen/noise_settings/overworld.json", settings)
    write(DATA / "worldgen/material_rule/overworld.json", ground())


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

    swamp = "minecraft:surface_swamp"
    patches = when({"type": "minecraft:above_preliminary_surface"}, when(
        "minecraft:on_floor",
        when(biome("willowmere"), when(above(62), when({"type": "minecraft:not", "invert": above(63)}, when(noise(0.0, name=swamp), block("water"))))),
        when(biome("cranberry_bog"), when(above(62), when(below(63), when(noise(-0.12, name=swamp), block("water"))))),
        when("minecraft:not_underwater",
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
            when(biome("sea_stack_coast"), when(STEEP, block("stone")), when(below(64), block("gravel")), when(noise(0.5), block("stone"))),
            when(biome("chalk_headland"), when(STEEP, own("chalk")), when(below(64), own("chalk"))),
            when(biome("terrace_falls"), when(STEEP, block("stone")), when(noise(0.6), block("moss_block"))),
        ),
    ), when(
        "minecraft:under_floor",
        when(biome("pebble_cove"), when(below(68), when(noise(0.35), block("sand")), when(noise(-1.0e9, -0.6), block("stone")), block("gravel"))),
        when(biome("tidepool_shore"), when(below(67),
             when("minecraft:on_floor", when(above(62), when(below(63), when(noise(0.1, name=swamp), block("water"))))),
             when(noise(0.3), block("sand")), when(noise(-1.0e9, -0.45), block("tuff")), block("stone"))),
        when(biome("sea_stack_coast"), when(STEEP, block("stone"))),
        when(biome("chalk_headland"), when(STEEP, own("chalk"))),
        when(biome("heather_moor", "terrace_falls", "cloudrest_meadows"), when(STEEP, block("stone"))),
        when(biome("greywall_peaks"),
             when("minecraft:on_floor", when({"type": "minecraft:not", "invert": STEEP}, when(above(178), when(noise(-0.35), block("snow_block"))))),
             when(noise(0.35), block("andesite")), when(noise(-1.0e9, -0.5), block("calcite")), block("stone")),
    ))
    # The whole headland is chalk, so every cliff is white from top to bottom.
    chalk = when(biome("chalk_headland"), when(above(36), when({"type": "minecraft:not", "invert": "minecraft:under_floor"}, own("chalk"))))
    return {"type": "minecraft:sequence", "sequence": [patches, chalk, "minecraft:overworld"]}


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
    "pebbles starfish driftwood sea_stacks chalk_stacks"
).split()


def biome(name, base, growth, creatures, temperature, downfall, sky, music=None, fog=None, **effects):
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
        value["attributes"] |= {"minecraft:visual/fog_color": fog, "minecraft:visual/fog_start_distance": 8.0, "minecraft:visual/fog_end_distance": 110.0}
    plants = value["features"][9]
    tail = plants[min((plants.index(p) for p in plants if "mushroom_normal" in p), default=len(plants)):]
    assert set(growth) <= set(GROWTH), growth
    value["features"][9] = ["minecraft:glow_lichen", *(mod(g) for g in GROWTH if g in growth), *tail]
    # Ponds take the place of the lava lakes on the surface.
    value["features"][1] = ["minecraft:lake_lava_underground", mod("ponds" if name in ("willowmere", "cranberry_bog") else "ponds_rare")]
    value["features"][3] = [f for f in value["features"][3] if "fossil" not in f]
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

    vale, orchard, wood, mere, downs = HEARTHLANDS
    copper, larch, bog, hollow = AMBERWOOD
    moor, terraces, cloudrest, greywall = HIGHCROWN
    cove, chalk, tidepool, stacks = COASTS
    hoarfrost, pines, tarns, glade = NORTHREACH
    snowy = (hoarfrost, pines, tarns)
    groups = {
        "is_overworld": BIOMES, "is_forest": (wood, copper, larch, hollow, hoarfrost, pines), "is_beach": (cove, tidepool), "is_taiga": (pines,), "is_mountain": (moor, terraces, cloudrest, greywall),
        "stronghold_biased_to": (vale, orchard, wood, downs, copper, larch, hollow, *HIGHCROWN, chalk, *NORTHREACH), "spawns_cold_variant_farm_animals": (larch, moor, greywall, stacks, *NORTHREACH),
        "spawns_snow_foxes": snowy, "spawns_white_rabbits": snowy, "spawns_cold_variant_frogs": NORTHREACH, "has_structure/igloo": snowy, "has_structure/village_snowy": (tarns,),
        "allows_surface_slime_spawns": (mere, bog), "water_on_map_outlines": (mere, bog),
        "has_structure/mineshaft": BIOMES, "has_structure/trial_chambers": BIOMES,
        "has_structure/village_plains": (vale, orchard, downs, cloudrest), "has_structure/pillager_outpost": (downs, *HIGHCROWN, tarns), "has_structure/village_taiga": (copper,),
        "has_structure/ruined_portal_standard": (vale, orchard, downs), "has_structure/ruined_portal_swamp": (mere, bog), "has_structure/ruined_portal_mountain": HIGHCROWN,
        "has_structure/swamp_hut": (mere, bog), "has_structure/abandoned_camp_snowy_taiga": (hoarfrost, pines), "has_structure/abandoned_camp_forest": (wood, copper),
    }
    for name, members in groups.items():
        tag(f"worldgen/biome/{name}", *members)
    tag("worldgen/biome/has_structure/cottage", vale, orchard, wood, downs, copper, larch, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/standing_stones", moor, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/lighthouse", *COASTS, namespace="bigfatmod")
    tag("worldgen/biome/has_structure/windmill", downs, moor, namespace="bigfatmod")


# ---------------------------------------------------------------- the cottage

def place(name, spacing, separation, salt):
    """Lets the game put a building on the ground of the biomes in its tag."""
    write(DATA / f"worldgen/template_pool/{name}.json", {
        "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": mod(f"{name}/{name}"), "processors": {"processors": []}, "projection": "rigid"}}],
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
