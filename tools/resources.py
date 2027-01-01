"""Writes the models, recipes, loot tables and advancement steps of the newer blocks and items.

Run from the repository root: python3 tools/resources.py
"""
import json
from pathlib import Path

R = Path("src/main/resources")
A = R / "assets/bigfatmod"
D = R / "data/bigfatmod"
M = "bigfatmod:"
DIRS = ["down", "up", "north", "south", "west", "east"]
LANG = json.loads((A / "lang/en_us.json").read_text())


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def tag(path, *values, ns="c"):
    """Adds to a tag, keeping what is already there."""
    file = R / f"data/{ns}/tags/{path}.json"
    old = json.loads(file.read_text())["values"] if file.exists() else []
    write(file, {"values": old + [v for v in values if v not in old]})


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


def shaft(y0=0, y1=16):
    element = box((6, y0, 6), (10, y1, 10), "shaft", "shaft_end")
    for d, face in element["faces"].items():
        face["uv"] = [0, 0, 4, 4] if d in ("up", "down") else [0, 16 - y1, 4, 16 - y0]
    return element


SHAFT = {"shaft": M + "block/shaft_side", "shaft_end": M + "block/shaft_end"}


def model(name, textures, elements, display=None):
    textures = {k: v if ":" in v else M + "block/" + v for k, v in textures.items()}
    used = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    textures |= {k: v for k, v in SHAFT.items() if k in used}
    textures.setdefault("particle", next(iter(textures.values())))
    data = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        data["display"] = display
    write(A / f"models/block/{name}.json", data)


def nothing(name, particle):
    """What the world draws for a block that a renderer draws instead."""
    write(A / f"models/block/{name}.json", {"textures": {"particle": M + "block/" + particle}, "elements": []})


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

def block_data(name, title, tool="axe"):
    LANG[f"block.bigfatmod.{name}"] = title
    write(D / f"loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": M + name}], "rolls": 1}],
        "random_sequence": f"{M}blocks/{name}",
    })
    if tool:
        tag(f"block/mineable/{tool}", M + name, ns="minecraft")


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


def step(name, parent, title, description, items=None, icon=None, frame=None, tab="technology"):
    """One step of a tab. With several items, all of them are needed."""
    criteria = {
        i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": M + i}]}} for i in items or [name]
    }
    display = {
        "icon": {"id": M + (icon or (items or [name])[0])},
        "title": {"translate": f"advancements.bigfatmod.{tab}.{name}.title"},
        "description": {"translate": f"advancements.bigfatmod.{tab}.{name}.description"},
    }
    if frame:
        display["frame"] = frame
    write(D / f"advancement/{tab}/{name}.json", {"parent": f"{M}{tab}/{parent}", "criteria": criteria, "display": display})
    LANG[f"advancements.bigfatmod.{tab}.{name}.title"] = title
    LANG[f"advancements.bigfatmod.{tab}.{name}.description"] = description


FRAME, ROD, GEAR = M + "timber_frame", M + "shaft", "#c:gears/bronze"
PLANKS = "#minecraft:planks"


def cogs():
    small = [shaft(), box((3, 5.5, 3), (13, 10.5, 13), "metal")]
    small += [box((7, 6, 0.4), (9, 10, 15.6), "metal", turn=("y", a), skip=()) for a in (0, 45, -45)] + [box((0.4, 6, 7), (15.6, 10, 9), "metal")]
    model("small_cog", {"metal": "cog_metal"}, small)
    large = [shaft(), box((3, 5, 3), (13, 11, 13), "metal")]
    # The rim is eight planks around the hub, with the teeth outside it.
    for a in (0, 45, 90, 135):
        for z0, z1 in ((-4.5, -1.5), (17.5, 20.5)):
            large.append(box((2.6, 6, z0), (13.4, 10, z1), "wood", turn=("y", a)))
    for a in (0, 90):
        large.append(box((6.5, 6.5, -2), (9.5, 9.5, 18), "beam", turn=("y", a)))
    for i in range(8):
        large.append(box((7.1, 6.2, -7.6), (8.9, 9.8, -4), "metal", turn=("y", i * 22.5)))
        large.append(box((7.1, 6.2, 20), (8.9, 9.8, 23.6), "metal", turn=("y", i * 22.5)))
    model("large_cog", {"metal": "cog_metal", "wood": "timber", "beam": "wheel_beam"}, large,
          {"gui": {"rotation": [30, 225, 0], "scale": [0.42, 0.42, 0.42]}})
    for name, particle in (("small_cog", "cog_metal"), ("large_cog", "timber")):
        nothing(name + "_static", particle)
        blockstate(name, {"": variant(name + "_static")})
        item_from_block(name)
    block_data("small_cog", "Small Cog", "pickaxe")
    block_data("large_cog", "Large Cog")
    shapeless("small_cog", [GEAR, ROD], GEAR)
    shaped("large_cog", [" P ", "PCP", " P "], {"P": PLANKS, "C": M + "small_cog"}, M + "small_cog")
    step("small_cog", "bronze_gear", "Cog in the Machine", "Craft a bronze gear with a shaft. Cogs side by side turn each other, in opposite directions")
    step("large_cog", "small_cog", "Gear Ratio", "Craft 4 planks around a small cog. Place a small cog diagonally next to it, and the small one turns twice as fast")


