"""Writes the models, recipes, loot tables, tags, texts and Progression steps of the mod.

Only what belongs to tin ore is written by hand.

Run from the repository root: python3 tools/resources.py
"""
import json
import sys
from pathlib import Path

import logistics
import network
import spacecraft

R = Path("src/main/resources")
A = R / "assets/bigfatmod"
D = R / "data/bigfatmod"
M = "bigfatmod:"
DIRS = ["down", "up", "north", "south", "west", "east"]
LANG = {}
TAGS = {}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def tag(path, *values, ns="c"):
    """Adds to a tag."""
    TAGS.setdefault(f"data/{ns}/tags/{path}.json", []).extend(values)


# ---- models

def box(a, b, tex, end=None, cull=False, turn=None, skip=()):
    """A box whose textures continue across its faces. turn is (axis, degrees) around the middle of the block."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    uv = {
        "down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1],
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
        "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
    }
    edge = {"down": y0 == 0, "up": y1 == 16, "north": z0 == 0, "south": z1 == 16, "west": x0 == 0, "east": x1 == 16}
    faces = {}
    for d in DIRS:
        if d in skip:
            continue
        u0, v0, u1, v1 = uv[d]
        # Parts that reach outside the block borrow the texture from inside it.
        du, dv = (-u0 if u0 < 0 else min(0, 16 - u1)), (-v0 if v0 < 0 else min(0, 16 - v1))
        face = {"uv": [max(0, u0 + du), max(0, v0 + dv), min(16, u1 + du), min(16, v1 + dv)], "texture": "#" + ((end or tex) if d in ("up", "down") else tex)}
        if cull and edge[d]:
            face["cullface"] = d
        faces[d] = face
    element = {"from": list(a), "to": list(b), "faces": faces}
    if turn:
        element["rotation"] = {"origin": [8, 8, 8], "axis": turn[0], "angle": turn[1]}
    return element


def model(name, textures, elements, display=None):
    textures = {k: v if ":" in v else M + "block/" + v for k, v in textures.items()}
    textures.setdefault("particle", next(iter(textures.values())))
    data = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        data["display"] = display
    write(A / f"models/block/{name}.json", data)


def blockstate(name, variants):
    write(A / f"blockstates/{name}.json", {"variants": variants})


def variant(name, **turn):
    return {"model": M + "block/" + name, **turn}


def axis_variants(name, horizontal=False):
    """For models made upright."""
    variants = {"axis=x": variant(name, x=90, y=90), "axis=y": variant(name), "axis=z": variant(name, x=90)}
    return {k: v for k, v in variants.items() if not (horizontal and k == "axis=y")}


def item_from_block(name, *models):
    parts = [{"type": "minecraft:model", "model": M + "block/" + m} for m in models or [name]]
    write(A / f"items/{name}.json", {"model": parts[0] if len(parts) == 1 else {"type": "minecraft:composite", "models": parts}})


def flat_item(name, title=None):
    write(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + name}})
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": M + "item/" + name}})
    LANG[f"item.bigfatmod.{name}"] = title or name.replace("_", " ").title()


# ---- data

def block_data(name, title=None, keeps=None):
    """keeps: a component that a mined block takes with it."""
    title = title or name.replace("_", " ").title()
    entry = {"type": "minecraft:item", "name": M + name}
    if keeps:
        entry["modifier"] = [{"type": "minecraft:copy_components", "source": "block_entity", "include": [keeps]}]
    LANG[f"block.bigfatmod.{name}"] = title
    write(D / f"loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}],
        "random_sequence": f"{M}blocks/{name}",
    })
    tag("block/mineable/pickaxe", M + name, ns="minecraft")


def ident(name):
    return name if ":" in name else M + name


def result(name, count=1):
    return {"id": ident(name), **({"count": count} if count > 1 else {})}


def recipe(name, data, unlock):
    write(D / f"recipe/{name}.json", data)
    write(D / f"advancement/recipes/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlock}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": M + name}},
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [M + name]},
    })


def shaped(name, pattern, key, unlock, count=1):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": result(name, count)}, unlock)


def shapeless(name, ingredients, unlock, count=1, out=None):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients, "result": result(out or name, count)}, unlock)


def step(name, parent, title, how, tip, items=None, icon=None, frame=None, tab="power", any_of=None, trigger=None):
    """One step of a Progression tab. All of its items are needed, or one of any_of."""
    key = f"advancements.bigfatmod.{tab}.{name}"
    needed = {"any": [M + i for i in any_of]} if any_of else {i: M + i for i in items or [name]}
    criteria = {i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": what}]}} for i, what in needed.items()}
    if trigger:
        # The game itself never does this. The mod gives the step.
        criteria = {trigger: {"trigger": "minecraft:impossible"}}
    display = {
        "icon": {"id": M + (icon or (any_of or items or [name])[0])},
        "title": {"translate": key + ".title"},
        "description": {"translate": key + ".description", "extra": [{"text": "\n"}, {"translate": key + ".tip", "color": "gold"}]},
    }
    if frame:
        display["frame"] = frame
    write(D / f"advancement/{tab}/{name}.json", {"parent": f"{M}{tab}/{parent}", "criteria": criteria, "display": display})
    LANG[key + ".title"] = title
    LANG[key + ".description"] = how
    LANG[key + ".tip"] = tip


NORTH_FIRST = {"north": 0, "east": 90, "south": 180, "west": 270}
UP_FIRST = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def horizontal_variants(name):
    """For models made facing north."""
    return {f"facing={d}": variant(name, **({"y": y} if y else {})) for d, y in NORTH_FIRST.items()}


def all_variants(name):
    """For models made facing up."""
    return {f"facing={d}": variant(name, **turn) for d, turn in UP_FIRST.items()}


def cube(name, texture=None):
    write(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}block/{texture or name}"}})
    blockstate(name, {"": variant(name)})
    item_from_block(name)
    block_data(name)


def smelt(out, source, name, experience):
    for kind, time in (("smelting", 200), ("blasting", 100)):
        recipe(f"{name}_{kind}", {"type": f"minecraft:{kind}", "category": "misc", "group": out.split(":")[-1], "ingredient": source,
                                  "result": result(out), "experience": experience, "cookingtime": time}, source)


def work(kind, name, out, count=1, time=0, **ingredients):
    """A recipe of a machine. Every ingredient is name=(what, count) or name=what. With a count of 0 it is needed but not used up."""
    data = {"type": M + kind, "ingredients": []}
    for what in ingredients.values():
        what, n = what if isinstance(what, tuple) else (what, 1)
        data["ingredients"].append({"ingredient": what, **({"count": n} if n != 1 else {})})
    data["result"] = result(out, count)
    if time:
        data["time"] = time
    write(D / f"recipe/{kind}/{name}.json", data)


IRON, COPPER, REDSTONE = "#c:ingots/iron", "#c:ingots/copper", "minecraft:redstone"
FRAME, HULL, PIPE, MOTOR = M + "basic_frame", M + "machine_hull", M + "fluid_pipe", M + "motor"


def materials():
    LANG["block.bigfatmod.tin_ore"] = "Tin Ore"
    LANG["block.bigfatmod.deepslate_tin_ore"] = "Deepslate Tin Ore"
    ores = [M + "tin_ore", M + "deepslate_tin_ore"]
    tag("block/mineable/pickaxe", *ores, ns="minecraft")
    tag("block/needs_stone_tool", *ores, ns="minecraft")
    for kind in ("block", "item"):
        tag(f"{kind}/ores/tin", *ores)
        tag(f"{kind}/ores", "#c:ores/tin")
    tag("block/ores_in_ground/stone", ores[0])
    tag("block/ores_in_ground/deepslate", ores[1])

    for name in ("raw_tin tin_ingot bronze_ingot steel_ingot novium_ingot iron_plate copper_plate gold_plate bronze_plate steel_plate "
                 "raw_novium iron_dust copper_dust gold_dust tin_dust coal_dust novium_dust nexite_dust quartz_dust flour dough sap rubber grinding_wheel heating_coil motor").split():
        flat_item(name)
    kinds = {"raw_materials": ("raw_%s", "tin novium"), "ingots": ("%s_ingot", "tin bronze steel novium"), "plates": ("%s_plate", "iron copper gold bronze steel"),
             "dusts": ("%s_dust", "iron copper gold tin coal novium nexite quartz")}
    for kind, (pattern, metals) in kinds.items():
        for metal in metals.split():
            tag(f"item/{kind}/{metal}", M + pattern % metal)
            tag(f"item/{kind}", f"#c:{kind}/{metal}")
    tag("item/flours/wheat", M + "flour")

    smelt("tin_ingot", "#c:raw_materials/tin", "tin_ingot_from_raw", 0.7)
    smelt("tin_ingot", "#c:ores/tin", "tin_ingot_from_ore", 0.7)
    for metal, out in (("iron", "minecraft:iron_ingot"), ("copper", "minecraft:copper_ingot"), ("gold", "minecraft:gold_ingot"), ("tin", "tin_ingot")):
        smelt(out, f"#c:dusts/{metal}", f"{metal}_ingot_from_dust", 0.35)
        work("crushing", f"{metal}_dust", f"{metal}_dust", 2, a=f"#c:raw_materials/{metal}")
        # So that a silk touch pickaxe never costs anyone half of their metal.
        work("crushing", f"{metal}_dust_from_ore", f"{metal}_dust", 2, a=f"#c:ores/{metal}")
    work("crushing", "coal_dust", "coal_dust", a="minecraft:coal")
    work("crushing", "flour", "flour", a="minecraft:wheat")
    work("alloying", "bronze", "bronze_ingot", 4, a=(COPPER, 3), b="#c:ingots/tin")
    work("alloying", "bronze_from_dust", "bronze_ingot", 4, a=("#c:dusts/copper", 3), b="#c:dusts/tin")
    work("alloying", "steel", "steel_ingot", a=IRON, b=("#c:dusts/coal", 2))
    work("alloying", "steel_from_dust", "steel_ingot", a="#c:dusts/iron", b=("#c:dusts/coal", 2))

    for metal in ("iron", "copper", "gold", "bronze", "steel"):
        work("pressing", f"{metal}_plate", f"{metal}_plate", a=f"#c:ingots/{metal}")
    packed = {"coal": "coal_block", "redstone": "redstone_block", "lapis_lazuli": "lapis_block", "diamond": "diamond_block", "emerald": "emerald_block",
              "raw_iron": "raw_iron_block", "raw_copper": "raw_copper_block", "raw_gold": "raw_gold_block", "wheat": "hay_block", "slime_ball": "slime_block",
              "dried_kelp": "dried_kelp_block", "bone_meal": "bone_block", "iron_nugget": "iron_ingot", "gold_nugget": "gold_ingot"}
    for small, big in packed.items():
        work("pressing", big, "minecraft:" + big, a=("minecraft:" + small, 9))
    for small, big in {"snowball": "snow_block", "clay_ball": "clay", "honeycomb": "honeycomb_block", "glowstone_dust": "glowstone", "quartz": "quartz_block"}.items():
        work("pressing", big, "minecraft:" + big, a=("minecraft:" + small, 4))

    shapeless("dough", [M + "flour", M + "flour", "minecraft:sugar"], M + "flour", 3)
    for food, experience in (("dough", 0.2), ("flour", 0.35)):
        for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
            recipe(f"bread_from_{food}_{kind}", {"type": f"minecraft:{kind}", "category": "food", "ingredient": M + food, "result": result("minecraft:bread"),
                                                 "experience": experience, "cookingtime": time}, M + food)
    smelt("rubber", M + "sap", "rubber", 0.1)


def parts():
    shaped("grinding_wheel", ["IFI", "F F", "IFI"], {"I": IRON, "F": "minecraft:flint"}, "minecraft:flint")
    shaped("heating_coil", ["CCC", "III", "CCC"], {"C": COPPER, "I": IRON}, COPPER)
    shaped("motor", ["BCB", "CRC", "BCB"], {"B": "#c:plates/bronze", "C": "#c:plates/copper", "R": REDSTONE}, "#c:plates/bronze")
    for name in ("basic_frame", "hull_plating", "machine_hull"):
        cube(name)
        tag("block/conducts_power", M + name, ns="bigfatmod")
    shaped("basic_frame", ["ICI", "CRC", "ICI"], {"I": IRON, "C": COPPER, "R": REDSTONE}, REDSTONE)
    shaped("hull_plating", [" S ", "SNS", " S "], {"S": "#c:plates/steel", "N": "#c:ingots/novium"}, "#c:ingots/novium", 4)
    shaped("machine_hull", ["PSP", "SRS", "PSP"], {"P": M + "hull_plating", "S": "#c:plates/steel", "R": "minecraft:redstone_block"}, M + "hull_plating")


def device(name):
    for suffix in ("", "_on"):
        write(A / f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/orientable", "textures": {
            "front": f"{M}block/{name}_front{suffix}", "side": M + "block/machine_side", "top": M + "block/machine_end"}})
    blockstate(name, {f"{k},lit={lit}": v for lit, n in (("false", name), ("true", name + "_on")) for k, v in horizontal_variants(n).items()})
    # The moving front tells them apart better in the inventory.
    item_from_block(name, name + "_on")
    block_data(name)


def devices():
    for name in "fuel_generator steam_turbine crusher plate_press alloy_smelter electric_furnace charger etcher matter_compactor resonance_generator growth_accelerator laser_drill".split():
        device(name)
    shaped("fuel_generator", ["C", "F"], {"C": M + "heating_coil", "F": FRAME}, FRAME)
    shaped("steam_turbine", ["PMP", "BFB", "BBB"], {"P": PIPE, "M": MOTOR, "B": "#c:plates/bronze", "F": FRAME}, MOTOR)
    shaped("crusher", ["W", "F"], {"W": M + "grinding_wheel", "F": FRAME}, FRAME)
    shaped("plate_press", ["PFP", " I "], {"P": "minecraft:piston", "F": FRAME, "I": "minecraft:iron_block"}, FRAME)
    shaped("alloy_smelter", ["ICI", " F "], {"I": IRON, "C": M + "heating_coil", "F": FRAME}, FRAME)
    shaped("charger", ["IPI", " C ", "IPI"], {"I": IRON, "P": "#c:plates/copper", "C": M + "novium_crystal"}, M + "novium_crystal")
    shaped("etcher", ["PCP", " H "], {"C": M + "novium_crystal", "H": HULL, "P": "minecraft:sticky_piston"}, HULL)
    shaped("matter_compactor", ["P", "H", "N"], {"P": "minecraft:piston", "H": HULL, "N": M + "nexite_crystal"}, HULL)
    shaped("electric_furnace", [" U ", "UHU", " U "], {"U": "minecraft:furnace", "H": HULL}, HULL)

    shaped("resonance_generator", ["NPN", " H ", "N N"], {"N": M + "nexite_crystal", "P": M + "nexite_pearl", "H": HULL}, M + "nexite_pearl")
    shaped("growth_accelerator", ["INI", "GPG", "INI"], {"I": IRON, "N": M + "nexite_crystal", "G": "minecraft:glass", "P": "#c:plates/copper"}, M + "nexite_crystal")
    shaped("laser_drill", ["QMQ", " H ", " D "], {"Q": M + "quantum_chip", "M": MOTOR, "H": HULL, "D": "minecraft:diamond_block"}, M + "quantum_chip")
    tag("block/accelerated", *[f"{M}{wear}_seed_block" for wear in ("perfect", "fine", "worn")], "minecraft:budding_amethyst", "#minecraft:crops", "#minecraft:saplings",
        "minecraft:sugar_cane", "minecraft:cactus", "minecraft:bamboo", "minecraft:nether_wart", "minecraft:cocoa", "minecraft:sweet_berry_bush", "minecraft:kelp", ns="bigfatmod")
    solar_panel()
    meteor_compass()

    parts = {(False, False): "single", (True, False): "bottom", (True, True): "middle", (False, True): "top"}
    for kind in ("small", "large", "creative"):
        name = kind + "_battery"
        variants = {}
        for (up, down), part in parts.items():
            for charge in range(5):
                skin = f"{name}_{part}_{charge}"
                write(A / f"models/block/{skin}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": M + "block/machine_end", "side": f"{M}block/{skin}"}})
                variants[f"up={str(up).lower()},down={str(down).lower()},charge={charge}"] = variant(skin)
        blockstate(name, variants)
        item_from_block(name, f"{name}_single_{4 if kind == 'creative' else 2}")
        block_data(name, keeps=None if kind == "creative" else M + "power")
    shaped("small_battery", ["RPR", "PFP", "RPR"], {"R": REDSTONE, "P": "#c:plates/copper", "F": FRAME}, FRAME)
    shaped("large_battery", [" B ", "BHB", " B "], {"B": M + "small_battery", "H": HULL}, HULL)


def solar_panel():
    textures = {"side": "machine_side", "end": "machine_end", "cells": "solar_cells"}
    cells = box((0, 0, 0), (16, 5, 16), "side", "end", cull=True)
    cells["faces"]["up"]["texture"] = "#cells"
    edges = {"north": box((0, 5, 0), (16, 6, 1), "side"), "east": box((15, 5, 0), (16, 6, 16), "side"), "south": box((0, 5, 15), (16, 6, 16), "side"), "west": box((0, 5, 0), (1, 6, 16), "side")}
    model("solar_panel", textures, [cells])
    for side, edge in edges.items():
        model(f"solar_panel_{side}", textures, [edge])
    model("solar_panel_item", textures, [cells, *edges.values()])
    write(A / "blockstates/solar_panel.json", {"multipart": [
        {"apply": variant("solar_panel")}, *[{"when": {side: "false"}, "apply": variant(f"solar_panel_{side}")} for side in edges],
    ]})
    item_from_block("solar_panel", "solar_panel_item")
    block_data("solar_panel")
    shaped("solar_panel", ["GGG", "WHW"], {"G": "minecraft:glass", "W": M + "silicon_wafer", "H": HULL}, M + "silicon_wafer", 4)


def meteor_compass():
    """Vanilla turns the needle, towards the place that is saved as its lodestone."""
    for step in range(32):
        write(A / f"models/item/meteor_compass_{step:02}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}item/meteor_compass_{step:02}"}})
    # As in the vanilla compass, the first picture is half a turn on.
    entries = [{"model": {"type": "minecraft:model", "model": f"{M}item/meteor_compass_{(k + 16) % 32:02}"}, "threshold": max(0.0, k - 0.5)} for k in range(33)]
    write(A / "items/meteor_compass.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "scale": 32.0, "entries": entries}})
    LANG["item.bigfatmod.meteor_compass"] = "Meteor Compass"
    shaped("meteor_compass", ["PRP", " C ", "P P"], {"P": "#c:plates/iron", "R": REDSTONE, "C": "minecraft:compass"}, "#c:plates/iron")


def drops(name, *children):
    """What a block gives instead of itself: the first of these that fits."""
    write(D / f"loot_table/blocks/{name}.json", {
        "type": "minecraft:block", "pools": [{"entries": [{"type": "minecraft:alternatives", "children": list(children)}], "rolls": 1}], "random_sequence": f"{M}blocks/{name}",
    })


def crystals():
    silk = lambda name: {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": M + name}
    fortune = {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}
    survives = {"type": "minecraft:explosion_decay"}
    for name in "novium_crystal charged_crystal nexite_crystal nexite_pearl".split():
        flat_item(name)
    for kind in ("novium", "nexite"):
        tag(f"item/gems/{kind}", f"{M}{kind}_crystal")
        tag("item/gems", f"#c:gems/{kind}")
    for wear in ("perfect", "fine", "worn", "spent"):
        cube(f"{wear}_seed_block")
        LANG[f"block.bigfatmod.{wear}_seed_block"] = f"{wear.title()} Seed Block"
        tag("item/seed_blocks", f"{M}{wear}_seed_block", ns="bigfatmod")
    drops("perfect_seed_block", silk("perfect_seed_block"), {"type": "minecraft:item", "condition": {"type": "minecraft:survives_explosion"}, "name": M + "fine_seed_block"})
    for name, drop in (("small_novium_bud", None), ("medium_novium_bud", None), ("large_novium_bud", None), ("novium_cluster", 4)):
        write(A / f"models/block/{name}.json", {"parent": "minecraft:block/cross", "textures": {"cross": f"{M}block/{name}"}})
        blockstate(name, all_variants(name))
        LANG[f"block.bigfatmod.{name}"] = "Novium Crystals" if drop else name.replace("_", " ").title()
        tag("block/mineable/pickaxe", M + name, ns="minecraft")
        count = [{"type": "minecraft:set_count", "count": drop}, fortune] if drop else []
        drops(name, {"type": "minecraft:item", "modifier": [*count, survives], "name": M + ("novium_crystal" if drop else "novium_dust")})

    work("crushing", "novium_dust", "novium_dust", a=M + "novium_crystal")
    work("crushing", "nexite_dust", "nexite_dust", a=M + "nexite_crystal")
    work("crushing", "quartz_dust", "quartz_dust", a="minecraft:quartz")
    work("charging", "charged_crystal", "charged_crystal", time=60, a=M + "novium_crystal")
    work("water_mixing", "nexite_crystal", "nexite_crystal", 2, a=M + "charged_crystal", b=REDSTONE, c="minecraft:amethyst_shard")
    work("water_mixing", "worn_seed_block", "worn_seed_block", a=M + "charged_crystal", b=M + "spent_seed_block")
    work("water_mixing", "fine_seed_block", "fine_seed_block", a=M + "charged_crystal", b=M + "worn_seed_block")
    shaped("nexite_pearl", ["DCD", "CEC", "DCD"], {"D": "#c:dusts/nexite", "C": M + "nexite_crystal", "E": "minecraft:ender_pearl"}, M + "nexite_crystal")


def chips():
    flat_item("strange_circuit")
    for name in "silicon silicon_wafer sender_core receiver_core dense_matter singularity linked_singularity".split():
        flat_item(name)
    for kind, source in (("signal", "#c:plates/gold"), ("memory", M + "novium_crystal"), ("quantum", "#c:gems/diamond"), ("wafer", "#c:silicon")):
        plate = f"{kind}_template"
        flat_item(plate)
        tag("item/templates", M + plate, ns="bigfatmod")
        work("etching", plate + "_copy", plate, a=M + plate + "", b="#c:storage_blocks/steel", time=200)
        work("etching", plate + "_from_strange_circuit", plate, a=M + "strange_circuit", b="#c:storage_blocks/steel", time=200)
        if kind == "wafer":
            work("etching", "silicon_wafer", "silicon_wafer", a=(M + plate, 0), b=source)
            continue
        for part in ("circuit", "chip"):
            flat_item(f"{kind}_{part}")
        work("etching", f"{kind}_circuit", f"{kind}_circuit", a=(M + plate, 0), b=source)
        work("etching", f"{kind}_chip", f"{kind}_chip", a=f"{M}{kind}_circuit", b=REDSTONE, c=M + "silicon_wafer")
    tag("item/silicon", M + "silicon")
    for dust in ("novium", "quartz"):
        smelt("silicon", f"#c:dusts/{dust}", f"silicon_from_{dust}", 0.35)
    for name, metal in (("sender_core", "gold"), ("receiver_core", "copper")):
        shapeless(name, [M + "signal_chip", "#c:dusts/nexite", f"#c:plates/{metal}"], M + "signal_chip")
    work("charging", "linked_singularity", "linked_singularity", 2, 400, a=(M + "singularity", 2), b=M + "nexite_pearl")
    LANG["item.bigfatmod.linked_singularity.pair"] = "Pair %s"
    LANG["item.bigfatmod.linked_singularity.alone"] = "Has no partner"

    cube("steel_block")
    LANG["block.bigfatmod.steel_block"] = "Block of Steel"
    for kind in ("block", "item"):
        tag(f"{kind}/storage_blocks/steel", M + "steel_block")
        tag(f"{kind}/storage_blocks", "#c:storage_blocks/steel")
    tag("block/needs_stone_tool", M + "steel_block", ns="minecraft")
    shaped("steel_block", ["SSS", "SSS", "SSS"], {"S": "#c:ingots/steel"}, "#c:ingots/steel")
    shapeless("steel_ingot_from_block", ["#c:storage_blocks/steel"], "#c:storage_blocks/steel", 9, "steel_ingot")
    work("pressing", "steel_block", "steel_block", a=("#c:ingots/steel", 9))


# ---- meteorites and crashed spacecraft

WORLD_MOD = {"condition": "fabric:any_mods_loaded", "values": ["bigfatmod_world"]}
WITHOUT_WORLD_MOD = {"fabric:load_conditions": [{"condition": "fabric:not", "value": WORLD_MOD}]}
WITH_WORLD_MOD = R / "resourcepacks/with_world_mod"


def between(low, high):
    return {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high}


def mix(*choices):
    return {"type": "minecraft:weighted", "entries": [{"data": ident(name), "weight": weight} for name, weight in choices]}


def loot(name, low, high, weight=1):
    """A line of a chest. Without a name it stands for nothing."""
    if not name:
        return {"type": "minecraft:empty", "weight": weight}
    return {"type": "minecraft:item", "name": ident(name), "weight": weight, "modifier": {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}}


def fallen_things():
    for name in "novium_ore meteor_rock scorched_hull hull_light ash".split():
        cube(name)
    TAGS["data/minecraft/tags/block/mineable/pickaxe.json"].remove(M + "ash")
    tag("block/mineable/shovel", M + "ash", ns="minecraft")
    tag("block/needs_iron_tool", M + "novium_ore", ns="minecraft")
    for kind in ("block", "item"):
        tag(f"{kind}/ores/novium", M + "novium_ore")
        tag(f"{kind}/ores", "#c:ores/novium")
    drops("novium_ore", {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": M + "novium_ore"}, {
        "type": "minecraft:item", "name": M + "raw_novium",
        "modifier": [{"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"type": "minecraft:explosion_decay"}],
    })
    smelt("novium_ingot", "#c:raw_materials/novium", "novium_ingot_from_raw", 1.0)
    smelt("novium_ingot", "#c:ores/novium", "novium_ingot_from_ore", 1.0)

    crust = mix(("meteor_rock", 16), ("minecraft:magma_block", 1))
    rock = mix(("meteor_rock", 5), ("novium_ore", 3), ("minecraft:magma_block", 1))
    seeds = (("fine_seed_block", 2), ("worn_seed_block", 2), ("spent_seed_block", 2))
    heart = mix(("meteor_rock", 3), ("novium_ore", 5), *seeds)
    core = mix(("perfect_seed_block", 1), ("fine_seed_block", 2))
    write(D / "worldgen/feature/fallen_meteorite.json", {"type": M + "fallen_meteorite", "radius": between(5, 9), "roughness": 7, "floor": crust, "rock": rock, "heart": heart, "core": core})
    write(D / "worldgen/placed_feature/fallen_meteorite.json", {"feature": M + "fallen_meteorite", "placement": [
        {"type": M + "spread", "spacing": 11, "salt": 73141}, {"type": "minecraft:biome"},
    ]})
    write(D / "fabric/biome_modifier/add_meteorites.json", {
        **WITHOUT_WORLD_MOD, "type": "fabric:add_features", "biomes": "#minecraft:is_overworld", "features": M + "fallen_meteorite", "step": "local_modifications",
    })

    spacecraft.write_structure(D / "structure/spacecraft.nbt", *spacecraft.spacecraft())
    tag("worldgen/biome/has_structure/spacecraft", *["#minecraft:is_" + b for b in ("forest", "taiga", "savanna", "badlands")],
        *["minecraft:" + b for b in ("plains", "sunflower_plains", "snowy_plains", "desert", "meadow")], ns="bigfatmod")
    write(D / "worldgen/template_pool/spacecraft.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:single_pool_element", "location": M + "spacecraft", "processors": {"processors": []}, "projection": "rigid"}}]})
    write(D / "worldgen/structure/spacecraft.json", {
        "type": "minecraft:jigsaw", "biomes": "#bigfatmod:has_structure/spacecraft", "max_distance_from_center": 80, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "size": 1, "spawn_overrides": {}, "start_height": {"absolute": 0}, "start_pool": M + "spacecraft", "step": "surface_structures", "terrain_adaptation": "beard_thin",
        "use_expansion_hack": False,
    })
    write(D / "worldgen/structure_set/spacecraft.json", {
        **WITHOUT_WORLD_MOD, "placement": {"type": "minecraft:random_spread", "salt": 282842713, "spacing": 32, "separation": 12}, "structures": [{"structure": M + "spacecraft", "weight": 1}],
    })
    templates = {"rolls": 1, "entries": [loot(f"{kind}_template", 1, 1) for kind in ("wafer", "signal", "memory", "quantum")] + [loot(None, 0, 0, 2)]}
    circuits = {"rolls": 1, "entries": [loot("strange_circuit", 1, 3)]}
    junk = [("raw_novium", 1, 4, 10), ("novium_ingot", 1, 2, 4), ("hull_plating", 2, 7, 10), ("minecraft:redstone", 3, 9, 8), ("minecraft:glowstone_dust", 2, 7, 8),
            ("minecraft:iron_ingot", 2, 6, 8), ("minecraft:gold_ingot", 1, 4, 5), ("minecraft:ender_pearl", 1, 2, 3), ("minecraft:diamond", 1, 2, 1)]
    chest = lambda *more: {"type": "minecraft:chest", "pools": [circuits, templates, {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [loot(*j) for j in (*junk, *more)]}]}
    write(D / "loot_table/chests/spacecraft.json", {**chest(), "random_sequence": M + "chests/spacecraft"})

    # The world generation mod has its own meteorites and wrecks. This pack is only on beside it, and adds seed blocks and templates to them.
    own = WITH_WORLD_MOD / "data/bigfatmod"
    write(WITH_WORLD_MOD / "pack.mcmeta", {"pack": {"description": "Seed blocks and templates in meteorites and wrecks", "min_format": PACK_FORMAT, "max_format": PACK_FORMAT}})
    for name, radius, roughness in (("meteorite", (4, 8), 6), ("field_crater", (8, 14), 9), ("great_meteorite", (13, 14), 20)):
        write(own / f"worldgen/feature/{name}.json", {"type": M + "fallen_meteorite", "radius": between(*radius), "roughness": roughness, "floor": crust, "rock": rock, "heart": heart, "core": core})
    write(own / "loot_table/chests/wreck.json", {**chest(("sky_shards", 1, 4, 6)), "random_sequence": M + "chests/wreck"})


def tapper():
    textures = {"metal": "copper_metal", "bowl": "pale_metal", "sap": "sap"}
    parts = [box((7, 9, 10), (9, 10.5, 16), "metal"), box((4, 2, 8), (12, 3, 16), "bowl"), box((4, 3, 8), (12, 7, 9), "bowl"), box((4, 3, 15), (12, 7, 16), "bowl"),
             box((4, 3, 9), (5, 7, 15), "bowl"), box((11, 3, 9), (12, 7, 15), "bowl")]
    states = {}
    for level in range(4):
        name = f"tapper_{level}" if level else "tapper"
        sap = [box((5, 3, 9), (11, 2.5 + level * 1.3, 15), "sap", skip=("down",))] if level else []
        model(name, textures, parts + sap)
        states |= {f"{k},filling={level}": v for k, v in horizontal_variants(name).items()}
    blockstate("tapper", states)
    item_from_block("tapper")
    block_data("tapper")
    tag("block/tappable", "minecraft:spruce_log", "minecraft:spruce_wood", ns="bigfatmod")
    shaped("tapper", ["I I", " B "], {"I": "#c:ingots/bronze", "B": "minecraft:bowl"}, "#c:ingots/bronze")


def firebox():
    for name, front in (("firebox", "firebox_front"), ("firebox_lit", "firebox_front_lit")):
        e = box((0, 0, 0), (16, 16, 16), "side", "end", cull=True)
        e["faces"]["north"]["texture"] = "#front"
        model(name, {"side": "machine_side", "end": "machine_end", "front": front}, [e])
    blockstate("firebox", {f"{k},lit={lit}": v for lit, n in (("false", "firebox"), ("true", "firebox_lit")) for k, v in horizontal_variants(n).items()})
    item_from_block("firebox")
    block_data("firebox")
    shaped("firebox", ["PBP", "BFB", "PBP"], {"P": "#c:plates/bronze", "B": "minecraft:bricks", "F": "minecraft:furnace"}, "#c:plates/bronze")


def boiler():
    for part in ("loose", "bottom", "middle", "top"):
        end = "boiler_loose" if part == "loose" else "boiler_middle"
        model("boiler_" + part, {"side": "boiler_" + part, "end": end}, [box((0, 0, 0), (16, 16, 16), "side", "end", cull=True)])
    blockstate("boiler_casing", {f"part={p}": variant("boiler_" + p) for p in ("loose", "bottom", "middle", "top")})
    item_from_block("boiler_casing", "boiler_loose")
    block_data("boiler_casing")
    shaped("boiler_casing", ["BIB", "I I", "BIB"], {"B": "#c:plates/bronze", "I": "#c:plates/iron"}, "#c:plates/bronze", 4)


def tank(name, frame):
    textures = {"frame": frame, "glass": "tank_glass"}
    for up in (False, True):
        for down in (False, True):
            y0, y1 = (0 if down else 1), (16 if up else 15)
            parts = [box((x, y0, z), (x + 1.5, y1, z + 1.5), "frame") for x in (1, 13.5) for z in (1, 13.5)]
            # Seen from both sides, or the far wall of an empty tank would be missing.
            for a, b in (((2.5, y0, 1.5), (13.5, y1, 1.5)), ((2.5, y0, 14.5), (13.5, y1, 14.5)), ((1.5, y0, 2.5), (1.5, y1, 13.5)), ((14.5, y0, 2.5), (14.5, y1, 13.5))):
                flat = ("north", "south") if a[2] == b[2] else ("west", "east")
                parts.append(box(a, b, "glass", skip=[d for d in DIRS if d not in flat]))
            parts += [] if down else [box((1, 0, 1), (15, 1, 15), "frame")]
            parts += [] if up else [box((1, 15, 1), (15, 16, 15), "frame")]
            model(name + "_up" * up + "_down" * down, textures, parts)
    blockstate(name, {f"up={str(u).lower()},down={str(d).lower()}": variant(name + "_up" * u + "_down" * d) for u in (False, True) for d in (False, True)})
    item_from_block(name)
    block_data(name)


def pipes():
    model("fluid_pipe", {"metal": "pale_metal"}, [box((5, 5, 5), (11, 11, 11), "metal")])
    model("fluid_pipe_arm", {"metal": "pale_metal", "collar": "copper_metal"}, [box((5.5, 11, 5.5), (10.5, 14, 10.5), "metal", skip=("down", "up")), box((5, 14, 5), (11, 16, 11), "collar")])
    model("fluid_pipe_item", {"metal": "pale_metal", "collar": "copper_metal"}, [box((5.5, 2, 5.5), (10.5, 14, 10.5), "metal"), box((5, 0, 5), (11, 2, 11), "collar"), box((5, 14, 5), (11, 16, 11), "collar")])
    write(A / "blockstates/fluid_pipe.json", {"multipart": [
        {"apply": variant("fluid_pipe")}, *({"when": {d: "true"}, "apply": variant("fluid_pipe_arm", **turn)} for d, turn in UP_FIRST.items()),
    ]})
    item_from_block("fluid_pipe", "fluid_pipe_item")
    block_data("fluid_pipe")
    shaped("fluid_pipe", ["PPP"], {"P": "#c:plates/copper"}, "#c:plates/copper", 6)

    for name, wheel, turned in (("valve", "copper_metal", False), ("valve_closed", "valve_closed", True)):
        rim = [((4.5, 4.5), (11.5, 5.5)), ((4.5, 10.5), (11.5, 11.5)), ((4.5, 5.5), (5.5, 10.5)), ((10.5, 5.5), (11.5, 10.5)), ((7.5, 5.5), (8.5, 10.5))]
        parts = [box((5.5, 0, 5.5), (10.5, 16, 10.5), "metal"), box((5, 0, 5), (11, 2, 11), "metal"), box((5, 14, 5), (11, 16, 11), "metal"),
                 box((4.5, 5, 4.5), (11.5, 11, 11.5), "body"), box((7.5, 7.5, 2), (8.5, 8.5, 4.5), "body")]
        parts += [box((x0, y0, 1.5), (x1, y1, 2.5), "wheel", turn=("z", 45) if turned else None) for (x0, y0), (x1, y1) in rim]
        model(name, {"metal": "pale_metal", "body": "steel_metal", "wheel": wheel}, parts)
    blockstate("valve", {f"{k},open={o}": v for o, n in (("true", "valve"), ("false", "valve_closed")) for k, v in axis_variants(n).items()})
    item_from_block("valve")
    block_data("valve")
    shapeless("valve", [PIPE, "minecraft:lever"], PIPE)

    model("pump", {"pale": "pale_metal", "copper": "copper_metal", "steel": "steel_metal"}, [
        box((2, 3, 2), (14, 13, 14), "pale"), box((5, 13, 5), (11, 16, 11), "copper"), box((3.5, 13, 3.5), (12.5, 14, 12.5), "steel"),
        box((3, 0, 3), (13, 3, 13), "steel"), box((4.5, 4.5, 1), (11.5, 11.5, 15), "steel"), box((1, 4.5, 4.5), (15, 11.5, 11.5), "steel"),
    ])
    blockstate("pump", all_variants("pump"))
    item_from_block("pump")
    block_data("pump")
    shaped("pump", ["P", "M", "P"], {"P": PIPE, "M": MOTOR}, MOTOR)

    tank("tank", "pale_metal")
    shaped("tank", ["PGP", "G G", "PGP"], {"P": "#c:plates/copper", "G": "minecraft:glass"}, "#c:plates/copper")


PACK_FORMAT = 129
TEXTS = {
    "itemGroup.bigfatmod.technology": "The Big Fat Mod: Technology",
    "fluid.bigfatmod.steam": "Steam",
    "container.bigfatmod.boiler": "Boiler",
    "gamerule.bigfatmod.power_made": "Power made by generators, in percent",
    "message.bigfatmod.pump.moving": "Pumping",
    "message.bigfatmod.pump.idle": "Has nothing to pump or nowhere to put it",
    "message.bigfatmod.pump.off": "Stopped by a redstone signal",
    "message.bigfatmod.pump.no_power": "Needs power",
    "message.bigfatmod.tank": "%s: %s of %s buckets",
    "message.bigfatmod.tank.empty": "Empty, with room for %s buckets",
    "message.bigfatmod.boiler.loose": "A boiler is a solid block of casings, 3 by 3 and 2 to 5 tall, that touches no other casings",
    "gui.bigfatmod.buckets": "%s buckets",
    "gui.bigfatmod.empty": "Empty",
    "gui.bigfatmod.boiler.making": "Steam: %s buckets a second",
    "gui.bigfatmod.boiler.unfinished": "Not a full boiler yet",
    "gui.bigfatmod.boiler.0": "Needs lit fireboxes",
    "gui.bigfatmod.boiler.1": "Needs water",
    "gui.bigfatmod.boiler.2": "Full of steam",
    "gui.bigfatmod.firebox.0": "Nothing above needs heat",
    "gui.bigfatmod.firebox.1": "Needs fuel",
    "gui.bigfatmod.firebox.2": "Burning",
    "gui.bigfatmod.status_and_power": "%s, %s",
    "gui.bigfatmod.making": "Making %s NV/t",
    "gui.bigfatmod.using": "Using %s NV/t",
    "gui.bigfatmod.power_of": "%s of %s NV",
    "gui.bigfatmod.power_in": "In: %s NV/t",
    "gui.bigfatmod.power_out": "Out: %s NV/t",
    "gui.bigfatmod.steam_of": "Steam: %s of %s mB",
    "gui.bigfatmod.speed": "Speed: %s%%",
    "gui.bigfatmod.endless_power": "Endless power",
    "gui.bigfatmod.battery.steady": "Holding steady",
    "gui.bigfatmod.battery.full": "Full",
    "gui.bigfatmod.battery.full_in": "Full in %s",
    "gui.bigfatmod.battery.empty_in": "Empty in %s",
    "gui.bigfatmod.seconds": "%s seconds",
    "gui.bigfatmod.minutes": "%s minutes",
    "gui.bigfatmod.hours": "%s hours",
    "gui.bigfatmod.status.idle": "Nothing to do",
    "gui.bigfatmod.status.working": "Working",
    "gui.bigfatmod.status.no_power": "Needs power",
    "gui.bigfatmod.status.no_power.hint": "Put a generator or a battery against it. Power also passes through other machines, frames and hull blocks that touch",
    "gui.bigfatmod.status.output_full": "Output is full",
    "gui.bigfatmod.status.output_full.hint": "Take the items out, or let it push them into a chest with the button on the left",
    "gui.bigfatmod.status.off": "Switched off",
    "gui.bigfatmod.status.no_fuel": "Needs fuel",
    "gui.bigfatmod.status.no_fuel.hint": "Anything that burns in a furnace works",
    "gui.bigfatmod.status.no_steam": "Needs steam",
    "gui.bigfatmod.status.no_steam.hint": "Put it against a working boiler, or bring steam with fluid pipes",
    "gui.bigfatmod.status.power_full": "Full of power",
    "gui.bigfatmod.status.no_sun": "No sunlight",
    "gui.bigfatmod.status.not_alone": "Only one can work here",
    "gui.bigfatmod.status.not_alone.hint": "Another resonance generator is connected to this one. Every group of connected blocks can have one that works",
    "gui.bigfatmod.status.done": "All mined",
    "gui.bigfatmod.solar.making": "%s panels: %s NV/t",
    "gui.bigfatmod.solar.sunlight": "Sunlight: %s%%",
    "gui.bigfatmod.accelerator.helping": "Helping: %s",
    "gui.bigfatmod.accelerator.idle": "Nothing grows here",
    "gui.bigfatmod.drill.height": "At height %s",
    "gui.bigfatmod.drill.layer": "This layer: %s%%",
    "gui.bigfatmod.drill.area": "Mines %s by %s blocks. Click for the next size, which starts again from the top",
    "gui.bigfatmod.drill.ores": "Takes only ores, and fills the holes with rock",
    "gui.bigfatmod.drill.everything": "Takes everything, and leaves a pit",
    "message.bigfatmod.compass.distance": "About %s blocks away. Sneak and use for another one",
    "message.bigfatmod.compass.nothing": "It finds no meteorite here",
    "gui.bigfatmod.redstone.always": "Always works",
    "gui.bigfatmod.redstone.with_signal": "Works with a redstone signal",
    "gui.bigfatmod.redstone.without_signal": "Works without a redstone signal",
    "gui.bigfatmod.eject.on": "Pushes items into chests beside it",
    "gui.bigfatmod.eject.off": "Keeps its items",
    "gui.bigfatmod.squeezed": "%s of %s",
    "gui.bigfatmod.template_is_kept": "Template kept",
    "gui.bigfatmod.not_used_up": "Not used up",
    "gui.bigfatmod.choice": "Makes: %s. Click for the next one",
    "gui.bigfatmod.water_mixing": "Dropped in Water",
    "gui.bigfatmod.tip": "Tip",
    "gui.bigfatmod.low_power": "Out of power",
}
SETTINGS = {
    "group.machines": "Machines",
    "group.help": "Help",
    "machine_sounds": ("Machine sounds", "How loud working machines are"),
    "effects": ("Machine effects", "Smoke and sparks from working machines", {"all": "All", "fewer": "Fewer", "none": "None"}),
    "numbers": ("Numbers", "How amounts of power are written", {"short": "Short, 42k", "full": "In full, 42,000"}),
    "tips": ("Progression tips", "Shows a tip when you finish a step in Progression"),
    "low_power": ("Warn when power is out", "Tells you when a machine near you has no power left"),
}


def texts():
    LANG.update(TEXTS)
    for name, text in SETTINGS.items():
        key = "options.bigfatmod.technology." + name
        label, *rest = [text] if isinstance(text, str) else text
        LANG[key] = label
        if rest:
            LANG[key + ".description"] = rest[0]
        for option, title in (rest[1] if len(rest) > 1 else {}).items():
            LANG[f"{key}.{option}"] = title
    # The game's own words for advancements. Our tabs are about more than single feats.
    progression = {
        "gui.advancements": "Progression", "key.advancements": "Progression",
        "advancements.toast.task": "Progress Made!", "chat.type.advancement.task": "%s has made progress: %s",
    }
    for language in ("en_us", "en_gb"):
        write(R / f"assets/minecraft/lang/{language}.json", progression)


def tab(name, title, description, icon):
    """The first step of a Progression tab, which everyone has."""
    key = f"advancements.bigfatmod.{name}.root"
    write(D / f"advancement/{name}/root.json", {
        "criteria": {"joined": {"trigger": "minecraft:tick"}},
        "display": {
            "icon": {"id": M + icon}, "title": {"translate": key + ".title"}, "description": {"translate": key + ".description"},
            "background": f"bigfatmod:gui/advancements/backgrounds/{name}", "show_toast": False, "announce_to_chat": False,
        },
    })
    LANG[key + ".title"] = title
    LANG[key + ".description"] = description


def progression():
    tab("power", "Power and Machines", "From the first generator to a room full of machines", "fuel_generator")
    step("basic_frame", "root", "Framed", "Craft 4 iron, 4 copper and 1 redstone", "Make four. Your first four machines need one each")
    step("fuel_generator", "basic_frame", "Let There Be Power", "Craft a heating coil above a basic frame", "Machines touching the generator get power without any cable")
    step("crusher", "fuel_generator", "Twice as Nice", "Craft a grinding wheel above a basic frame", "Crush every ore before you smelt it. You get double")
    step("coal_dust", "crusher", "Dust to Dust", "Crush coal", "Keep a stack. Each steel ingot takes 2")
    step("dough", "crusher", "On a Roll", "Crush wheat into flour, then craft 2 flour with sugar", "You get 3 dough, and each one bakes into a whole bread")
    step("alloy_smelter", "fuel_generator", "Melting Pot", "Craft a heating coil between 2 iron ingots, above a basic frame", "It makes both bronze and steel. The order of the two items doesn't matter")
    step("raw_tin", "root", "Tin Foil Hat", "Mine tin ore with a stone pickaxe or better", "Look between heights -20 and 80", icon="raw_tin")
    step("bronze_ingot", "alloy_smelter", "Bronze Age", "Smelt 3 copper with 1 tin in an alloy smelter", "Crush both metals first, and the same ore makes twice the bronze")
    step("plate_press", "fuel_generator", "Under Pressure", "Craft a basic frame between 2 pistons, above an iron block", "One ingot makes one plate. It also packs coal or redstone into blocks")
    step("small_battery", "plate_press", "Save It for Later", "Craft a basic frame with 4 copper plates and 4 redstone", "Stack them, and they join into one. They keep their power when you move them")
    step("motor", "bronze_ingot", "Motor Mouth", "Craft 4 bronze plates, 4 copper plates and 1 redstone", "Everything that moves needs a motor")
    step("tapper", "bronze_ingot", "Tapping In", "Craft a bowl below 2 bronze ingots", "Hang it on a spruce log, and it collects sap by itself")
    step("rubber", "tapper", "Bounce Back", "Take sap out of a tapper and smelt it", "Keep some. Cables will need it")
    step("fluid_pipe", "plate_press", "Series of Tubes", "Craft 3 copper plates in a row", "Pipes carry water and steam, and join up by themselves")
    step("tank", "fluid_pipe", "Think Tank", "Craft 4 glass and 4 copper plates in a ring", "Each holds 8 buckets, and tanks on top of each other become one")
    step("valve", "fluid_pipe", "Turn It Off", "Craft a fluid pipe with a lever", "Right-click it or give it a redstone signal to close it")
    step("pump", "motor", "Under the Pump", "Craft a motor between 2 fluid pipes", "Put its back against water. One source never runs dry")
    step("firebox", "bronze_ingot", "Feel the Burn", "Craft a furnace with 4 brick blocks and 4 bronze plates around it", "It only burns fuel while the boiler above it needs heat")
    step("boiler_casing", "firebox", "Boiling Point", "Craft 4 bronze plates and 4 iron plates in a ring", "Build a solid block, 3 by 3 and 2 to 5 tall, with fireboxes under it. Fill it with water")
    step("steam_turbine", "boiler_casing", "Full Steam", "Craft a basic frame with 5 bronze plates, 2 fluid pipes and a motor", "Put it against the boiler. Each lit firebox feeds one turbine, which makes as much as 3 fuel generators", frame="goal")
    step("steel_ingot", "coal_dust", "Man of Steel", "Smelt 1 iron with 2 coal dust in an alloy smelter", "Steel opens up the rest of the mod")
    step("all_plates", "steel_ingot", "Full Plate", "Make an iron, copper, gold, bronze and steel plate", "The hopper button on a machine pushes its items straight into a chest",
         ["steel_plate", "iron_plate", "copper_plate", "gold_plate", "bronze_plate"], frame="goal")
    step("hull_plating", "steel_ingot", "Plate Tectonics", "Craft 4 steel plates around a novium ingot", "One ingot makes 4. Novium comes from meteorites")
    step("machine_hull", "hull_plating", "Hull Lot of Work", "Craft 4 hull plating, 4 steel plates and a redstone block", "Every later machine starts with one. Wrecks hold free plating", frame="goal")
    step("electric_furnace", "machine_hull", "Hot Stuff", "Craft a machine hull with 4 furnaces around it", "It smelts four stacks side by side, each twice as fast as a furnace")
    step("large_battery", "machine_hull", "Power Bank", "Craft a machine hull with 4 small batteries around it", "It holds as much as 20 small ones")

    step("solar_panel", "machine_hull", "Here Comes the Sun", "Craft a machine hull with 3 glass and 2 silicon wafers", "You get 4. Panels side by side join up. Keep the sky above them clear")
    step("resonance_generator", "machine_hull", "Good Vibrations", "Craft a machine hull with 4 nexite crystals and a nexite pearl", "It never needs anything, but only one works in every group of connected blocks")
    step("laser_drill", "machine_hull", "Core Values", "Craft a machine hull with a motor, 2 quantum chips and a diamond block", "It takes only ores at first. Put a chest against it and turn on the chest button", frame="goal")
    step("matter_compactor", "machine_hull", "Waste Not", "Craft a machine hull between a piston and a nexite crystal", "Send it your spare cobblestone")
    step("dense_matter", "matter_compactor", "Heavy Stuff", "Make dense matter in a matter compactor", "Each one takes 256 items. Cobblestone works well")
    step("singularity", "dense_matter", "Point of No Return", "Compact 64 dense matter", "Leave it running overnight", frame="goal")
    step("linked_singularity", "singularity", "Joined at the Hip", "Charge 2 singularities with a nexite pearl", "They come as a pair. Don't lose one", frame="challenge")

    tab("crystals", "Crystals and Chips", "What fell from the sky, and what you can make of it", "charged_crystal")
    crystal = lambda *args, **more: step(*args, tab="crystals", **more)
    crystal("meteor_compass", "root", "Follow the Needle", "Craft a compass with 4 iron plates and 1 redstone", "Use it to see how far it is. Sneak and use it to find another one")
    crystal("raw_novium", "meteor_compass", "Not of This World", "Mine novium ore in a meteorite", "Follow your meteor compass to a crater. Bring an iron pickaxe and a way back up")
    crystal("seed_block", "raw_novium", "Good Seed", "Find a seed block inside a meteorite", "Pick up perfect ones with silk touch. They never wear out",
            any_of=["perfect_seed_block", "fine_seed_block", "worn_seed_block", "spent_seed_block"])
    crystal("novium_crystal", "seed_block", "Growing Pains", "Break a full-grown crystal on a seed block", "Wait until it is full-grown. Small ones only give dust")
    crystal("charger", "novium_crystal", "Shocking", "Craft 4 iron, 2 copper plates and a novium crystal", "It needs power, like every machine. A hopper can keep it filled")
    crystal("charged_crystal", "charger", "Fully Charged", "Charge a novium crystal", "Charge a whole stack. Nexite takes a lot of them")
    crystal("good_as_new", "charged_crystal", "Good as New", "Drop a worn seed block and a charged crystal in water", "It mends one step each time, from spent to worn to fine", ["fine_seed_block"])
    crystal("nexite_crystal", "charged_crystal", "Just Add Water", "Drop a charged crystal, redstone and amethyst in water", "They only need to touch. One block of water is enough")
    crystal("growth_accelerator", "nexite_crystal", "Growth Spurt", "Craft 4 iron, 2 nexite crystals, 2 glass and a copper plate", "Put it against the seed block. More of them grow crystals faster, and it works on crops too")
    crystal("nexite_pearl", "nexite_crystal", "Pearl of Wisdom", "Craft an ender pearl with 4 nexite dust and 4 nexite crystals", "Save these for the far end of the tree")
    crystal("strange_circuit", "root", "Space Junk", "Find a strange circuit in a crashed spacecraft", "Check the chest and the barrel. Wrecks also hold templates")
    crystal("etcher", "novium_crystal", "Etched in Memory", "Craft a machine hull with 2 sticky pistons and a novium crystal", "Templates are never used up, so leave them in the slot", frame="goal")
    crystal("templates", "etcher", "Full Set", "Collect all four templates", "Missing one? Etch a strange circuit with a steel block, and pick it with the button on the left",
            ["quantum_template", "wafer_template", "signal_template", "memory_template"], frame="goal")
    crystal("silicon_wafer", "etcher", "Wafer Thin", "Etch silicon with the wafer template", "Smelt novium dust or nether quartz dust to get silicon")
    crystal("signal_chip", "silicon_wafer", "Signal Boost", "Etch a gold plate, then join it to a wafer with redstone", "You will need more of these than any other chip")
    crystal("memory_chip", "silicon_wafer", "Total Recall", "Etch a novium crystal, then join it to a wafer with redstone", "Storage will take most of them")
    crystal("quantum_chip", "silicon_wafer", "Quantum Leap", "Etch a diamond, then join it to a wafer with redstone", "Two etchers in a row can do both steps by themselves", frame="goal")
    crystal("cores", "signal_chip", "Give and Take", "Craft a sender core and a receiver core", "Gold plate sends, copper plate receives", ["sender_core", "receiver_core"])


def categories():
    """For the tooltips of the quality of life part."""
    machines = ("fuel_generator steam_turbine small_battery large_battery creative_battery crusher plate_press alloy_smelter electric_furnace charger etcher matter_compactor "
                "solar_panel resonance_generator growth_accelerator laser_drill "
                "firebox boiler_casing fluid_pipe valve pump tank tapper").split()
    stuff = ("raw_tin tin_ingot bronze_ingot steel_ingot iron_plate copper_plate gold_plate bronze_plate steel_plate iron_dust copper_dust gold_dust tin_dust "
             "coal_dust flour dough sap rubber grinding_wheel heating_coil motor basic_frame machine_hull steel_block novium_dust nexite_dust quartz_dust novium_crystal charged_crystal nexite_crystal nexite_pearl silicon silicon_wafer "
             "wafer_template signal_template memory_template quantum_template signal_circuit memory_circuit quantum_circuit signal_chip memory_chip quantum_chip sender_core receiver_core "
             "dense_matter singularity linked_singularity perfect_seed_block fine_seed_block worn_seed_block spent_seed_block").split()
    tag("item/category/machine", *[M + m for m in machines], ns="bigfatmod")
    tag("item/category/material", *[M + m for m in stuff], ns="bigfatmod")
    rare = "nexite_crystal nexite_pearl quantum_template quantum_circuit quantum_chip perfect_seed_block dense_matter".split()
    tag("item/category/tool", M + "meteor_compass", ns="bigfatmod")
    tag("item/tier/uncommon", M + "meteor_compass", ns="bigfatmod")
    tag("item/tier/rare", *[M + m for m in rare], ns="bigfatmod")
    tag("item/tier/epic", M + "singularity", M + "linked_singularity", ns="bigfatmod")
    tag("item/tier/uncommon", *[M + m for m in machines], ns="bigfatmod")


def main():
    materials()
    parts()
    devices()
    crystals()
    chips()
    fallen_things()
    tapper()
    firebox()
    boiler()
    pipes()
    progression()
    network.resources(sys.modules[__name__])
    logistics.resources(sys.modules[__name__])
    categories()
    texts()
    for path, values in TAGS.items():
        write(R / path, {"values": list(dict.fromkeys(values))})
    write(A / "lang/en_us.json", LANG)


if __name__ == "__main__":
    main()
