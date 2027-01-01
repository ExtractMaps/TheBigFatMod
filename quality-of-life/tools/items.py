"""Draws the items and blocks and writes their models, recipes, loot tables, tags and names.

Run from the quality-of-life folder: python3 tools/items.py
"""
import json
import random
from pathlib import Path

from PIL import Image

R = Path("src/main/resources")
A = R / "assets/bigfatmod"
D = R / "data/bigfatmod"
M = "bigfatmod:"
LANG_FILE = A / "lang/en_us.json"
LANG = json.loads(LANG_FILE.read_text())

# from dark to light
RAMPS = {
    "copper": ("5c2b1e", "9a4b32", "c96c4b", "e99b72", "ffd0a8"),
    "gold": ("6b3f0a", "b0740f", "e8b020", "ffdf5a", "fffbc0"),
    "bronze": ("43280f", "7a4d1f", "ad7433", "d6a255", "f6d899"),
    "steel": ("23282f", "454d58", "6f7a87", "a0acb9", "dbe4ec"),
    "iron": ("3a3a3a", "6d6d6d", "a0a0a0", "d0d0d0", "ffffff"),
    "diamond": ("0f4f56", "1f8f97", "3fd0cf", "8ff5ec", "e9fffc"),
    "amethyst": ("3a1e63", "6b3fa8", "9a6bdc", "cfa5ff", "f8e6ff"),
    "emerald": ("0a4a22", "128a3e", "25c95f", "7df5a0", "e4ffec"),
    "string": ("4a4138", "83776a", "b8ac9b", "ddd4c5", "f5efe4"),
    "leather": ("3a2012", "5e3620", "82502f", "a66c42", "c98f60"),
    "red_leather": ("2f1310", "54231c", "7a362a", "9c4f3d", "c0745c"),
    "slate_leather": ("171c24", "2a323e", "404b5a", "5a6878", "7f8fa0"),
    "stone": ("3c3d41", "5c5e63", "7b7d82", "9a9ca1", "bcbec2"),
    "dark_stone": ("24262d", "383b45", "4f535f", "6a6f7d", "8d93a2"),
    "red_cloth": ("541314", "832020", "ab3030", "cf4b44", "e97b6c"),
    "green_cloth": ("1b3a1c", "2b5a2a", "3f7c3b", "5b9f54", "86c47b"),
    "blue_cloth": ("142a4f", "1f4278", "2f5fa3", "4b82c6", "82b0e4"),
}


def rgb(code, alpha=255):
    return tuple(bytes.fromhex(code)) + (alpha,)


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def save(img, path):
    path = A / f"textures/{path}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def tag(path, *values, ns="bigfatmod"):
    """Adds to a tag, keeping what is already there."""
    file = R / f"data/{ns}/tags/{path}.json"
    old = json.loads(file.read_text())["values"] if file.exists() else []
    write(file, {"values": old + [v for v in values if v not in old]})


# ---- trinkets: 0 to 4 are the metal or leather, a to e the gem or buckle

RING = """
................
................
......0000......
.....0cdeb0.....
.....0bcdb0.....
......0bb0......
....00344200....
...0343001230...
..0340....0120..
..030......020..
..030......020..
..0320....0110..
...0221001110...
....00211100....
......0000......
................
"""
BAND = """
................
................
................
.....000000.....
...0034443200...
..034400002320..
..0340....0120..
.0340......0120.
.030........020.
.0320......0110.
..0320....0110..
..022100001110..
...0022211100...
.....000000.....
................
................
"""
NECKLACE = """
................
...00......00...
..03.0....0.20..
.03..........20.
.0............0.
.03..........20.
..0..........0..
..03........20..
...0........0...
...03......20...
....03.00.20....
.....00cd00.....
.....0cedb0.....
.....0bdcb0.....
......0bb0......
.......00.......
"""
BELT = """
................
................
................
................
....00000000....
..003333333300..
.03322222222330.
.0210000000012.0
.01.00dddd00.100
.0210deeeecb0120
.0322d0000cb2210
..011d0220cb110.
...00bccccba00..
.....0bbbb0.....
......0000......
................
"""
ICONS = {"ring": BAND, "necklace": NECKLACE, "belt": BELT}