def framed(name, panel, open_ends=True):
    """A timber box with a shaft through it from bottom to top."""
    elements = [box((1, 1, 1), (15, 15, 15), "panel")]
    for x in (0, 13):
        for z in (0, 13):
            elements.append(box((x, 0, z), (x + 3, 16, z + 3), "beam", cull=True))
    for y in (0, 13):
        for c in (0, 13):
            elements.append(box((3, y, c), (13, y + 3, c + 3), "beam", cull=True))
            elements.append(box((c, y, 3), (c + 3, y + 3, 13), "beam", cull=True))
    model(name, {"panel": panel, "beam": "timber_frame", "particle": "timber"}, elements)


def clutch():
    framed("clutch", "clutch")
    framed("clutch_powered", "clutch_on")
    states = {}
    for powered, name in (("false", "clutch"), ("true", "clutch_powered")):
        states |= {f"{k},powered={powered}": v for k, v in axis_variants(name).items()}
    blockstate("clutch", states)
    item_from_block("clutch", "clutch", "shaft")
    block_data("clutch", "Clutch")
    shapeless("clutch", [M + "gearbox", "minecraft:redstone", "minecraft:redstone"], M + "gearbox")
    step("clutch", "gearbox", "Let It Go", "Craft a gearbox with 2 redstone dust. A redstone signal makes it let go of the shaft, which stops everything behind it")


def windmill():
    hub = [shaft(), box((2, 3, 2), (14, 13, 14), "wood"), box((1, 6, 1), (15, 10, 15), "beam"), box((4, 2, 4), (12, 14, 12), "metal")]
    model("windmill_hub", {"wood": "timber", "beam": "timber_frame", "metal": "cog_metal"}, hub)
    nothing("windmill_hub_static", "timber")
    blockstate("windmill_hub", {"": variant("windmill_hub_static")})
    item_from_block("windmill_hub")
    sail = [box((1, 7.5, 1), (15, 8.5, 15), "cloth")]
    sail += [box((0, 7, c), (16, 9, c + 1), "beam") for c in (0, 15)] + [box((c, 7, 1), (c + 1, 9, 15), "beam") for c in (0, 15)]
    sail += [box((7.5, 7, 1), (8.5, 9, 15), "beam")]
    model("windmill_sail", {"cloth": "sail", "beam": "wheel_beam"}, sail,
          {"gui": {"rotation": [90, 0, 0], "scale": [0.9, 0.9, 0.9]}})
    nothing("windmill_sail_attached", "sail")
    states = {f"{k},attached=false": v for k, v in axis_variants("windmill_sail", True).items()}
    blockstate("windmill_sail", states | {f"axis={a},attached=true": variant("windmill_sail_attached") for a in "xz"})
    item_from_block("windmill_sail")
    block_data("windmill_hub", "Windmill Hub")
    block_data("windmill_sail", "Windmill Sail")
    shaped("windmill_hub", [" S ", "SFS", "HS "], {"S": "#minecraft:wooden_slabs", "F": FRAME, "H": ROD}, FRAME)
    shaped("windmill_sail", ["SWS", " W ", " W "], {"W": "#minecraft:wool", "S": "minecraft:stick"}, "#minecraft:wool", 2)
    step("windmill_hub", "timber_frame", "Winds of Change", "Craft a timber frame with 4 wooden slabs around it and a shaft in the bottom left corner. It needs sails to turn")
    step("windmill_sail", "windmill_hub", "Set Sail", "Craft 3 wool in a column with a stick on each side of the top one. Build at least 4 onto a hub. Each sail adds 4 power, up to 128")


NORTH_FIRST = {"north": 0, "east": 90, "south": 180, "west": 270}
UP_FIRST = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}


def horizontal_variants(name):
    """For models made facing north."""
    return {f"facing={d}": variant(name, **({"y": y} if y else {})) for d, y in NORTH_FIRST.items()}


def all_variants(name):
    """For models made facing up."""
    return {f"facing={d}": variant(name, **turn) for d, turn in UP_FIRST.items()}


def press():
    posts = [box((x, 3, z), (x + 2, 13, z + 2), "beam") for x in (0, 14) for z in (0, 14)]
    model("press", {"wood": "timber", "beam": "timber_frame", "metal": "iron_metal"}, [
        box((0, 0, 0), (16, 3, 16), "beam", cull=True), box((0, 13, 0), (16, 16, 16), "beam", cull=True),
        *posts, box((3, 3, 3), (13, 4, 13), "metal"),
    ])
    model("press_head", {"metal": "iron_metal"}, [box((3, 9.5, 3), (13, 12.5, 13), "metal"), box((4, 9, 4), (12, 9.5, 12), "metal")])
    blockstate("press", {"": variant("press")})
    item_from_block("press", "press", "press_head", "shaft")
    block_data("press", "Press")
    shaped("press", [" H ", "IFI", " I "], {"H": ROD, "F": FRAME, "I": "#c:ingots/iron"}, FRAME)
    step("press", "timber_frame", "Under Pressure", "Craft a timber frame with a shaft above it and 3 iron ingots around it. It makes a plate from 1 ingot, where a hammer needs 2")


