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


def main():
    cogs()
    clutch()
    windmill()
    LANG.update({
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