def draw(rows, main, extra=None):
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows.strip().split("\n")):
        for x, ch in enumerate(row):
            if ch in "01234":
                img.putpixel((x, y), rgb(RAMPS[main][int(ch)]))
            elif ch != ".":
                img.putpixel((x, y), rgb(RAMPS[extra or main]["abcde".index(ch)]))
    return img


def trinket(name, title, effect, rows, main, extra=None):
    save(draw(rows, main, extra), f"item/{name}")
    write(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": M + "item/" + name}})
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": M + "item/" + name}})
    LANG[f"item.bigfatmod.{name}"] = title
    LANG[f"item.bigfatmod.{name}.effect"] = effect


BACK_ICON = """
................
......0000......
.....0....0.....
....00000000....
...0000000000...
...0000000000...
...0........0...
...0000..0000...
..00000..00000..
..00000000000...
..00.000000.00..
..00.0....0.00..
..00.0....0.00..
...0.000000.0...
....00000000....
................
"""


def slot_icons():
    for name, rows in {**ICONS, "back": BACK_ICON}.items():
        img = Image.new("RGBA", (16, 16))
        for y, row in enumerate(rows.strip().split("\n")):
            for x, ch in enumerate(row[:16]):
                if ch != ".":
                    img.putpixel((x, y), rgb("5a5a5a"))
        save(img, f"gui/sprites/container/slot/{name}")


# ---- block textures

def surface(ramp, seed, spots=0.3, size=16):
    """A plain surface with soft patches."""
    rand = random.Random(seed)
    img = Image.new("RGBA", (size, size), rgb(RAMPS[ramp][2]))
    for _ in range(int(size * size * spots / 3)):
        x, y, shade = rand.randrange(size), rand.randrange(size), rand.choice((1, 3))
        for i in range(rand.randint(2, 4)):
            img.putpixel(((x + i) % size, y), rgb(RAMPS[ramp][shade]))
    return img


def line(img, points, color):
    for x, y in points:
        img.putpixel((x, y), color)


def leather(ramp, name):
    img = surface(ramp, name, 0.12)
    dark, light = rgb(RAMPS[ramp][1]), rgb(RAMPS[ramp][3])
    for i in range(16):
        img.putpixel((i, 15), dark)
        if i % 3 != 2:  # stitches
            img.putpixel((i, 13), light)
    save(img, f"block/{name}")


def strap(ramp, name):
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), rgb(RAMPS[ramp][1 if (x + y) % 5 else 0]))
    save(img, f"block/{name}")


def metal(ramp, name):
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), rgb(RAMPS[ramp][4 if (x + y) % 8 == 0 else 3 if (x + y) % 8 < 3 else 2]))
    save(img, f"block/{name}")


def cloth(ramp, name):
    img = surface(ramp, name, 0.2)
    for x in (3, 4, 11, 12):  # two belts around the roll
        for y in range(16):
            img.putpixel((x, y), rgb(RAMPS["leather"][1 if x % 2 else 2]))
    save(img, f"block/{name}")