def mixer():
    tub = {"wood": "timber", "beam": "timber_frame", "tub": "millstone_tub", "mix": "sail"}
    walls = [box((1, 0, 1), (15, 2, 15), "wood"), box((1, 2, 1), (15, 10, 2), "tub", "wood"), box((1, 2, 14), (15, 10, 15), "tub", "wood"),
             box((1, 2, 2), (2, 10, 14), "tub", "wood"), box((14, 2, 2), (15, 10, 14), "tub", "wood")]
    model("mixer", tub, [*walls, box((2, 2, 2), (14, 4, 14), "mix", skip=("down", "north", "south", "east", "west")),
                         box((0, 13, 5), (16, 16, 11), "beam"), box((0, 0, 6), (1, 13, 10), "beam"), box((15, 0, 6), (16, 13, 10), "beam")])
    model("mixer_paddles", {"wood": "timber", "metal": "iron_metal"}, [
        shaft(5, 16), box((3, 4, 7.5), (13, 5, 8.5), "metal"), box((7.5, 6, 3), (8.5, 7, 13), "metal"),
        box((3, 5, 7.5), (4, 11, 8.5), "metal"), box((12, 5, 7.5), (13, 11, 8.5), "metal"), box((4, 10, 7.5), (12, 11, 8.5), "metal"),
        box((7.5, 7, 3), (8.5, 11, 4), "metal"), box((7.5, 7, 12), (8.5, 11, 13), "metal"),
    ])
    blockstate("mixer", {"": variant("mixer")})
    item_from_block("mixer", "mixer", "mixer_paddles")
    block_data("mixer", "Mixer")
    shaped("mixer", ["H", "F", "C"], {"H": ROD, "F": FRAME, "C": "minecraft:cauldron"}, FRAME)
    step("mixer", "timber_frame", "Mix It Up", "Craft a shaft above a timber frame above a cauldron. It blends up to 4 items, and gives more dye, dough and bronze than mixing by hand")


def blade(center, axis):
    """A round blade with 8 teeth. Its flat side faces along the axis."""
    parts = []
    for i, a in enumerate((0, 45, 90, -45)):
        # Each plank of the disc is a hair thicker than the last, or their sides would flicker.
        t = 0.5 + i * 0.015
        parts.append(((-6.5, -t, -2.7), (6.5, t, 2.7), a))
    for a in (22.5, -22.5, 67.5, -67.5):
        parts.append(((-7.6, -0.4, -0.9), (7.6, 0.4, 0.9), a))
    parts.append(((-2, -1, -2), (2, 1, 2), 0))
    elements = []
    for lo, hi, a in parts:
        if axis == "x":
            lo, hi = (lo[1], lo[0], lo[2]), (hi[1], hi[0], hi[2])
        e = box(tuple(c + v for c, v in zip(center, lo)), tuple(c + v for c, v in zip(center, hi)), "metal")
        if a:
            e["rotation"] = {"origin": list(center), "axis": axis, "angle": a}
        elements.append(e)
    return elements


def saw():
    textures = {"wood": "timber", "beam": "timber_frame", "metal": "iron_metal"}
    body = [box((0, 0, 9.5), (16, 16, 16), "beam", cull=True), box((0, 0, 1), (6, 13, 9.5), "wood", cull=True), box((10, 0, 1), (16, 13, 9.5), "wood", cull=True),
            box((6, 0, 1), (10, 0.5, 9.5), "wood")]
    model("saw", textures, body)
    model("saw_item", textures, body + blade((8, 8, 2), "x"))
    model("saw_blade", {"metal": "iron_metal"}, blade((8, 8, 8), "y"))
    blockstate("saw", horizontal_variants("saw"))
    item_from_block("saw", "saw_item")
    block_data("saw", "Saw")
    shaped("saw", ["PPP", " F ", " H "], {"H": ROD, "F": FRAME, "P": "#c:plates/iron"}, FRAME)
    step("saw", "timber_frame", "Cutting Edge", "Craft 3 iron plates above a timber frame above a shaft. It cuts a log into 6 planks. With a tree in front of its blade, it fells the whole tree")


def drill():
    model("drill", {"beam": "timber_frame", "wood": "timber", "metal": "cog_metal"}, [
        box((0, 0, 0), (16, 6, 16), "beam", cull=True), box((2, 6, 2), (14, 8, 14), "metal"),
    ])
    head = [shaft(0, 8)]
    for i, (r, y0, y1) in enumerate(((5, 8, 11), (3.8, 11, 13.5), (2.6, 13.5, 16), (1.4, 16, 18.5), (0.6, 18.5, 20))):
        head.append(box((8 - r, y0, 8 - r), (8 + r, y1, 8 + r), "metal", turn=("y", (0, 22.5, 45, -22.5, 0)[i])))
    model("drill_head", {"metal": "iron_metal"}, head)
    blockstate("drill", all_variants("drill"))
    item_from_block("drill", "drill", "drill_head")
    block_data("drill", "Drill")
    shaped("drill", [" P ", "PFP", " H "], {"H": ROD, "F": FRAME, "P": "#c:plates/bronze"}, FRAME)
    step("drill", "timber_frame", "Boring Work", "Craft a timber frame with 3 bronze plates around it and a shaft below. It breaks the block in front of it again and again. It needs 24 power")


def belt():
    for name, top in (("belt", "belt"), ("belt_moving", "belt_moving")):
        e = box((0, 5, 0), (16, 11, 16), "side", "top")
        for d in ("north", "south"):
            e["faces"][d] = {"uv": [0, 0, 16, 6], "texture": "#top"}
        for d in ("east", "west"):
            e["faces"][d]["uv"] = [0, 0, 16, 6]
        model(name, {"top": top, "side": "wheel_beam"}, [e])
    states = {}
    for moving, name in (("false", "belt"), ("true", "belt_moving")):
        states |= {f"{k},moving={moving}": v for k, v in horizontal_variants(name).items()}
    blockstate("belt", states)
    item_from_block("belt", "belt")
    block_data("belt", "Belt")
    shaped("belt", ["LLL", "H H"], {"L": ["minecraft:leather", "minecraft:dried_kelp"], "H": ROD}, ROD, 4)
    step("belt", "shaft", "Conveyor Belter", "Craft 3 leather or dried kelp above 2 shafts. A shaft in the side of a belt turns the whole row, and it carries items, animals and you")


