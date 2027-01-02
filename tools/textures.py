"""Draws every texture of the mod. Run from the repository root: python3 tools/textures.py

Each material has one colour ramp, from darkest to lightest, so that all its items match.
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

import far
import gear
import logistics
import network

OUT = Path("src/main/resources/assets/bigfatmod")
RAMPS = {
    "bronze": "43240f 74431b a5682b cc8d40 eab663 fbe0a2",
    "tin": "46535f 6f808c 98a9b3 bccad1 dde7ea f7fbfc",
    "iron": "3c3c3f 6c6c70 a0a0a4 c6c6c9 e4e4e6 ffffff",
    "copper": "652a1c 964127 be5835 df734c f0956d fcc3a4",
    "gold": "74440e ad6212 d99214 f5c62d fdec6b fffcd0",
    "coal": "0d0d10 1a1a1f 292930 3a3a44 51515d 6f6f7e",
    "flour": "a08a67 c9b592 e0d1b3 efe4cd faf4e5 ffffff",
    "wood": "3a2614 56391e 73502c 8d6639 a67c49 c0955c",
    "dough": "9a7447 c49f6a dcbd8a ead2a6 f5e6c6 fffaf0",
    "sap": "6b3305 9a4f0a c87414 e69a2c f7c05c ffe9a8",
    "rubber": "141416 222226 32323a 454550 5d5d6b 82828f",
    "steel": "23272e 3d444e 5c6570 7b8692 9ba6b1 c8d0d8",
    "novium": "1f3f86 2f62b8 3f8fe0 62b4f4 a6e4ff f0fcff",
    "charged": "2f62b8 3f8fe0 62b4f4 a6e4ff e2f8ff ffffff",
    "nexite": "3a2070 57349c 7a52c7 a07de2 c9aef6 f3eaff",
    "silicon": "2b2d38 454957 666c7e 8b92a5 b3bac9 dfe4ee",
    "quartz": "7d6a5e a8968a cfc2b6 e6ddd3 f4efe8 ffffff",
    "dense": "0b0c12 181a25 262a3a 3a4056 59617e 8b95b5",
    "meteor": "1d151c 2a2028 382c36 463945 564855 6a5a69",
    "ash": "3d3a3a 4a4645 545050 5e5958 696462 75706d",
    "violet": "3b1b63 5f2f96 8a4fd0 b583f0 dcc2ff f6ecff",
    "pale": "717b90 98a2b4 bcc5d3 dbe1ea e8ecf3 f4f6fa",
}
RAMPS = {k: [tuple(bytes.fromhex(c)) + (255,) for c in v.split()] for k, v in RAMPS.items()}


def save(img, name):
    path = OUT / "textures" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def blank():
    return Image.new("RGBA", (16, 16))


def ascii_sprite(rows, ramp, other=None):
    """Digits pick a shade of the ramp, letters a-f the same shades of the second ramp."""
    img = blank()
    for y, row in enumerate(rows.strip("\n").split("\n")):
        for x, ch in enumerate(row):
            if ch.isdigit():
                img.putpixel((x, y), RAMPS[ramp][int(ch)])
            elif ch != ".":
                img.putpixel((x, y), RAMPS[other]["abcdef".index(ch)])
    return img


def shade_mask(inside, ramp):
    """Outlines a shape and lights it from the top left, the way vanilla items are lit."""
    img, colors = blank(), RAMPS[ramp]
    edge = lambda x, y: inside(x, y) and not all(inside(x + a, y + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            if edge(x, y):
                shade = 1 if not inside(x - 1, y) or not inside(x, y - 1) else 0
            elif edge(x - 1, y) or edge(x, y - 1):
                shade = 4
            elif edge(x + 1, y) or edge(x, y + 1):
                shade = 2
            else:
                shade = 3
            img.putpixel((x, y), colors[shade])
    return img


INGOT = """
................
................
................
................
..........1111..
.......11155541.
....11155544430.
..11555444433320
.155544443333220
.144444333332210
.14443333222110.
.1333322221100..
.02222211000....
..0000000.......
................
................
"""
RAW = """
................
................
.....1111.......
....145441.11...
...14554431431..
...1454433144310
..11443332133320
.145143322022210
.144433221122100
.1443322114431..
.023322014543310
..02220144433220
...000.023332210
........0222110.
.........00000..
................
"""
DUST = """
................
................
................
................
................
.......11.......
......1451......
.....145431.....
....14543331....
...1454433231...
..145434332321..
.14443343322220.
.13433233232210.
.02322322221200.
..000000000000..
................
"""
DROP = """
................
.......11.......
.......14.......
......1441......
......1441......
.....154331.....
.....154331.....
....15443321....
....15433321....
...1554333221...
...1543333220...
...1433332220...
...0433322210...
....03222210....
.....000000.....
................
"""
PLATE = """
................
................
..11111111111...
.1555555544441..
.1514444444141..
.1544444443331..
.1544444433330..
.1444443333330..
.1444433333320..
.1444333333220..
.1433333332220..
.1413333322120..
.1333332222220..
..00000000000...
................
................
"""


CRYSTAL = """
................
.........11.....
........1541....
.......15441....
......154431....
......154431.1..
.....1544310151.
.....1543311541.
....15443215431.
....15432154310.
.1.154321543210.
15115432154310..
1543543154320...
.0333221132200..
..00000000000...
................
"""
SHARD = """
................
......111.......
.....15541......
....1555441.....
...155544431....
...1554444331...
..155544433321..
..1554444333210.
..1544443332210.
..0444433322210.
...04433322210..
....043322210...
.....0322210....
......02210.....
.......000......
................
"""


def ore_overlay():
    """Only the specks. The model draws them over the game's own stone, so they fit any stone texture."""
    img = blank()
    tin = RAMPS["tin"]
    for cx, cy, shape in ((2, 2, 0), (9, 1, 1), (5, 6, 1), (11, 7, 0), (1, 10, 1), (7, 11, 0), (12, 12, 1)):
        rows = ("145.", "1342", ".021") if shape == 0 else (".15", "143", "021")
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != "." and cx + x < 16 and cy + y < 16:
                    img.putpixel((cx + x, cy + y), tin[int(ch)])
    return img


