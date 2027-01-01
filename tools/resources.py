"""Writes the models, recipes, loot tables, tags, texts and Progression steps of the mod.

Only what belongs to tin ore is written by hand.

Run from the repository root: python3 tools/resources.py
"""
import json
from pathlib import Path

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


def step(name, parent, title, how, tip, items=None, icon=None, frame=None):
    """One step of the Progression tab. With several items, all of them are needed."""
    key = f"advancements.bigfatmod.power.{name}"
    criteria = {
        i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": M + i}]}} for i in items or [name]
    }
    display = {
        "icon": {"id": M + (icon or (items or [name])[0])},
        "title": {"translate": key + ".title"},
        "description": {"translate": key + ".description", "extra": [{"text": "\n"}, {"translate": key + ".tip", "color": "gold"}]},
    }
    if frame:
        display["frame"] = frame
    write(D / f"advancement/power/{name}.json", {"parent": f"{M}power/{parent}", "criteria": criteria, "display": display})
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
    """A recipe of a machine. Every ingredient is name=(what, count) or name=what."""
    data = {"type": M + kind, "ingredients": []}
    for what in ingredients.values():
        what, n = what if isinstance(what, tuple) else (what, 1)
        data["ingredients"].append({"ingredient": what, **({"count": n} if n > 1 else {})})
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
                 "iron_dust copper_dust gold_dust tin_dust coal_dust flour dough sap rubber grinding_wheel heating_coil motor").split():
        flat_item(name)
    kinds = {"raw_materials": ("raw_%s", "tin"), "ingots": ("%s_ingot", "tin bronze steel novium"), "plates": ("%s_plate", "iron copper gold bronze steel"),
             "dusts": ("%s_dust", "iron copper gold tin coal")}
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
    for name in "fuel_generator steam_turbine crusher plate_press alloy_smelter electric_furnace".split():
        device(name)
    shaped("fuel_generator", ["C", "F"], {"C": M + "heating_coil", "F": FRAME}, FRAME)
    shaped("steam_turbine", ["PMP", "BFB", "BBB"], {"P": PIPE, "M": MOTOR, "B": "#c:plates/bronze", "F": FRAME}, MOTOR)
    shaped("crusher", ["W", "F"], {"W": M + "grinding_wheel", "F": FRAME}, FRAME)
    shaped("plate_press", ["PFP", " I "], {"P": "minecraft:piston", "F": FRAME, "I": "minecraft:iron_block"}, FRAME)
    shaped("alloy_smelter", ["ICI", " F "], {"I": IRON, "C": M + "heating_coil", "F": FRAME}, FRAME)
    shaped("electric_furnace", [" U ", "UHU", " U "], {"U": "minecraft:furnace", "H": HULL}, HULL)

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

    textures = {"frame": "pale_metal", "glass": "tank_glass"}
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
            model("tank" + "_up" * up + "_down" * down, textures, parts)
    blockstate("tank", {f"up={str(u).lower()},down={str(d).lower()}": variant("tank" + "_up" * u + "_down" * d) for u in (False, True) for d in (False, True)})
    item_from_block("tank")
    block_data("tank")
    shaped("tank", ["PGP", "G G", "PGP"], {"P": "#c:plates/copper", "G": "minecraft:glass"}, "#c:plates/copper")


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
    "gui.bigfatmod.redstone.always": "Always works",
    "gui.bigfatmod.redstone.with_signal": "Works with a redstone signal",
    "gui.bigfatmod.redstone.without_signal": "Works without a redstone signal",
    "gui.bigfatmod.eject.on": "Pushes items into chests beside it",
    "gui.bigfatmod.eject.off": "Keeps its items",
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


def progression():
    write(D / "advancement/power/root.json", {
        "criteria": {"joined": {"trigger": "minecraft:tick"}},
        "display": {
            "icon": {"id": M + "fuel_generator"},
            "title": {"translate": "advancements.bigfatmod.power.root.title"},
            "description": {"translate": "advancements.bigfatmod.power.root.description"},
            "background": "bigfatmod:gui/advancements/backgrounds/power",
            "show_toast": False, "announce_to_chat": False,
        },
    })
    LANG["advancements.bigfatmod.power.root.title"] = "Power and Machines"
    LANG["advancements.bigfatmod.power.root.description"] = "From the first generator to a room full of machines"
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


def categories():
    """For the tooltips of the quality of life part."""
    machines = ("fuel_generator steam_turbine small_battery large_battery creative_battery crusher plate_press alloy_smelter electric_furnace "
                "firebox boiler_casing fluid_pipe valve pump tank tapper").split()
    stuff = ("raw_tin tin_ingot bronze_ingot steel_ingot iron_plate copper_plate gold_plate bronze_plate steel_plate iron_dust copper_dust gold_dust tin_dust "
             "coal_dust flour dough sap rubber grinding_wheel heating_coil motor basic_frame machine_hull").split()
    tag("item/category/machine", *[M + m for m in machines], ns="bigfatmod")
    tag("item/category/material", *[M + m for m in stuff], ns="bigfatmod")
    tag("item/tier/uncommon", *[M + m for m in machines], ns="bigfatmod")


def main():
    materials()
    parts()
    devices()
    tapper()
    firebox()
    boiler()
    pipes()
    progression()
    categories()
    texts()
    for path, values in TAGS.items():
        write(R / path, {"values": list(dict.fromkeys(values))})
    write(A / "lang/en_us.json", LANG)


if __name__ == "__main__":
    main()