def hatch():
    e = box((1, 0, 1), (15, 5, 15), "metal")
    e["faces"]["down"] = {"uv": [0, 0, 16, 16], "texture": "#opening"}
    model("hatch", {"metal": "cog_metal", "opening": "hatch_opening", "dark": "timber_frame"}, [
        e, box((3, 5, 3), (13, 10, 13), "metal"), box((5, 10, 5), (11, 16, 11), "metal"), box((4.5, 13, 4.5), (11.5, 14.5, 11.5), "dark"),
    ])
    blockstate("hatch", all_variants("hatch"))
    item_from_block("hatch")
    block_data("hatch", "Hatch", "pickaxe")
    shapeless("hatch", ["minecraft:hopper", "#c:plates/bronze"], "#c:plates/bronze", 2)
    step("hatch", "belt", "Down the Hatch", "Craft a hopper with a bronze plate. It takes items from behind it, off a belt or out of a chest or machine, and passes them on in front")


def tapper():
    textures = {"metal": "cog_metal", "bowl": "timber", "sap": "sap"}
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
    block_data("tapper", "Tapper", "pickaxe")
    write(D / "tags/block/tappable.json", {"values": ["minecraft:spruce_log", "minecraft:spruce_wood"]})
    shaped("tapper", ["I I", " B "], {"I": "#c:ingots/bronze", "B": "minecraft:bowl"}, "#c:ingots/bronze")
    flat_item("sap")
    flat_item("rubber")
    smelt("rubber", M + "sap", "rubber", 0.1)
    step("tapper", "bronze_ingot", "Tapping In", "Craft a bowl below 2 bronze ingots. Hang it on the side of a spruce log, and it collects sap by itself")
    step("rubber", "tapper", "Bounce Back", "Take sap out of a tapper and smelt it. You will need rubber for cables", icon="rubber")


def smelt(out, source, name, experience):
    for kind, time in (("smelting", 200), ("blasting", 100)):
        recipe(f"{name}_{kind}", {"type": f"minecraft:{kind}", "category": "misc", "group": out.split(":")[-1], "ingredient": source,
                                  "result": result(out), "experience": experience, "cookingtime": time}, source)


def work(kind, name, out, count=1, bonus=0, time=0, **ingredients):
    """A recipe of a machine. Every ingredient is name=(what, count) or name=what."""
    data = {"type": M + kind, "ingredients": []}
    for what in ingredients.values():
        what, n = what if isinstance(what, tuple) else (what, 1)
        data["ingredients"].append({"ingredient": what, **({"count": n} if n > 1 else {})})
    data["result"] = result(out, count)
    if bonus:
        data["bonus_chance"] = bonus
    if time:
        data["time"] = time
    write(D / f"recipe/{kind}/{name}.json", data)


def machine_recipes():
    for metal in ("iron", "copper", "gold", "tin"):
        work("milling", f"{metal}_dust", f"{metal}_dust", bonus=0.25, a=f"#c:raw_materials/{metal}")
    work("milling", "coal_dust", "coal_dust", a="minecraft:coal")
    work("milling", "flour", "flour", a="minecraft:wheat")

    flat_item("gold_plate")
    tag("item/plates/gold", M + "gold_plate")
    tag("item/plates", "#c:plates/gold")
    for metal in ("bronze", "iron", "copper", "gold"):
        work("pressing", f"{metal}_plate", f"{metal}_plate", time=80, a=f"#c:ingots/{metal}")
    shapeless("gold_plate", ["#c:ingots/gold"] * 2 + [M + "forge_hammer"], M + "forge_hammer")
    packed = {"coal": "coal_block", "redstone": "redstone_block", "lapis_lazuli": "lapis_block", "diamond": "diamond_block", "emerald": "emerald_block",
              "raw_iron": "raw_iron_block", "raw_copper": "raw_copper_block", "raw_gold": "raw_gold_block", "wheat": "hay_block", "slime_ball": "slime_block",
              "dried_kelp": "dried_kelp_block", "bone_meal": "bone_block", "iron_nugget": "iron_ingot", "gold_nugget": "gold_ingot"}
    for small, big in packed.items():
        work("pressing", big, "minecraft:" + big, time=80, a=("minecraft:" + small, 9))
    for small, big in {"snowball": "snow_block", "clay_ball": "clay", "honeycomb": "honeycomb_block", "glowstone_dust": "glowstone", "quartz": "quartz_block"}.items():
        work("pressing", big, "minecraft:" + big, time=80, a=("minecraft:" + small, 4))

    work("mixing", "bronze_blend", "bronze_blend", 4, bonus=0.25, a=("#c:dusts/copper", 3), b="#c:dusts/tin")
    work("mixing", "bronze_blend_from_raw", "bronze_blend", 4, a=("#c:raw_materials/copper", 3), b="#c:raw_materials/tin")
    flat_item("dough")
    work("mixing", "dough", "dough", 3, a=(M + "flour", 2), b="minecraft:sugar")
    for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
        recipe(f"bread_from_dough_{kind}", {"type": f"minecraft:{kind}", "category": "food", "ingredient": M + "dough", "result": result("minecraft:bread"),
                                            "experience": 0.2, "cookingtime": time}, M + "dough")
    dyes = {"orange": "red yellow", "purple": "red blue", "green": "blue yellow", "pink": "red white", "gray": "black white", "light_gray": "gray white",
            "light_blue": "blue white", "lime": "green white", "cyan": "green blue", "magenta": "purple pink"}
    for color, parts in dyes.items():
        a, b = (f"minecraft:{p}_dye" for p in parts.split())
        work("mixing", f"{color}_dye", f"minecraft:{color}_dye", 3, a=a, b=b)
    step("dough", "flour", "On a Roll", "Mix 2 flour with sugar to get 3 dough. Each one bakes into a whole bread")

    for wood in "oak spruce birch jungle acacia dark_oak mangrove cherry pale_oak poplar".split():
        work("sawing", f"{wood}_planks", f"minecraft:{wood}_planks", 6, time=60, a=f"#minecraft:{wood}_logs")
    work("sawing", "crimson_planks", "minecraft:crimson_planks", 6, time=60, a="#minecraft:crimson_stems")
    work("sawing", "warped_planks", "minecraft:warped_planks", 6, time=60, a="#minecraft:warped_stems")
    work("sawing", "bamboo_planks", "minecraft:bamboo_planks", 3, time=60, a="#minecraft:bamboo_blocks")
    work("sawing", "sticks", "minecraft:stick", 3, time=30, a="#minecraft:planks")