def roll_end(ramp, name):
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            ring = int(max(abs(x - 7.5), abs(y - 7.5)))
            img.putpixel((x, y), rgb(RAMPS[ramp][(3, 1, 3, 1)[ring // 2]]))
    save(img, f"block/{name}")


ENGRAVING = """
................
................
.......xx.......
.......xx.......
.....xxxxxx.....
.......xx.......
.......xx.......
.......xx.......
................
....xxxxxxxx....
................
.....xxxxxx.....
................
................
................
................
"""
RUNES = """
................
.......x........
......x.x.......
.....x...x......
......x.x.......
.......x........
.......x........
................
.....x...x......
.....xx.xx......
.....x.x.x......
.....x...x......
................
......xxx.......
.......x........
................
"""


def carve(img, rows, color, shade=None):
    for y, row in enumerate(rows.strip().split("\n")):
        for x, ch in enumerate(row):
            if ch == "x":
                img.putpixel((x, y), color)
                if shade and y < 15 and rows.strip().split("\n")[y + 1][x] != "x":
                    img.putpixel((x, y + 1), shade)
    return img


def block_textures():
    stone = surface("stone", "grave", 0.5)
    save(stone, "block/gravestone")
    dirt = surface("dark_stone", "base", 0.6)
    save(dirt, "block/gravestone_base")
    save(carve(stone.copy(), ENGRAVING, rgb(RAMPS["stone"][0]), rgb(RAMPS["stone"][4])), "block/gravestone_front")
    save(carve(stone.copy(), ENGRAVING, rgb("7ff0e0"), rgb("2f8f92")), "block/gravestone_front_filled")

    pillar = surface("dark_stone", "way", 0.4)
    save(pillar, "block/waystone")
    brick = surface("stone", "brick", 0.3)
    for i in range(16):
        for y in (0, 8):
            brick.putpixel((i, y), rgb(RAMPS["stone"][1]))
        brick.putpixel((4 if i < 8 else 12, i), rgb(RAMPS["stone"][1]))
    save(brick, "block/waystone_base")
    frames = ["5b3a94", "7d54bd", "a77be8", "cfa5ff", "f0dcff", "cfa5ff", "a77be8", "7d54bd"]
    sheet = Image.new("RGBA", (16, 16 * len(frames)))
    for i, color in enumerate(frames):
        sheet.paste(carve(pillar.copy(), RUNES, rgb(color)), (0, 16 * i))
    save(sheet, "block/waystone_runes")
    write(A / "textures/block/waystone_runes.png.mcmeta", {"animation": {"frametime": 6, "interpolate": True}})
    crystal = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            crystal.putpixel((x, y), rgb(RAMPS["amethyst"][(3, 2, 4, 3, 2, 1)[(x + y // 2) % 6]]))
    save(crystal, "block/waystone_crystal")


# ---- models

def box(a, b, tex, end=None, front=None, turn=None, glow=0, whole=False):
    """A box whose textures continue across its faces. whole: every face shows its whole texture."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    uv = {
        "down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1],
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
        "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
    }
    faces = {}
    for d, (u0, v0, u1, v1) in uv.items():
        # Parts that reach outside the block borrow the texture from inside it.
        du, dv = (-u0 if u0 < 0 else min(0, 16 - u1)), (-v0 if v0 < 0 else min(0, 16 - v1))
        texture = front if d == "north" and front else end if d in ("up", "down") and end else tex
        faces[d] = {"uv": [0, 0, 16, 16] if whole else [u0 + du, v0 + dv, u1 + du, v1 + dv], "texture": "#" + texture}
    element = {"from": list(a), "to": list(b), "faces": faces}
    if turn:
        element["rotation"] = {"origin": [8, 8, 8], "axis": turn[0], "angle": turn[1]}
    if glow:
        element["light_emission"] = glow
    return element


def model(name, textures, elements, display=None):
    textures = {k: M + "block/" + v for k, v in textures.items()}
    textures["particle"] = next(iter(textures.values()))
    data = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        data["display"] = display
    write(A / f"models/block/{name}.json", data)


def item_model(name, block_model=None):
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": M + "block/" + (block_model or name)}})


def backpack(name, title, skin, straps, buckle, roll, plates=False):
    leather(skin, f"{name}_leather")
    strap(straps, f"{name}_strap")
    metal(buckle, f"{name}_metal")
    cloth(roll, f"{name}_roll")
    roll_end(roll, f"{name}_roll_end")
    body = [
        box((3, 0, 6), (13, 11, 11), "leather"),
        box((2.5, 10, 5.5), (13.5, 13, 11.5), "leather"),
        box((4.5, 1, 4), (11.5, 6, 6), "leather"),
        box((1, 1, 7), (3, 6, 10), "leather"),
        box((13, 1, 7), (15, 6, 10), "leather"),
        box((4, 6, 5.2), (5.5, 10.5, 6), "strap"),
        box((10.5, 6, 5.2), (12, 10.5, 6), "strap"),
        box((4, 7, 4.9), (5.5, 8.5, 5.2), "metal"),
        box((10.5, 7, 4.9), (12, 8.5, 5.2), "metal"),
        box((7, 3.5, 3.6), (9, 5, 4), "metal"),
        box((4, 1, 11), (5.5, 11, 11.6), "strap"),
        box((10.5, 1, 11), (12, 11, 11.6), "strap"),
    ]
    roll_box = box((1.5, 13, 6.5), (14.5, 16, 10.5), "roll")
    for side in ("west", "east"):
        roll_box["faces"][side] = {"uv": [0, 0, 16, 16], "texture": "#roll_end"}
    body.append(roll_box)
    if plates:
        for x in (2.8, 11.2):
            body += [box((x, -0.2, 5.8), (x + 2, 2, 11.2), "metal"), box((x, 9, 5.3), (x + 2, 10.2, 5.8), "metal")]
    textures = {"leather": f"{name}_leather", "strap": f"{name}_strap", "metal": f"{name}_metal", "roll": f"{name}_roll", "roll_end": f"{name}_roll_end"}
    hand = {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.45, 0.45, 0.45]}
    model(name, textures, body, {
        "gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
        "thirdperson_righthand": hand,
        "thirdperson_lefthand": hand,
    })
    item_model(name)
    LANG[f"item.bigfatmod.{name}"] = title


def blocks():
    block_textures()
    for name in ("gravestone", "gravestone_filled"):
        filled = name != "gravestone"
        textures = {"stone": "gravestone", "base": "gravestone_base", "front": "gravestone_front" + ("_filled" if filled else "")}
        model(name, textures, [
            box((1, 0, 3), (15, 2, 13), "base"),
            box((2, 2, 6), (14, 13, 10), "stone", front="front"),
            box((3, 13, 6), (13, 14, 10), "stone"),
            box((5, 14, 6), (11, 15, 10), "stone"),
        ])
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    write(A / "blockstates/gravestone.json", {"variants": {
        f"facing={side},filled={str(filled).lower()}": {"model": M + "block/gravestone" + ("_filled" if filled else ""), **({"y": turn} if turn else {})}
        for side, turn in turns.items() for filled in (False, True)
    }})
    item_model("gravestone")

    pillar = box((4, 4, 4), (12, 15, 12), "stone")
    for side in ("north", "south", "west", "east"):
        pillar["faces"][side]["texture"] = "#runes"
    model("waystone", {"stone": "waystone", "base": "waystone_base", "runes": "waystone_runes", "crystal": "waystone_crystal"}, [
        box((1, 0, 1), (15, 2, 15), "base"),
        box((3, 2, 3), (13, 4, 13), "base"),
        pillar,
        box((3.5, 14, 3.5), (12.5, 16, 12.5), "base"),
        box((6.5, 17.5, 6.5), (9.5, 22.5, 9.5), "crystal", turn=("y", 45), glow=12),
        box((7.25, 16.7, 7.25), (8.75, 23.3, 8.75), "crystal", turn=("y", 45), glow=12),
    ], {"gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.5, 0.5, 0.5]}})
    write(A / "blockstates/waystone.json", {"variants": {"": {"model": M + "block/waystone"}}})
    item_model("waystone")

    for name, title in {"gravestone": "Gravestone", "waystone": "Waystone"}.items():
        LANG[f"block.bigfatmod.{name}"] = title
        write(D / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": M + name}], "rolls": 1}],
            "random_sequence": f"{M}blocks/{name}",
        })
        tag("block/mineable/pickaxe", M + name, ns="minecraft")


# ---- recipes

def recipe(name, data, unlock, technology=None):
    """technology: True for recipes that need the technology mod, False for the ones that replace them without it."""
    loaded = {"condition": "fabric:all_mods_loaded", "values": ["bigfatmod"]}
    condition = {} if technology is None else {"fabric:load_conditions": [loaded if technology else {"condition": "fabric:not", "value": loaded}]}
    write(D / f"recipe/{name}.json", condition | data)
    write(D / f"advancement/recipes/{name}.json", condition | {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_ingredient": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlock}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": M + name}},
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": [M + name]},
    })


def shaped(name, pattern, key, unlock, technology=None):
    key = {k: v if ":" in v else "minecraft:" + v for k, v in key.items()}
    recipe(name, {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern, "key": key, "result": {"id": M + name}}, unlock, technology)


def upgrade(name, old, material, count, technology, suffix=""):
    """Keeps what is in the backpack."""
    recipe(name + suffix, {
        "type": "minecraft:crafting_transmute", "category": "equipment",
        "input": M + old, "material": material, "material_count": count, "result": {"id": M + name},
    }, M + old, technology)


def recipes():
    shaped("backpack", ["SLS", "LCL", "LLL"], {"S": "string", "L": "leather", "C": "chest"}, "minecraft:leather")
    upgrade("bronze_backpack", "backpack", "#c:plates/bronze", 4, True)
    upgrade("bronze_backpack", "backpack", "minecraft:copper_ingot", 8, False, "_from_copper")
    upgrade("steel_backpack", "bronze_backpack", "#c:plates/steel", 4, True)
    upgrade("steel_backpack", "bronze_backpack", "minecraft:iron_ingot", 8, False, "_from_iron")

    for metal_name, item in {"copper": "minecraft:copper_ingot", "gold": "minecraft:gold_ingot", "bronze": M + "bronze_ingot"}.items():
        shaped(f"{metal_name}_ring", [" M ", "M M", " M "], {"M": item}, item, True if metal_name == "bronze" else None)
    shaped("diamond_ring", ["D", "R"], {"D": "diamond", "R": M + "gold_ring"}, M + "gold_ring")
    for gem, item in {"amethyst": "amethyst_shard", "emerald": "emerald"}.items():
        shaped(f"{gem}_necklace", ["SSS", "S S", "GIG"], {"S": "string", "G": "gold_nugget", "I": item}, "minecraft:" + item)
    shaped("climbing_belt", ["LLL", "SIS"], {"L": "leather", "S": "string", "I": "iron_ingot"}, "minecraft:leather")
    shaped("builders_belt", ["LLL", "SGS"], {"L": "leather", "S": "string", "G": "gold_ingot"}, "minecraft:leather")
    shaped("steel_belt", ["LLL", "SPS"], {"L": "leather", "S": "string", "P": M + "steel_plate"}, M + "steel_plate", True)

    shaped("gravestone", [" S ", "SSS", "CCC"], {"S": "stone", "C": "cobblestone"}, "minecraft:stone")
    shaped("waystone", [" A ", "BEB", "BBB"], {"A": "amethyst_shard", "E": "ender_pearl", "B": "stone_bricks"}, "minecraft:ender_pearl")


def main():
    trinket("copper_ring", "Copper Ring", "+10% mining speed", BAND, "copper")
    trinket("gold_ring", "Gold Ring", "+5% walking speed", BAND, "gold")
    trinket("diamond_ring", "Diamond Ring", "+1 attack damage", RING, "gold", "diamond")
    trinket("bronze_ring", "Bronze Ring", "+10% attack speed", BAND, "bronze")
    trinket("amethyst_necklace", "Amethyst Necklace", "+1 heart", NECKLACE, "gold", "amethyst")
    trinket("emerald_necklace", "Emerald Necklace", "+1 luck", NECKLACE, "gold", "emerald")
    trinket("climbing_belt", "Climbing Belt", "Walk up full blocks without jumping", BELT, "leather", "iron")
    trinket("builders_belt", "Builder's Belt", "Reach blocks 1 further away", BELT, "red_leather", "gold")
    trinket("steel_belt", "Steel Belt", "+2 armour", BELT, "slate_leather", "steel")
    slot_icons()
    backpack("backpack", "Backpack", "leather", "red_leather", "iron", "red_cloth")
    backpack("bronze_backpack", "Bronze Backpack", "red_leather", "leather", "bronze", "green_cloth", True)
    backpack("steel_backpack", "Steel Backpack", "slate_leather", "leather", "steel", "blue_cloth", True)
    blocks()
    recipes()

    trinkets = [f"{M}{n}" for n in ("copper_ring", "gold_ring", "diamond_ring", "bronze_ring", "amethyst_necklace", "emerald_necklace", "climbing_belt", "builders_belt", "steel_belt")]
    tag("item/category/accessory", *trinkets, *[M + n for n in ("backpack", "bronze_backpack", "steel_backpack")])
    tag("item/category/travel", M + "waystone")
    tag("item/category/decoration", M + "gravestone")
    tag("item/tier/uncommon", *[M + n for n in ("copper_ring", "gold_ring", "bronze_ring", "climbing_belt", "builders_belt", "backpack")])
    tag("item/tier/rare", *[M + n for n in ("diamond_ring", "amethyst_necklace", "emerald_necklace", "steel_belt", "bronze_backpack")])
    tag("item/tier/epic", M + "steel_backpack", M + "waystone")
    LANG.update({
        "itemGroup.bigfatmod.quality_of_life": "Big Fat Mod: Quality of Life",
        "key.bigfatmod.backpack": "Open Backpack",
        "tooltip.bigfatmod.backpack": "%s slots. Press %s to open",
        "tooltip.bigfatmod.worn.ring": "When worn on a finger:",
        "tooltip.bigfatmod.worn.necklace": "When worn around the neck:",
        "tooltip.bigfatmod.worn.belt": "When worn as a belt:",
        "slot.bigfatmod.ring": "Ring slot",
        "slot.bigfatmod.necklace": "Necklace slot",
        "slot.bigfatmod.belt": "Belt slot",
        "slot.bigfatmod.back": "Backpack slot",
        "slot.bigfatmod.ring.description": "Wear a ring here for a small bonus.",
        "slot.bigfatmod.necklace.description": "Wear a necklace here for a small bonus.",
        "slot.bigfatmod.belt.description": "Wear a belt here for a small bonus.",
        "slot.bigfatmod.back.description": "Wear a backpack here and press %s to open it.",
        "slot.bigfatmod.item": "%s: %s",
        "slot.bigfatmod.size": "%s slots",
        "message.bigfatmod.no_backpack": "You have no backpack",
        "message.bigfatmod.grave": "Your items are safe in a gravestone at %s, %s, %s",
        "message.bigfatmod.grave_of": "Only %s can open this",
        "status.bigfatmod.grave": "%s's items: %s",
        "message.bigfatmod.waystone_found": "You found the waystone %s",
        "message.bigfatmod.waystone_named": "This waystone is now called %s",
        "message.bigfatmod.waystone_gone": "That waystone is gone",
        "message.bigfatmod.waystone_levels": "You need %s levels to travel there",
        "screen.bigfatmod.waystone.travel": "Travel",
        "screen.bigfatmod.waystone.empty": "Find or build another waystone to travel there",
        "screen.bigfatmod.waystone.distance": "%s blocks away",
        "screen.bigfatmod.waystone.levels": "Levels: %s",
        "dimension.minecraft.overworld": "Overworld",
        "dimension.minecraft.the_nether": "The Nether",
        "dimension.minecraft.the_end": "The End",
        "gamerule.bigfatmod.gravestones": "Gravestones",
        "gamerule.bigfatmod.gravestones.description": "The items of players who die are kept in a gravestone",
    })
    LANG_FILE.write_text(json.dumps(LANG, indent=2, ensure_ascii=False) + "\n")


main()