FLAME = """
......0.......
......00......
..0..010...0..
..0..0110..0..
.00.01110.00..
.010011210010.
.011112210110.
0111222221110.
01122232222110
01223333322210
01223333332210
.012233332210.
..0122222210..
...00000000...
"""


def tank_glass():
    """Clear apart from a few glints."""
    img = blank()
    for x, y in ((4, 5), (5, 4), (6, 3), (4, 6), (5, 5), (10, 11), (11, 10), (10, 12), (11, 11)):
        img.putpixel((x, y), (225, 240, 245, 255))
    return img


def liquid(name, colors, seed):
    """Slow swirls that repeat on every side. Colours go from dark to light."""
    colors = [tuple(bytes.fromhex(c)) + (255,) for c in colors.split()]
    img = Image.new("RGBA", (16, 16 * 16))
    rng = random.Random(seed)
    waves = [(rng.choice((1, 2)), rng.choice((-1, 1, 2)), rng.random() * 6.28, rng.choice((1, -1))) for _ in range(4)]
    for frame in range(16):
        for y in range(16):
            for x in range(16):
                v = sum(math.sin((a * x + b * y) * math.tau / 16 + p + d * frame * math.tau / 16) for a, b, p, d in waves) / 4
                img.putpixel((x, y + 16 * frame), colors[max(0, min(len(colors) - 1, int((v + 0.8) / 1.6 * len(colors))))])
    save(img, f"block/{name}")
    (OUT / f"textures/block/{name}.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": 5\n  }\n}\n')


def brushed(ramp):
    """Brushed metal without a pattern, so that it can wrap around any shape."""
    rng = random.Random(9)
    img = blank()
    for y in range(16):
        shade = rng.choice([2, 3, 3])
        for x in range(16):
            img.putpixel((x, y), RAMPS[ramp][min(4, shade + (1 if rng.random() < 0.15 else 0))])
    return img


# ---- pale steel, for all blocks that are machines

STEEL = [tuple(bytes.fromhex(c)) + (255,) for c in "f4f6fa dbe1ea bcc5d3 98a2b4 717b90 4d566b 343b4e 272d3d".split()]
GLOW = [tuple(bytes.fromhex(c)) + (255,) for c in "8a5312 cf8a26 f2bd55 ffe7ad".split()]
POWER = RAMPS["novium"]