def steam(*args, **kwargs):
    step(*args, tab="steam", **kwargs)


def steam_tab():
    write(D / "advancement/steam/root.json", {
        "criteria": {"joined": {"trigger": "minecraft:tick"}},
        "display": {
            "icon": {"id": M + "boiler_casing"},
            "title": {"translate": "advancements.bigfatmod.steam.root.title"},
            "description": {"translate": "advancements.bigfatmod.steam.root.description"},
            "background": "bigfatmod:gui/advancements/backgrounds/steam",
            "show_toast": False, "announce_to_chat": False,
        },
    })
    LANG["advancements.bigfatmod.steam.root.title"] = "The Big Fat Mod: Steam"
    LANG["advancements.bigfatmod.steam.root.description"] = "Heat makes steam, and steam turns everything"


BRICKS = "minecraft:bricks"
PIPE, STEEL, STEEL_PLATE = M + "fluid_pipe", "#c:ingots/steel", "#c:plates/steel"


def steel():
    flat_item("steel_ingot")
    flat_item("steel_plate")
    for kind in ("ingots", "plates"):
        tag(f"item/{kind}/steel", f"{M}steel_{kind[:-1]}")
        tag(f"item/{kind}", f"#c:{kind}/steel")
    shapeless("steel_plate", [STEEL] * 2 + [M + "forge_hammer"], STEEL)
    work("pressing", "steel_plate", "steel_plate", time=80, a=STEEL)
    model("steel_frame", {"all": "steel_frame"}, [box((0, 0, 0), (16, 16, 16), "all", cull=True)])
    blockstate("steel_frame", {"": variant("steel_frame")})
    item_from_block("steel_frame")
    block_data("steel_frame", "Steel Frame", "pickaxe")
    shaped("steel_frame", [" P ", "PFP", " P "], {"P": STEEL_PLATE, "F": FRAME}, STEEL_PLATE)
    steam("steel_ingot", "crucible", "Nerves of Steel", "Put coal dust in a crucible first and iron ingots next to it, or the iron melts on its own. Then cast the steel as ingots")
    steam("steel_plate", "steel_ingot", "Plated", "Cast steel as a plate, press a steel ingot, or hammer two of them")
    steam("steel_frame", "steel_plate", "Frame by Frame", "Craft a timber frame with 4 steel plates around it")


def melt(name, metal, count=1, time=100, **ingredients):
    data = {"type": M + "melting", "ingredients": []}
    for what in ingredients.values():
        what, n = what if isinstance(what, tuple) else (what, 1)
        data["ingredients"].append({"ingredient": what, **({"count": n} if n > 1 else {})})
    data |= {"metal": M + "molten_" + metal, "ingots": count, "time": time}
    write(D / f"recipe/melting/{name}.json", data)


def cast(metal, mould, out, ingots=1, time=60):
    write(D / f"recipe/casting/{metal}_{mould}.json", {
        "type": M + "casting", "metal": M + "molten_" + metal, "ingots": ingots, "mould": mould, "result": result(out), "time": time,
    })


def metal_recipes():
    for metal in ("iron", "copper", "gold", "tin", "bronze", "steel"):
        LANG[f"fluid.bigfatmod.molten_{metal}"] = f"Molten {metal.title()}"
        melt(f"{metal}_ingot", metal, a=f"#c:ingots/{metal}")
        if metal != "tin":
            melt(f"{metal}_plate", metal, a=f"#c:plates/{metal}")
            cast(metal, "plate", f"{metal}_plate")
        if metal not in ("bronze", "steel"):
            melt(f"raw_{metal}", metal, a=f"#c:raw_materials/{metal}")
            melt(f"{metal}_dust", metal, a=f"#c:dusts/{metal}")
        cast(metal, "ingot", f"{'minecraft:' if metal in ('iron', 'copper', 'gold') else ''}{metal}_ingot")
    melt("bronze_gear", "bronze", 2, a=GEAR)
    cast("bronze", "gear", "bronze_gear", 2, 100)
    melt("steel", "steel", a="#c:ingots/iron", b="#c:dusts/coal")
    melt("steel_from_dust", "steel", a="#c:dusts/iron", b="#c:dusts/coal")
    melt("bronze", "bronze", 4, 200, a=("#c:ingots/copper", 3), b="#c:ingots/tin")
    melt("bronze_from_dust", "bronze", 4, 200, a=("#c:dusts/copper", 3), b="#c:dusts/tin")
    LANG["fluid.bigfatmod.steam"] = "Steam"


