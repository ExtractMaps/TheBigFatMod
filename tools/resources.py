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


def step(name, parent, title, description, items=None, icon=None, frame=None):
    """One step of the technology tab. With several items, all of them are needed."""
    criteria = {
        i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": M + i}]}} for i in items or [name]
    }
    display = {
        "icon": {"id": M + (icon or (items or [name])[0])},
        "title": {"translate": f"advancements.bigfatmod.technology.{name}.title"},
        "description": {"translate": f"advancements.bigfatmod.technology.{name}.description"},
    }
    if frame:
        display["frame"] = frame
    write(D / f"advancement/technology/{name}.json", {"parent": f"{M}technology/{parent}", "criteria": criteria, "display": display})
    LANG[f"advancements.bigfatmod.technology.{name}.title"] = title
    LANG[f"advancements.bigfatmod.technology.{name}.description"] = description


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
    machines = ("hand_crank water_wheel windmill_hub windmill_sail shaft small_cog large_cog gearbox clutch millstone press mixer saw drill belt hatch tapper").split()
    materials = "gold_plate rubber sap dough flour bronze_blend".split()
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