def plate(seed, top=True, bottom=True):
    """Pale steel with soft shading. Without its top or bottom edge it joins what is above or below."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), STEEL[1])
    draw = ImageDraw.Draw(img)
    for y in (3, 6, 9, 12):
        x = rng.randint(1, 7)
        draw.line((x, y, x + rng.randint(4, 7), y), STEEL[2])
    for y in (5, 11):
        x = rng.randint(2, 9)
        draw.line((x, y, x + 3, y), STEEL[0])
    draw.line((15, 0, 15, 15), STEEL[4])
    draw.line((0, 0, 0, 15), STEEL[0])
    if bottom:
        draw.line((1, 14, 14, 14), STEEL[2])
        draw.line((1, 15, 15, 15), STEEL[4])
    if top:
        draw.line((0, 0, 14, 0), STEEL[0])
    return img


def rivets(img, *places):
    for place in places or ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel(place, STEEL[4])
    return img


def inset(img, x0, y0, x1, y1, shade=6):
    draw = ImageDraw.Draw(img)
    draw.rectangle((x0, y0, x1, y1), STEEL[shade])
    draw.line((x0, y1, x1, y1), STEEL[5])
    draw.line((x1, y0, x1, y1), STEEL[5])
    draw.line((x0, y0, x1, y0), STEEL[7])
    draw.line((x0, y0, x0, y1), STEEL[7])
    return draw


def basic_frame():
    iron, copper = RAMPS["iron"], RAMPS["copper"]
    img = Image.new("RGBA", (16, 16), iron[3])
    draw = ImageDraw.Draw(img)
    draw.rectangle((0, 0, 15, 15), outline=iron[1])
    draw.line((0, 0, 14, 0), iron[5])
    draw.line((0, 0, 0, 14), iron[5])
    draw.rectangle((3, 3, 12, 12), iron[0])
    draw.rectangle((4, 4, 12, 12), iron[1])
    for x, y in ((1, 1), (12, 1), (1, 12), (12, 12)):
        draw.rectangle((x, y, x + 2, y + 2), copper[3], copper[1])
        img.putpixel((x, y), copper[5])
    draw.line((4, 11, 11, 4), copper[2])
    draw.line((4, 4, 11, 11), copper[2])
    draw.rectangle((6, 6, 9, 9), "#b01818")
    draw.line((6, 6, 8, 6), "#ff5a4a")
    return img


def machine_hull():
    img = rivets(plate(1))
    draw = inset(img, 4, 4, 11, 11)
    draw.line((5, 8, 10, 8), POWER[3])
    draw.line((8, 5, 8, 10), POWER[3])
    draw.rectangle((7, 7, 9, 9), POWER[4])
    return img


def crusher(frame):
    """Two toothed rollers that turn towards each other."""
    iron = RAMPS["iron"]
    img = plate(21)
    draw = inset(img, 2, 2, 13, 13)
    for cx, way in ((5, 1), (10, -1)):
        for y in range(3, 13):
            for x in range(3, 13):
                dx, dy = x - cx, y - 7.5
                r = math.hypot(dx, dy)
                if r < 3.1 and (x < 8) == (cx < 8):
                    tooth = math.cos(4 * (math.atan2(dy, dx) - way * frame * math.tau / 16)) > 0.2
                    img.putpixel((x, y), iron[0] if r < 0.8 else iron[4 if tooth else 2] if r > 1.6 else iron[3])
    draw.line((4, 12, 11, 12), RAMPS["copper"][3])
    return img


def press(frame):
    """The head comes down on a glowing plate and goes up again."""
    drop = (0, 0, 1, 2, 2, 1)[frame]
    img = plate(22)
    draw = inset(img, 2, 2, 13, 13)
    draw.rectangle((4, 3, 11, 4), STEEL[3])
    draw.line((4, 3, 11, 3), STEEL[1])
    draw.line((7, 5, 7, 6 + drop), STEEL[2])
    draw.line((8, 5, 8, 6 + drop), STEEL[3])
    draw.rectangle((3, 7 + drop, 12, 8 + drop), STEEL[1])
    draw.line((3, 8 + drop, 12, 8 + drop), STEEL[3])
    draw.line((4, 11, 11, 11), GLOW[3 if drop == 2 else 2])
    draw.line((3, 12, 12, 12), STEEL[4])
    return img


def glow(frame, lit):
    """Three shades from dark to light, dim while it is off and flickering while it is on."""
    if not lit:
        return STEEL[7], STEEL[5], STEEL[4]
    return (GLOW[0], GLOW[1], GLOW[3]) if frame % 2 else (GLOW[1], GLOW[2], GLOW[3])


def smelter(frame, lit=True):
    """Two small windows into one fire."""
    dark, middle, light = glow(frame, lit)
    img = plate(23)
    draw = inset(img, 2, 2, 13, 13)
    for x in (3, 9):
        draw.rectangle((x, 5, x + 3, 11), middle, dark)
        draw.rectangle((x + 1, 7 if frame % 2 else 6, x + 2, 9), light)
    draw.line((7, 8, 8, 8), middle)
    draw.line((7, 9, 8, 9), middle)
    return img


def electric_furnace(frame, lit=True):
    """A wide opening with four heating rods."""
    dark, middle, light = glow(frame, lit)
    img = plate(24)
    draw = inset(img, 2, 4, 13, 11)
    for i, x in enumerate((4, 6, 9, 11)):
        draw.line((x, 6, x, 9), light if i % 2 == frame % 2 else middle)
    draw.line((3, 10, 12, 10), dark)
    draw.line((4, 2, 11, 2), STEEL[4])
    draw.line((4, 13, 11, 13), STEEL[4])
    return img


def generator(frame, lit=True):
    """A fire behind a grate."""
    img = plate(14)
    draw = inset(img, 2, 2, 13, 13)
    draw.rectangle((4, 5, 11, 12), STEEL[7])
    draw.line((4, 3, 11, 3), STEEL[3])
    if lit:
        for x in range(4, 12):
            top = 8 + round(1.6 * math.sin(x * 1.9 + frame * math.tau / 4))
            for y in range(top, 13):
                img.putpixel((x, y), GLOW[min(3, (y - top) // 2 + 1)])
    else:
        draw.line((5, 12, 10, 12), STEEL[6])
    for x in (6, 9):
        draw.line((x, 5, x, 12), STEEL[4])
    return img


def turbine(frame):
    """Curved blades around a hub."""
    img = plate(28)
    draw = inset(img, 2, 2, 13, 13)
    for y in range(3, 13):
        for x in range(3, 13):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if 1.5 < r < 5:
                blade = math.sin(4 * math.atan2(dy, dx) + r * 0.7 - frame * math.tau / 4) > 0
                img.putpixel((x, y), STEEL[1 if blade else 4])
    draw.rectangle((7, 7, 8, 8), GLOW[2])
    return img


def front(name, draw, frames, time, off=None):
    """The front of a machine: a still picture, and a strip of pictures for while it works."""
    save(off or draw(0), f"block/{name}_front")
    strip = Image.new("RGBA", (16, 16 * frames))
    for i in range(frames):
        strip.paste(draw(i), (0, 16 * i))
    save(strip, f"block/{name}_front_on")
    (OUT / f"textures/block/{name}_front_on.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": %d\n  }\n}\n' % time)


CHARGE_RAMPS = {"small": "gold", "large": "novium", "creative": "sap"}


def battery(kind, up, down, charge):
    """A window that shows the charge. It runs on into the batteries above and below."""
    ramp = RAMPS[CHARGE_RAMPS[kind]]
    img = plate(12, not up, not down)
    x0, x1 = (5, 10) if kind == "small" else (3, 12)
    y0, y1 = (0 if up else 2), (15 if down else 13)
    draw = ImageDraw.Draw(img)
    draw.rectangle((x0, y0, x1, y1), STEEL[6])
    draw.line((x0, y0, x0, y1), STEEL[7])
    draw.line((x1, y0, x1, y1), STEEL[5])
    if not up:
        draw.line((x0, y0, x1, y0), STEEL[7])
    if not down:
        draw.line((x0, y1, x1, y1), STEEL[5])
    low, high = (15 if down else 12), (0 if up else 3)
    for y in range(low, low - round((low - high + 1) * charge / 4), -1):
        for x in range(x0 + 1, x1):
            img.putpixel((x, y), ramp[4 if x == x0 + 1 else 2 if x == x1 - 1 else 3])
    if kind != "small":
        for y in (4, 8, 12):
            draw.line((x0 + 1, y, x1 - 1, y), STEEL[4])
    return img


def boiler(*edges):
    """Pale plates with a seam in the middle, and a copper band where the boiler ends."""
    copper = RAMPS["copper"]
    img = Image.new("RGBA", (16, 16), STEEL[1])
    draw = ImageDraw.Draw(img)
    for y in (4, 9, 13):
        draw.line((2, y, 9, y), STEEL[2])
    draw.line((0, 0, 0, 15), STEEL[3])
    draw.line((1, 0, 1, 15), STEEL[0])
    for y in (2, 7, 12):
        img.putpixel((3, y), STEEL[4])
    for edge in edges:
        for depth, shade in enumerate((4, 3, 1)):
            line = {"top": (0, depth, 15, depth), "bottom": (0, 15 - depth, 15, 15 - depth), "left": (depth, 0, depth, 15), "right": (15 - depth, 0, 15 - depth, 15)}[edge]
            draw.line(line, copper[shade])
    return img


def firebox(lit):
    img = rivets(plate(31))
    draw = inset(img, 3, 4, 12, 13)
    for y in range(5, 13):
        for x in range(4, 12):
            if x in (6, 9):
                img.putpixel((x, y), STEEL[5 if lit else 4])
            elif lit:
                heat = (y - 5) * 0.45 + 1.1 * math.sin(x * 1.7 + y * 0.6)
                img.putpixel((x, y), (RAMPS["sap"][0], *GLOW)[max(0, min(4, int(heat)))])
            else:
                img.putpixel((x, y), STEEL[6 if y > 10 and (x + y) % 2 else 7])
    draw.line((4, 2, 11, 2), RAMPS["copper"][3])
    return img


def grinding_wheel():
    def inside(x, y):
        dx, dy = abs(x - 7.5), abs(y - 7.5)
        r = math.hypot(dx, dy)
        tooth = min(dx, dy) < 1 and r < 8 or abs(dx - dy) < 1.1 and r < 8.4
        return r > 1.9 and (r < 6.3 or tooth)

    return shade_mask(inside, "iron")


def heating_coil():
    img, steel, copper = blank(), RAMPS["steel"], RAMPS["copper"]
    draw = ImageDraw.Draw(img)
    draw.rectangle((1, 6, 14, 9), steel[3], steel[1])
    draw.line((1, 6, 14, 6), steel[5])
    for x in (3, 6, 9, 12):
        draw.line((x, 3, x, 11), copper[3])
        draw.line((x + 1, 3, x + 1, 12), copper[1])
        img.putpixel((x, 4), copper[5])
        img.putpixel((x, 12), copper[0])
    return img


def motor():
    img, bronze, copper, iron = blank(), RAMPS["bronze"], RAMPS["copper"], RAMPS["iron"]
    draw = ImageDraw.Draw(img)
    draw.rectangle((1, 4, 10, 12), bronze[2], bronze[0])
    draw.line((2, 5, 9, 5), bronze[4])
    draw.line((2, 11, 9, 11), bronze[1])
    for x in (3, 5, 7):
        draw.line((x, 6, x, 10), copper[3])
        draw.line((x + 1, 6, x + 1, 10), copper[1])
    draw.rectangle((11, 6, 12, 10), bronze[3], bronze[0])
    draw.rectangle((12, 7, 15, 9), iron[3])
    draw.line((12, 7, 15, 7), iron[5])
    draw.line((12, 9, 15, 9), iron[1])
    draw.line((2, 13, 4, 13), bronze[0])
    draw.line((7, 13, 9, 13), bronze[0])
    return img


# ---- crystals, chips and matter

def charged_crystal():
    """The same crystal, brighter and with sparks."""
    img = ascii_sprite(CRYSTAL, "charged")
    for x, y in ((3, 3), (4, 4), (3, 5), (13, 2), (12, 3), (1, 7), (2, 8)):
        img.putpixel((x, y), RAMPS["charged"][5] if x % 2 else RAMPS["gold"][4])
    return img


def disc(radius, ramp):
    return shade_mask(lambda x, y: math.hypot(x - 7.5, y - 7.5) < radius, ramp)


def nexite_pearl():
    img = disc(6.25, "nexite")
    for place in ((5, 4), (6, 4), (5, 5), (4, 6)):
        img.putpixel(place, RAMPS["nexite"][5])
    for place in ((8, 8), (9, 7), (7, 9), (10, 8), (9, 9)):
        img.putpixel(place, RAMPS["novium"][4])
    return img


def silicon_wafer():
    img, c = disc(6.4, "silicon"), RAMPS["silicon"]
    draw = ImageDraw.Draw(img)
    for k in (4, 7, 10):
        draw.line((k, 3, k, 12), c[2])
        draw.line((3, k, 12, k), c[2])
    for place in ((5, 5), (6, 5), (5, 6)):
        img.putpixel(place, c[5])
    return img


SQUARE = [(x, y) for x in range(4, 12) for y in range(4, 12)]
# The colour of each kind of chip, and the pattern that is etched into it.
CHIPS = {
    "signal": ("gold", [(x, y) for x, y in SQUARE if x in (7, 8)] + [(5, 6), (6, 6), (9, 9), (10, 9)]),
    "memory": ("novium", [(x, y) for x, y in SQUARE if y in (4, 6, 9, 11)]),
    "quantum": ("nexite", [(x, y) for x, y in SQUARE if 2.6 < math.hypot(x - 7.5, y - 7.5) < 4.1 or x in (7, 8) and y in (7, 8)]),
    "wafer": ("silicon", [(x, y) for x, y in SQUARE if x in (5, 10) or y in (5, 10)]),
}


def template(kind):
    ramp, pattern = CHIPS[kind]
    img = blank()
    draw = ImageDraw.Draw(img)
    draw.rectangle((1, 1, 14, 14), STEEL[2], STEEL[5])
    draw.line((2, 2, 13, 2), STEEL[0])
    draw.line((2, 2, 2, 13), STEEL[0])
    draw.line((3, 13, 13, 13), STEEL[4])
    draw.line((13, 3, 13, 13), STEEL[4])
    draw.rectangle((3, 3, 12, 12), STEEL[6])
    for place in pattern:
        img.putpixel(place, RAMPS[ramp][3])
    return img


def circuit(kind):
    ramp, pattern = CHIPS[kind]
    img, c = blank(), RAMPS[ramp]
    draw = ImageDraw.Draw(img)
    draw.rectangle((2, 2, 13, 13), c[2], c[0])
    draw.line((3, 3, 12, 3), c[4])
    draw.line((3, 3, 3, 12), c[4])
    draw.line((4, 12, 12, 12), c[1])
    draw.line((12, 4, 12, 12), c[1])
    for place in pattern:
        img.putpixel(place, c[0])
    return img


def chip(kind):
    img, c = blank(), RAMPS[CHIPS[kind][0]]
    draw = ImageDraw.Draw(img)
    for k in (4, 7, 8, 11):
        for outer, inner in (((k, 1), (k, 2)), ((k, 14), (k, 13)), ((1, k), (2, k)), ((14, k), (13, k))):
            img.putpixel(outer, STEEL[1])
            img.putpixel(inner, STEEL[3])
    draw.rectangle((3, 3, 12, 12), STEEL[6], STEEL[7])
    draw.line((4, 3, 11, 3), STEEL[5])
    draw.rectangle((5, 5, 10, 10), c[2], c[1])
    draw.line((5, 5, 9, 5), c[4])
    draw.line((5, 5, 5, 9), c[4])
    img.putpixel((6, 6), c[5])
    draw.line((8, 9, 9, 8), c[3])
    return img


def core(sends):
    """An arrow that points up when it sends and down when it receives."""
    img, c = blank(), RAMPS["novium" if sends else "nexite"]
    draw = ImageDraw.Draw(img)
    draw.rectangle((2, 2, 13, 13), STEEL[2], STEEL[5])
    draw.line((3, 3, 12, 3), STEEL[0])
    draw.line((3, 3, 3, 12), STEEL[0])
    draw.rectangle((4, 4, 11, 11), STEEL[6])
    for y, reach in ((5, 1), (6, 2), (7, 3), (8, 1), (9, 1), (10, 1)):
        for x in range(8 - reach, 8 + reach):
            img.putpixel((x, y if sends else 15 - y), c[4 if x < 8 else 3])
    return img


def dense_matter():
    img = disc(5.4, "dense")
    for place in ((5, 5), (6, 4), (5, 6)):
        img.putpixel(place, RAMPS["dense"][5])
    return img


def singularity(ramp, linked=False):
    """A black ball with a bright edge, inside a tilted ring."""
    img, c = blank(), RAMPS[ramp]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            far, ring = math.hypot(dx, dy), math.hypot(dx * 0.72 + dy * 0.3, dy * 1.9 - dx * 0.9)
            if far < 3.2:
                img.putpixel((x, y), (7, 7, 12, 255))
            elif far < 4.3:
                img.putpixel((x, y), c[4 if dx + dy < 0 else 3])
            elif 4.6 < ring < 6.1 and far < 7.9:
                img.putpixel((x, y), c[2 if ring > 5.4 else 3])
    if linked:
        for place in ((7, 7), (8, 7), (7, 8), (8, 8), (2, 11), (13, 4)):
            img.putpixel(place, RAMPS["gold"][5])
    return img


def strange_circuit():
    img, pale, violet = blank(), RAMPS["novium"], RAMPS["violet"]
    for y in range(3, 14):
        for x in range(2, 14):
            img.putpixel((x, y), STEEL[7] if x in (2, 13) or y in (3, 13) else STEEL[5 if (x + y) % 2 else 6])
    for place in ((4, 5), (5, 5), (6, 5), (6, 6), (6, 7), (10, 11), (10, 10), (9, 10), (11, 6), (11, 7), (10, 7), (4, 9), (4, 10), (4, 11), (5, 11)):
        img.putpixel(place, pale[4])
    for x in (7, 8, 9):
        for y in (7, 8, 9):
            img.putpixel((x, y), violet[4 if x == y == 8 else 2])
    for x in (4, 7, 10):
        img.putpixel((x, 2), pale[3])
        img.putpixel((x + 1, 14), pale[3])
    return img


def seed_block(rock):
    """Solid crystal, with more and more dead rock in it as it wears."""
    rng = random.Random(5)
    img, c, dead = blank(), RAMPS["novium"], RAMPS["meteor"]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[rng.choice([2, 2, 3, 3, 4])])
    draw = ImageDraw.Draw(img)
    draw.line((0, 0, 15, 0), c[4])
    draw.line((0, 0, 0, 15), c[4])
    draw.line((2, 13, 13, 2), c[5])
    draw.line((4, 14, 14, 4), c[4])
    for _ in range(rock * 9):
        x, y = rng.randint(0, 14), rng.randint(0, 14)
        draw.rectangle((x, y, x + rng.randint(0, 2), y + rng.randint(0, 1)), dead[rng.randint(2, 4)])
    return img


def growing_crystal(*spikes):
    """Pointed crystals that stand on the bottom edge. Each is its middle, its height, its half width and how far it leans."""
    img, c = blank(), RAMPS["novium"]
    for middle, high, wide, lean in spikes:
        for k in range(high):
            reach = min(wide, (high - 1 - k) * 0.6)
            center = middle + lean * k / high
            for x in range(16):
                side = x - center
                if abs(side) <= reach + 0.3:
                    edge = abs(side) > reach - 0.7
                    shade = (1 if side > 0 else 2) if edge and wide > 0.5 else 4 if side < 0 else 3
                    img.putpixel((x, 15 - k), c[5 if k >= high - 2 else shade])
    return img


def rock(ramp, seed, streak=4):
    """Natural stone: short overlapping streaks in the middle shades, with a few dark pits."""
    rng, c = random.Random(seed), RAMPS[ramp]
    img = Image.new("RGBA", (16, 16), c[3])
    for _ in range(46):
        x, y, shade = rng.randrange(16), rng.randrange(16), rng.choice((2, 2, 4, 4, 5))
        for i in range(rng.randint(2, streak)):
            img.putpixel(((x + i) % 16, y), c[shade])
    for _ in range(7):
        x, y = rng.randrange(16), rng.randrange(16)
        img.putpixel((x, y), c[1])
        img.putpixel(((x + 1) % 16, y), c[2])
    return img


def novium_ore():
    img, c = rock("meteor", 315), RAMPS["novium"]
    for cx, cy, size in ((4, 3, 2.3), (12, 5, 2.0), (7, 10, 2.8), (14, 13, 1.7), (2, 14, 1.5)):
        for y in range(16):
            for x in range(16):
                far = max(abs(x - cx), abs(y - cy)) * 0.6 + (abs(x - cx) + abs(y - cy)) * 0.4
                if far < size + 0.9:
                    img.putpixel((x, y), c[0 if far >= size else 5 if x - cx + y - cy < -1 else 4 if x < cx else 3])
    return img


def scorched_hull():
    """The same plates after a long fall."""
    rng = random.Random(318)
    img = rivets(plate(1)).point([int(v * 0.48) for v in range(256)] * 3 + list(range(256)))
    for _ in range(22):
        x, y = rng.randrange(1, 14), rng.randrange(1, 15)
        img.putpixel((x, y), STEEL[7])
        img.putpixel((x + 1, y), STEEL[6])
    for place in ((3, 4), (4, 5), (5, 5), (11, 11), (12, 12)):
        img.putpixel(place, (150, 84, 46, 255))
    return img


def hull_light():
    img = plate(1)
    draw = inset(img, 2, 5, 13, 10)
    draw.rectangle((3, 6, 12, 9), POWER[4])
    draw.rectangle((3, 7, 12, 8), POWER[5])
    return img


def steel_block():
    img, c = Image.new("RGBA", (16, 16), RAMPS["steel"][3]), RAMPS["steel"]
    draw = ImageDraw.Draw(img)
    for y in (4, 8, 12):
        draw.line((1, y, 14, y), c[2])
        draw.line((1, y + 1, 14, y + 1), c[4])
    draw.rectangle((0, 0, 15, 15), outline=c[1])
    draw.line((0, 0, 14, 0), c[5])
    draw.line((0, 0, 0, 14), c[5])
    return img


def etcher(frame, lit=True):
    """A needle that draws a line over a green board."""
    img = plate(25)
    draw = inset(img, 2, 2, 13, 13)
    x = (5, 7, 9, 7)[frame]
    draw.rectangle((4, 11, 11, 12), "#1c5c3c")
    draw.line((4, 11, 11, 11), "#3fa964")
    draw.rectangle((x - 1, 3, x + 2, 5), STEEL[2])
    draw.line((x, 6, x, 10), POWER[4] if lit else STEEL[4])
    draw.line((x + 1, 6, x + 1, 10), POWER[2] if lit else STEEL[5])
    if lit:
        draw.line((x, 11, x + 1, 11), POWER[5])
    return img


def charger(frame, lit=True):
    """A crystal between two copper poles, with sparks jumping over."""
    img, copper = plate(26), RAMPS["copper"]
    draw = inset(img, 2, 2, 13, 13)
    draw.line((4, 4, 4, 11), copper[3])
    draw.line((11, 4, 11, 11), copper[3])
    draw.polygon([(7, 4), (9, 7), (8, 11), (6, 11), (6, 7)], POWER[3 if lit else 1])
    draw.line((7, 5, 7, 10), POWER[5 if lit else 2])
    if lit:
        for place in (((5, 5), (10, 6), (5, 9), (10, 10)), ((5, 7), (10, 4), (5, 11), (10, 8)))[frame % 2]:
            img.putpixel(place, GLOW[3])
    return img


def compactor(frame, lit=True):
    """Squares that shrink towards the middle."""
    c = RAMPS["nexite"]
    img = plate(27)
    draw = inset(img, 2, 2, 13, 13, 7)
    for ring in range(4):
        bright = lit and (ring - frame) % 4 == 0
        draw.rectangle((3 + ring, 3 + ring, 12 - ring, 12 - ring), outline=c[4 if bright else (0, 1, 1, 2)[ring]])
    draw.rectangle((7, 7, 8, 8), STEEL[0] if lit else STEEL[4])
    return img


def resonance(frame, lit=True):
    """A nexite crystal that hums between two rings."""
    c = RAMPS["nexite"]
    img = plate(31)
    draw = inset(img, 2, 2, 13, 13, 7)
    for side in (-1, 1):
        for ring in (3, 5):
            bright = lit and (frame // 2 == (0 if ring == 3 else 1))
            x = 7.5 + side * ring
            draw.line((x, 7 - ring // 2, x, 8 + ring // 2), c[4 if bright else 1])
    draw.polygon([(7, 4), (9, 7), (8, 11), (7, 11), (6, 7)], c[3 if lit else 1])
    draw.line((7, 5, 7, 10), c[5 if lit else 2])
    return img


def accelerator(frame, lit=True):
    """Arrows that climb."""
    c = [tuple(bytes.fromhex(h)) + (255,) for h in "1d5a33 2f8a4a 58c46c a8f0ae".split()]
    img = plate(32)
    inset(img, 2, 2, 13, 13)
    for k in range(3):
        y = 11 - k * 3
        color = c[3 if lit and k == frame % 3 else 2 if lit else 1]
        for dx in range(4):
            img.putpixel((7 - dx, y - 2 + dx if y - 2 + dx < 13 else 12), color)
            img.putpixel((8 + dx, y - 2 + dx if y - 2 + dx < 13 else 12), color)
    return img


def drill(frame, lit=True):
    """A lens that sends a beam down."""
    img, copper = plate(33), RAMPS["copper"]
    draw = inset(img, 2, 2, 13, 13, 7)
    draw.rectangle((4, 3, 11, 5), STEEL[2])
    draw.line((4, 3, 11, 3), STEEL[0])
    draw.rectangle((6, 6, 9, 6), copper[3])
    if lit:
        draw.rectangle((7, 7, 8, 12), "#ff5a4a")
        draw.point((7 + frame % 2, 7 + frame), "#ffd9d0")
        draw.point((8 - frame % 2, 10 + frame % 3), "#ffd9d0")
        for x in ((5, 10), (6, 9), (4, 11), (6, 10))[frame]:
            draw.point((x, 12), GLOW[3])
    return img


def solar_cells():
    """Runs on without a seam."""
    c = [tuple(bytes.fromhex(h)) + (255,) for h in "16305f 1f4585 2c5fae 5b93dc".split()]
    img = Image.new("RGBA", (16, 16), c[1])
    draw = ImageDraw.Draw(img)
    for x in (0, 8):
        for y in (0, 8):
            draw.rectangle((x, y, x + 7, y + 7), c[1], c[0])
            draw.line((x + 1, y + 1, x + 6, y + 1), c[2])
            draw.line((x + 1, y + 1, x + 1, y + 6), c[2])
            draw.line((x + 3, y + 5, x + 5, y + 3), c[3])
    return img


def meteor_compass(step):
    """The needle turns by a 32nd of a circle with each step, and points down at 0."""
    img = blank()
    draw = ImageDraw.Draw(img)
    draw.ellipse((1, 1, 14, 14), STEEL[2], STEEL[5])
    draw.arc((2, 2, 13, 13), 150, 300, STEEL[0])
    draw.ellipse((3, 3, 12, 12), STEEL[7], STEEL[4])
    angle = math.tau * step / 32
    dx, dy = -math.sin(angle), math.cos(angle)
    for k in range(8):
        r = k * 0.5
        img.putpixel((round(7.5 - dx * r), round(7.5 - dy * r)), STEEL[2])
    for k in range(9):
        r = k * 0.5
        img.putpixel((round(7.5 + dx * r), round(7.5 + dy * r)), POWER[5 if k > 6 else 4])
    return img


def tab_background():
    """Dim plates, so that the steps of the tab stand out."""
    return rivets(plate(1)).convert("RGB").point(lambda v: int(v * 0.55))


# ---- screens, in vanilla's greys

PANEL, WHITE, DARK, SLOT, SLOT_DARK = "#c6c6c6", "#ffffff", "#555555", "#8b8b8b", "#373737"


def arrow(draw, x, y, face, light, shadow):
    """A long arrow, 62 by 15. It has a light top edge and a dark bottom edge where those colours are given."""
    for dx in range(62):
        reach = 2 if dx < 54 else 61 - dx
        for dy in range(7 - reach, 8 + reach):
            color = light if dy == 7 - reach else shadow if dy == 7 + reach else face
            draw.point((x + dx, y + dy), color)


def sunken(draw, x, y, w, h):
    draw.rectangle((x - 1, y - 1, x + w, y + h), SLOT)
    draw.line((x - 1, y - 1, x + w - 1, y - 1), SLOT_DARK)
    draw.line((x - 1, y - 1, x - 1, y + h - 1), SLOT_DARK)
    draw.line((x, y + h, x + w, y + h), WHITE)
    draw.line((x + w, y, x + w, y + h), WHITE)


def flame(draw, x, y, burning):
    for i, row in enumerate(FLAME.strip("\n").split("\n")):
        for j, ch in enumerate(row):
            if ch != ".":
                draw.point((x + j, y + i), ["#b8320a", "#f07818", "#ffc53a", "#fff3b0"][int(ch)] if burning else SLOT)


def screen(height=166, boxes=()):
    """A window with the player's own slots, and sunken boxes of the given sizes. To the right of it are the parts that the code places."""
    img = Image.new("RGBA", (256, 256))
    draw = ImageDraw.Draw(img)
    bottom = height - 1
    draw.rectangle((2, 0, 173, bottom), "#000000")
    draw.rectangle((0, 2, 175, bottom - 2), "#000000")
    draw.rectangle((1, 1, 174, bottom - 1), "#000000")
    draw.rectangle((3, 1, 172, bottom - 1), PANEL)
    draw.rectangle((1, 3, 174, bottom - 3), PANEL)
    draw.rectangle((2, 2, 173, bottom - 2), PANEL)
    draw.rectangle((2, 1, 171, 2), WHITE)
    draw.rectangle((1, 2, 2, bottom - 4), WHITE)
    draw.rectangle((4, bottom - 2, 173, bottom - 1), DARK)
    draw.rectangle((173, 4, 174, bottom - 2), DARK)
    for y in (82, 64, 46, 24):
        for column in range(9):
            sunken(draw, 8 + 18 * column, height - y, 16, 16)
    for box in boxes:
        sunken(draw, *box)

    arrow(draw, 176, 0, "#f4f4f4", WHITE, "#b9b9b9")
    arrow(draw, 176, 16, SLOT, SLOT, SLOT)
    sunken(draw, 177, 33, 16, 16)
    sunken(draw, 195, 33, 24, 24)
    flame(draw, 220, 32, False)
    flame(draw, 234, 32, True)
    return img