def firebox():
    for name, front in (("firebox", "firebox_front"), ("firebox_lit", "firebox_front_lit")):
        e = box((0, 0, 0), (16, 16, 16), "side", "end", cull=True)
        e["faces"]["north"]["texture"] = "#front"
        model(name, {"side": "firebox_side", "end": "steel_metal", "front": front}, [e])
    blockstate("firebox", {f"{k},lit={lit}": v for lit, n in (("false", "firebox"), ("true", "firebox_lit")) for k, v in horizontal_variants(n).items()})
    item_from_block("firebox")
    block_data("firebox", "Firebox", "pickaxe")
    shaped("firebox", ["PBP", "BFB", "PBP"], {"P": "#c:plates/bronze", "B": BRICKS, "F": "minecraft:furnace"}, "#c:plates/bronze")
    steam("firebox", "root", "Feel the Burn", "Craft a furnace with 4 brick blocks and 4 bronze plates around it. It heats a boiler or a crucible on top of it, and only burns when they need heat")


def boiler():
    for part in ("loose", "bottom", "middle", "top"):
        end = "boiler_loose" if part == "loose" else "iron_metal"
        model("boiler_" + part, {"side": "boiler_" + part, "end": end}, [box((0, 0, 0), (16, 16, 16), "side", "end", cull=True)])
    blockstate("boiler_casing", {f"part={p}": variant("boiler_" + p) for p in ("loose", "bottom", "middle", "top")})
    item_from_block("boiler_casing", "boiler_loose")
    block_data("boiler_casing", "Boiler Casing", "pickaxe")
    shaped("boiler_casing", ["BIB", "I I", "BIB"], {"B": "#c:plates/bronze", "I": "#c:plates/iron"}, "#c:plates/bronze", 4)
    steam("boiler_casing", "firebox", "Boiling Point", "Craft 4 bronze and 4 iron plates in a ring. Build a solid block of them, 3 by 3 and 2 to 5 tall, with fireboxes underneath. Fill it with water")


def pipes():
    model("fluid_pipe", {"metal": "copper_metal"}, [box((5, 5, 5), (11, 11, 11), "metal")])
    model("fluid_pipe_arm", {"metal": "copper_metal"}, [box((5.5, 11, 5.5), (10.5, 14, 10.5), "metal", skip=("down", "up")), box((5, 14, 5), (11, 16, 11), "metal")])
    model("fluid_pipe_item", {"metal": "copper_metal"}, [box((5.5, 2, 5.5), (10.5, 14, 10.5), "metal"), box((5, 0, 5), (11, 2, 11), "metal"), box((5, 14, 5), (11, 16, 11), "metal")])
    write(A / "blockstates/fluid_pipe.json", {"multipart": [
        {"apply": variant("fluid_pipe")}, *({"when": {d: "true"}, "apply": variant("fluid_pipe_arm", **turn)} for d, turn in UP_FIRST.items()),
    ]})
    item_from_block("fluid_pipe", "fluid_pipe_item")
    block_data("fluid_pipe", "Fluid Pipe", "pickaxe")
    shaped("fluid_pipe", ["PPP"], {"P": "#c:plates/copper"}, "#c:plates/copper", 6)
    steam("fluid_pipe", "root", "Series of Tubes", "Craft 3 copper plates in a row. Pipes carry water, steam and molten metal, and join up by themselves")

    for name, wheel, turned in (("valve", "cog_metal", False), ("valve_closed", "valve_closed", True)):
        rim = [((4.5, 4.5), (11.5, 5.5)), ((4.5, 10.5), (11.5, 11.5)), ((4.5, 5.5), (5.5, 10.5)), ((10.5, 5.5), (11.5, 10.5)), ((7.5, 5.5), (8.5, 10.5))]
        parts = [box((5.5, 0, 5.5), (10.5, 16, 10.5), "metal"), box((5, 0, 5), (11, 2, 11), "metal"), box((5, 14, 5), (11, 16, 11), "metal"),
                 box((4.5, 5, 4.5), (11.5, 11, 11.5), "body"), box((7.5, 7.5, 2), (8.5, 8.5, 4.5), "body")]
        parts += [box((x0, y0, 1.5), (x1, y1, 2.5), "wheel", turn=("z", 45) if turned else None) for (x0, y0), (x1, y1) in rim]
        model(name, {"metal": "copper_metal", "body": "iron_metal", "wheel": wheel}, parts)
    blockstate("valve", {f"{k},open={o}": v for o, n in (("true", "valve"), ("false", "valve_closed")) for k, v in axis_variants(n).items()})
    item_from_block("valve")
    block_data("valve", "Valve", "pickaxe")
    shapeless("valve", [PIPE, "minecraft:lever"], PIPE)
    steam("valve", "fluid_pipe", "Turn It Off", "Craft a fluid pipe with a lever. Right-click or a redstone signal closes it")

    model("pump", {"wood": "timber", "beam": "timber_frame", "metal": "copper_metal", "iron": "iron_metal"}, [
        box((2, 3, 2), (14, 13, 14), "beam"), box((5, 13, 5), (11, 16, 11), "metal"), box((3.5, 13, 3.5), (12.5, 14, 12.5), "iron"),
        box((3, 0, 3), (13, 3, 13), "iron"), box((4.5, 4.5, 1), (11.5, 11.5, 15), "iron"), box((1, 4.5, 4.5), (15, 11.5, 11.5), "iron"),
    ])
    blockstate("pump", all_variants("pump"))
    item_from_block("pump")
    block_data("pump", "Pump", "pickaxe")
    shaped("pump", [" P ", "GF ", " P "], {"P": PIPE, "F": FRAME, "G": GEAR}, PIPE)
    steam("pump", "fluid_pipe", "Under the Pump", "Craft a timber frame between 2 fluid pipes, with a bronze gear beside it. It takes from a water source, a tank or a pipe behind it, and uses 4 power")

    textures = {"frame": "copper_metal", "glass": "tank_glass"}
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
    block_data("tank", "Tank", "pickaxe")
    shaped("tank", ["PGP", "G G", "PGP"], {"P": "#c:plates/copper", "G": "minecraft:glass"}, "#c:plates/copper")
    steam("tank", "fluid_pipe", "Think Tank", "Craft 4 glass and 4 copper plates in a ring. Each tank holds 8 buckets, and tanks on top of each other become one")


def crucible():
    walls = [box((1, 0, 1), (15, 3, 15), "iron"), box((1, 3, 1), (15, 14, 3), "brick"), box((1, 3, 13), (15, 14, 15), "brick"), box((1, 3, 3), (3, 14, 13), "brick"), box((13, 3, 3), (15, 14, 13), "brick")]
    rim = [box((0.5, 14, 0.5), (15.5, 15, 3), "iron"), box((0.5, 14, 13), (15.5, 15, 15.5), "iron"), box((0.5, 14, 3), (3, 15, 13), "iron"), box((13, 14, 3), (15.5, 15, 13), "iron")]
    spouts = [box((6, 4, 0), (10, 7, 1), "iron"), box((6, 4, 15), (10, 7, 16), "iron"), box((0, 4, 6), (1, 7, 10), "iron"), box((15, 4, 6), (16, 7, 10), "iron")]
    model("crucible", {"brick": "firebox_side", "iron": "steel_metal"}, walls + rim + spouts)
    blockstate("crucible", {"": variant("crucible")})
    item_from_block("crucible")
    block_data("crucible", "Crucible", "pickaxe")
    shaped("crucible", ["P P", "BCB", "BBB"], {"P": "#c:plates/iron", "B": BRICKS, "C": "minecraft:cauldron"}, "#c:plates/iron")
    steam("crucible", "firebox", "Meltdown", "Craft a cauldron with 5 brick blocks around it and an iron plate in both top corners. Put it on a firebox to melt metal")

    model("casting_table", {"brick": "firebox_side", "stone": "millstone_stone"}, [
        box((0, 0, 0), (16, 3, 16), "brick", cull=True), box((2, 3, 2), (14, 7, 14), "brick"), box((0, 7, 0), (16, 9, 16), "stone"),
        box((0, 9, 0), (16, 12, 3), "stone"), box((0, 9, 13), (16, 12, 16), "stone"), box((0, 9, 3), (3, 12, 13), "stone"), box((13, 9, 3), (16, 12, 13), "stone"),
    ])
    blockstate("casting_table", {"": variant("casting_table")})
    item_from_block("casting_table")
    block_data("casting_table", "Casting Table", "pickaxe")
    shaped("casting_table", ["BSB", "B B"], {"B": BRICKS, "S": "minecraft:smooth_stone_slab"}, BRICKS)
    steam("casting_table", "crucible", "Cast Away", "Craft a smooth stone slab between 4 brick blocks. Put it beside a crucible or on a pipe, and choose an ingot, a plate or a gear")


def steam_machines():
    model("steam_engine", {"steel": "steel_frame", "iron": "steel_metal", "bronze": "cog_metal", "copper": "copper_metal"}, [
        box((1, 0, 1), (15, 7, 15), "steel"), box((3, 7, 3), (13, 9, 13), "iron"),
        box((0, 1, 5), (16, 5, 11), "copper"), box((5, 1, 0), (11, 5, 16), "copper"),
        box((1, 7, 1), (3.5, 15, 3.5), "bronze"), box((12.5, 7, 12.5), (15, 15, 15), "bronze"),
    ])
    wheel = [box((7.9 - 1.9, 8, 6), (10, 12.6, 10), "iron")]
    for i, a in enumerate((0, 45, 90, -45)):
        t = i * 0.015
        wheel.append(box((1.6, 10 - t, 5.4), (14.4, 12 + t, 10.6), "iron", turn=("y", a)))
    model("steam_engine_wheel", {"iron": "cog_metal"}, wheel)
    blockstate("steam_engine", all_variants("steam_engine"))
    item_from_block("steam_engine", "steam_engine", "steam_engine_wheel", "shaft")
    block_data("steam_engine", "Steam Engine", "pickaxe")
    shaped("steam_engine", ["PHP", "IFI", " P "], {"P": STEEL_PLATE, "H": ROD, "I": PIPE, "F": FRAME}, STEEL_PLATE)
    steam("steam_engine", "steel_plate", "Full Steam Ahead", "Craft a timber frame with a shaft above it, a fluid pipe on both sides, and 3 steel plates. It gives 256 power, and needs 2 fireboxes under its boiler", frame="goal")

    posts = [box((x, 3, z), (x + 2.5, 13, z + 2.5), "iron") for x in (0.5, 13) for z in (0.5, 13)]
    model("steam_hammer", {"steel": "steel_frame", "iron": "steel_metal", "bronze": "cog_metal"}, [
        box((0, 0, 0), (16, 3, 16), "steel", cull=True), box((4, 3, 4), (12, 5, 12), "iron"), *posts, box((0, 13, 0), (16, 16, 16), "steel", cull=True), box((5, 12, 5), (11, 13, 11), "bronze"),
    ])
    model("steam_hammer_head", {"iron": "steel_metal", "bronze": "cog_metal"}, [box((6.5, 11, 6.5), (9.5, 15, 9.5), "bronze"), box((4, 9, 4), (12, 12, 12), "iron")])
    blockstate("steam_hammer", {"": variant("steam_hammer")})
    item_from_block("steam_hammer", "steam_hammer", "steam_hammer_head")
    block_data("steam_hammer", "Steam Hammer", "pickaxe")
    shaped("steam_hammer", ["ISI", "IFI"], {"I": STEEL, "S": "minecraft:piston", "F": M + "steel_frame"}, STEEL)
    steam("steam_hammer", "steel_frame", "Hammer Time", "Craft a steel frame with a piston above it and 4 steel ingots at their sides. One strike presses a whole stack, and uses 2 buckets of steam", frame="goal")