def main():
    for metal in ("tin", "bronze", "steel", "novium"):
        save(ascii_sprite(INGOT, metal), f"item/{metal}_ingot")
    for metal in ("tin", "novium"):
        save(ascii_sprite(RAW, metal), f"item/raw_{metal}")
    for dust in ("tin", "iron", "copper", "gold", "coal", "novium", "nexite", "quartz"):
        save(ascii_sprite(DUST, dust), f"item/{dust}_dust")
    save(ascii_sprite(DUST, "flour"), "item/flour")
    save(ascii_sprite(DUST, "dough"), "item/dough")
    for metal in ("bronze", "iron", "copper", "gold", "steel"):
        save(ascii_sprite(PLATE, metal), f"item/{metal}_plate")
    save(ascii_sprite(DROP, "sap"), "item/sap")
    save(ascii_sprite(INGOT, "rubber"), "item/rubber")
    save(grinding_wheel(), "item/grinding_wheel")
    save(heating_coil(), "item/heating_coil")
    save(motor(), "item/motor")

    save(ascii_sprite(CRYSTAL, "novium"), "item/novium_crystal")
    save(charged_crystal(), "item/charged_crystal")
    save(ascii_sprite(SHARD, "nexite"), "item/nexite_crystal")
    save(nexite_pearl(), "item/nexite_pearl")
    save(strange_circuit(), "item/strange_circuit")
    save(ascii_sprite(RAW, "silicon"), "item/silicon")
    save(silicon_wafer(), "item/silicon_wafer")
    for kind in CHIPS:
        save(template(kind), f"item/{kind}_template")
    for kind in ("signal", "memory", "quantum"):
        save(circuit(kind), f"item/{kind}_circuit")
        save(chip(kind), f"item/{kind}_chip")
    save(core(True), "item/sender_core")
    save(core(False), "item/receiver_core")
    save(dense_matter(), "item/dense_matter")
    save(singularity("novium"), "item/singularity")
    save(singularity("nexite", True), "item/linked_singularity")

    for rocks, name in ((0, "perfect"), (2, "fine"), (5, "worn"), (9, "spent")):
        save(seed_block(rocks), f"block/{name}_seed_block")
    save(growing_crystal((7, 4, 1, 0), (10, 3, 0.5, 0.5)), "block/small_novium_bud")
    save(growing_crystal((5, 5, 1, -1), (10.5, 5, 1, 1), (8, 7, 1.4, 0)), "block/medium_novium_bud")
    save(growing_crystal((4.5, 7, 1.2, -1.5), (11.5, 6, 1.2, 1.5), (8, 10, 1.9, 0.5)), "block/large_novium_bud")
    save(growing_crystal((3.5, 8, 1.4, -2), (12.5, 9, 1.4, 2), (6, 11, 1.6, -0.8), (9, 14, 2.1, 0.6)), "block/novium_cluster")
    save(rock("meteor", 313), "block/meteor_rock")
    save(rock("ash", 319, 3), "block/ash")
    save(novium_ore(), "block/novium_ore")
    save(scorched_hull(), "block/scorched_hull")
    save(hull_light(), "block/hull_light")
    save(steel_block(), "block/steel_block")
    save(ore_overlay(), "block/tin_ore_overlay")
    save(basic_frame(), "block/basic_frame")
    save(rivets(plate(1)), "block/hull_plating")
    save(machine_hull(), "block/machine_hull")
    save(plate(2), "block/machine_side")
    save(rivets(plate(3)), "block/machine_end")
    front("fuel_generator", generator, 4, 3, generator(0, False))
    front("steam_turbine", turbine, 4, 1)
    front("crusher", crusher, 4, 2)
    front("plate_press", press, 6, 3)
    front("alloy_smelter", smelter, 2, 8, smelter(0, False))
    front("electric_furnace", electric_furnace, 2, 8, electric_furnace(0, False))
    front("etcher", etcher, 4, 4, etcher(0, False))
    front("charger", charger, 2, 3, charger(0, False))
    front("matter_compactor", compactor, 4, 3, compactor(0, False))
    front("resonance_generator", resonance, 4, 6, resonance(0, False))
    front("growth_accelerator", accelerator, 3, 5, accelerator(0, False))
    front("laser_drill", drill, 4, 2, drill(0, False))
    save(solar_cells(), "block/solar_cells")
    for step in range(32):
        save(meteor_compass(step), f"item/meteor_compass_{step:02}")
    for kind in CHARGE_RAMPS:
        for part, up, down in (("single", False, False), ("bottom", True, False), ("middle", True, True), ("top", False, True)):
            for charge in range(5):
                save(battery(kind, up, down, charge), f"block/{kind}_battery_{part}_{charge}")

    save(firebox(False), "block/firebox_front")
    save(firebox(True), "block/firebox_front_lit")
    save(boiler("top", "bottom", "left", "right"), "block/boiler_loose")
    save(boiler("bottom"), "block/boiler_bottom")
    save(boiler(), "block/boiler_middle")
    save(boiler("top"), "block/boiler_top")
    save(brushed("pale"), "block/pale_metal")
    save(brushed("copper"), "block/copper_metal")
    save(brushed("steel"), "block/steel_metal")
    closed = brushed("copper")
    save(closed.point([min(255, int(v * 0.95)) for v in range(256)] + [int(v * 0.35) for v in range(256)] * 2 + list(range(256))), "block/valve_closed")
    save(brushed("sap"), "block/sap")
    save(tank_glass(), "block/tank_glass")
    liquid("steam", "c3cbd1 d3dade e2e7ea f0f3f5 ffffff", 1)

    save(screen(), "gui/container/device")
    save(screen(184), "gui/container/device_tall")
    save(screen(boxes=[(80, 42, 16, 16)]), "gui/container/firebox")
    save(screen(boxes=[(34, 17, 16, 41), (126, 17, 16, 41)]), "gui/container/boiler")
    save(tab_background(), "gui/advancements/backgrounds/power")
    save(rock("meteor", 313).convert("RGB").point(lambda v: int(v * 0.9)), "gui/advancements/backgrounds/crystals")
    network.textures(sys.modules[__name__])
    logistics.textures(sys.modules[__name__])
    far.textures(sys.modules[__name__])
    gear.textures(sys.modules[__name__])
    generator(0).resize((128, 128), Image.Resampling.NEAREST).save(OUT / "icon.png")


if __name__ == "__main__":
    main()