def steam_age():
    steam_tab()
    firebox()
    boiler()
    pipes()
    crucible()
    steel()
    metal_recipes()
    steam_machines()
    LANG.update({
        "message.bigfatmod.pump.idle": "Turning, but it has nothing to pump or nowhere to put it",
        "message.bigfatmod.tank": "%s: %s of %s buckets",
        "message.bigfatmod.tank.empty": "Empty, with room for %s buckets",
        "message.bigfatmod.boiler.loose": "A boiler is a solid block of casings, 3 by 3 and 2 to 5 tall, that touches no other casings",
        "message.bigfatmod.steam_engine.no_steam": "Needs more steam",
        "gui.bigfatmod.buckets": "%s buckets",
        "gui.bigfatmod.ingots": "%s ingots",
        "gui.bigfatmod.metal_amount": "Ingots of metal: %s",
        "gui.bigfatmod.empty": "Empty",
        "gui.bigfatmod.pour_away": "Throw the metal away",
        "gui.bigfatmod.mould.ingot": "Cast ingots: 1 ingot of metal each",
        "gui.bigfatmod.mould.plate": "Cast plates: 1 ingot of metal each",
        "gui.bigfatmod.mould.gear": "Cast gears: 2 ingots of bronze each",
        "gui.bigfatmod.boiler.making": "Steam: %s buckets a second",
        "gui.bigfatmod.firebox.0": "Nothing above needs heat",
        "gui.bigfatmod.firebox.1": "Needs fuel",
        "gui.bigfatmod.firebox.2": "Burning",
        "container.bigfatmod.boiler": "Boiler",
        "gui.bigfatmod.boiler.unfinished": "Not a full boiler yet",
        "gui.bigfatmod.boiler.0": "Needs lit fireboxes",
        "gui.bigfatmod.boiler.1": "Needs water",
        "gui.bigfatmod.boiler.2": "Full of steam",
        "gui.bigfatmod.crucible.0": "Nothing to melt",
        "gui.bigfatmod.crucible.1": "Needs a lit firebox",
        "gui.bigfatmod.crucible.2": "Melting",
        "gui.bigfatmod.crucible.3": "Full",
        "gui.bigfatmod.crucible.4": "Holds other metal",
        "gui.bigfatmod.casting_table.0": "Needs metal",
        "gui.bigfatmod.casting_table.1": "Cooling",
        "gui.bigfatmod.casting_table.2": "Output is full",
        "gui.bigfatmod.casting_table.3": "No such shape",
        "gui.bigfatmod.steam_hammer.0": "Nothing to press",
        "gui.bigfatmod.steam_hammer.1": "Needs steam",
        "gui.bigfatmod.steam_hammer.2": "Working",
        "gui.bigfatmod.steam_hammer.3": "No room or items",
    })


def main():
    cogs()
    clutch()
    windmill()
    model("half_shaft", SHAFT, [shaft(0, 8)])
    machine_recipes()
    press()
    mixer()
    saw()
    drill()
    belt()
    hatch()
    tapper()
    step("all_plates", "plate", "Full Plate", "Make a bronze, an iron, a copper and a gold plate", ["bronze_plate", "iron_plate", "copper_plate", "gold_plate"], "copper_plate", "goal")
    steam_age()
    machines = ("hand_crank water_wheel windmill_hub windmill_sail shaft small_cog large_cog gearbox clutch millstone press mixer saw drill belt hatch tapper "
                "firebox boiler_casing fluid_pipe valve pump tank crucible casting_table steam_engine steam_hammer").split()
    materials = "gold_plate rubber sap dough flour bronze_blend steel_ingot steel_plate steel_frame".split()
    # For the tooltips of the quality of life part.
    tag("item/category/machine", *[M + m for m in machines], ns="bigfatmod")
    tag("item/category/material", *[M + m for m in materials], ns="bigfatmod")
    tag("item/tier/uncommon", *[M + m for m in machines], ns="bigfatmod")
    LANG.update({
        "gui.bigfatmod.not_turning.hint.behind": "Needs a turning shaft or crank behind it",
        "gui.bigfatmod.jammed": "Jammed",
        "gui.bigfatmod.jammed.hint": "The cogs work against each other, or would turn something faster than 256 RPM",
        "message.bigfatmod.turning": "Turning at %s RPM, using %s of %s power",
        "message.bigfatmod.overloaded": "Overloaded: needs %s power, but only gets %s",
        "message.bigfatmod.clutch.released": "Let go by a redstone signal",
        "message.bigfatmod.windmill.blocked": "A block is in the way of the sails",
        "message.bigfatmod.windmill.sails": "Has %s of the %s sails it needs. Build them out from its four sides",
    })
    write(A / "lang/en_us.json", LANG)


if __name__ == "__main__":
    main()
