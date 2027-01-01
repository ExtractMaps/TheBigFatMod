"""Draws every texture of the mod. Run from the repository root: python3 tools/textures.py

Each material has one colour ramp, from darkest to lightest, so that all its items match.
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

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
    "brick": "4a241c 6b3428 8a4535 a05643 b56d57 c98a74",
    "stone": "4b4a48 666563 7d7c79 93918d a8a6a1 bebbb5",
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


def hammer():
    """Handle from the bottom left to the top right, with the head lying across its upper end."""
    img = blank()
    wood = RAMPS["wood"]
    for i in range(11):
        x, y = 1 + i, 14 - i
        img.putpixel((x, y - 1), wood[5 if i % 3 == 0 else 4])
        img.putpixel((x, y), wood[3])
        img.putpixel((x + 1, y), wood[1])
    # Distances along the head and along the handle, in diagonal steps from the head's centre.
    head = lambda x, y: abs((x - 10.5) + (y - 4.5)) <= 7 and abs((x - 10.5) - (y - 4.5)) <= 3.5 and 0 <= x < 16 and 0 <= y < 16
    img.alpha_composite(shade_mask(head, "iron"))
    return img


def gear(ramp):
    def inside(x, y):
        dx, dy = x - 7.5, y - 7.5
        r, a = math.hypot(dx, dy), math.atan2(dy, dx)
        tooth = math.cos(8 * a) > 0.05
        return 1.9 < r < (7.9 if tooth else 5.9)

    return shade_mask(inside, ramp)


def noise_tile(ramp, shades, seed):
    rng = random.Random(seed)
    img = blank()
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), RAMPS[ramp][rng.choice(shades)])
    # Short sideways runs read as cut stone instead of static.
    for _ in range(26):
        x, y, n = rng.randrange(16), rng.randrange(16), rng.randint(2, 4)
        c = RAMPS[ramp][rng.choice(shades)]
        for i in range(n):
            img.putpixel(((x + i) % 16, y), c)
    return img


def planks(seed, vertical=False):
    rng = random.Random(seed)
    img = blank()
    for y in range(16):
        board, row = divmod(y, 4)
        shade = 3
        for x in range(16):
            if row == 3:
                s = 1
            elif row == 0:
                s = 4
            else:
                if rng.random() < 0.28:
                    shade = rng.choice([2, 3, 3, 4])
                s = shade
            if row != 3 and x == (5 + board * 7) % 16:
                s = 1
            img.putpixel((x, y), RAMPS["wood"][s])
    return img.transpose(Image.Transpose.ROTATE_90) if vertical else img


def timber_frame():
    img = planks(3)
    wood, bronze = RAMPS["wood"], RAMPS["bronze"]
    dark = [tuple(int(c * 0.72) for c in p[:3]) + (255,) for p in wood]
    for y in range(16):
        for x in range(16):
            d = min(x, y, 15 - x, 15 - y)
            if d < 3:
                lit = d == 0 and (x == d or y == d)
                img.putpixel((x, y), dark[5 if lit else 3 if d == 1 else 2 if d == 0 else 4])
            elif d == 3 and (x == 3 or y == 3):
                img.putpixel((x, y), wood[0])
    for cx, cy in ((0, 0), (12, 0), (0, 12), (12, 12)):
        for y in range(4):
            for x in range(4):
                s = 4 if x == 0 or y == 0 else 1 if x == 3 or y == 3 else 3
                img.putpixel((cx + x, cy + y), bronze[s])
        img.putpixel((cx + 1, cy + 1), bronze[5])
        img.putpixel((cx + 2, cy + 2), bronze[0])
    return img


def tub_side():
    """Upright staves with two bronze hoops. The model uses the lower nine rows."""
    rng = random.Random(7)
    img = blank()
    for x in range(16):
        base = [4, 3, 3, 1][x % 4]
        for y in range(16):
            s = base if x % 4 == 3 or rng.random() > 0.18 else base - 1
            img.putpixel((x, y), RAMPS["wood"][s])
        for y, s in ((8, 4), (9, 2), (13, 4), (14, 2)):
            img.putpixel((x, y), RAMPS["bronze"][s if x % 4 != 3 else s - 1])
    return img


def millstone_top():
    img = noise_tile("stone", [3, 4, 4], 11)
    stone = RAMPS["stone"]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            # Curved furrows, like a dressed millstone.
            if 3.2 < r < 6.9 and math.cos(8 * a + r * 0.5) > 0.55:
                img.putpixel((x, y), stone[1])
            elif r >= 6.9:
                img.putpixel((x, y), stone[2])
            elif r <= 3.2:
                img.putpixel((x, y), RAMPS["bronze"][3 if (x + y) % 3 else 4])
    return img


def shaft_side():
    """Four columns used: lit on the left, dark on the right, with a collar near each end."""
    img = blank()
    bronze = RAMPS["bronze"]
    for y in range(16):
        for x in range(16):
            s = [4, 3, 3, 1][x % 4]
            if y in (1, 14):
                s = [5, 4, 4, 2][x % 4]
            elif y in (0, 2, 13, 15):
                s = [2, 1, 1, 0][x % 4]
            elif (y * 5 + x * 3) % 11 == 0:
                s = max(s - 1, 1)
            img.putpixel((x, y), bronze[s])
    return img


def shaft_end():
    img = blank()
    for y in range(16):
        for x in range(16):
            u, v = x % 4, y % 4
            s = 1 if u in (0, 3) or v in (0, 3) else 4
            img.putpixel((x, y), RAMPS["bronze"][s])
    return img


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


def arrow(draw, x, y, face, light, shadow):
    """A long arrow, 62 by 15. It has a light top edge and a dark bottom edge where those colours are given."""
    for dx in range(62):
        reach = 2 if dx < 54 else 61 - dx
        for dy in range(7 - reach, 8 + reach):
            color = light if dy == 7 - reach else shadow if dy == 7 + reach else face
            draw.point((x + dx, y + dy), color)


def screen(slots, arrows=True, gauges=(), flame=None):
    """The 176 by 166 window, in vanilla's greys. To the right of it are the filled arrow and the burning flame."""
    img = Image.new("RGBA", (256, 256))
    draw = ImageDraw.Draw(img)
    panel, white, dark, slot, slot_dark = "#c6c6c6", "#ffffff", "#555555", "#8b8b8b", "#373737"
    draw.rectangle((2, 0, 173, 165), "#000000")
    draw.rectangle((0, 2, 175, 163), "#000000")
    draw.rectangle((1, 1, 174, 164), "#000000")
    draw.rectangle((3, 1, 172, 164), panel)
    draw.rectangle((1, 3, 174, 162), panel)
    draw.rectangle((2, 2, 173, 163), panel)
    draw.rectangle((2, 1, 171, 2), white)
    draw.rectangle((1, 2, 2, 161), white)
    draw.rectangle((4, 163, 173, 164), dark)
    draw.rectangle((173, 4, 174, 163), dark)

    slots = slots + [(8 + 18 * column, y) for y in (84, 102, 120, 142) for column in range(9)]
    for x, y in slots:
        draw.rectangle((x - 1, y - 1, x + 16, y + 16), slot)
        draw.line((x - 1, y - 1, x + 15, y - 1), slot_dark)
        draw.line((x - 1, y - 1, x - 1, y + 15), slot_dark)
        draw.line((x, y + 16, x + 16, y + 16), white)
        draw.line((x + 16, y, x + 16, y + 16), white)

    for x, y, w, h in gauges:
        draw.rectangle((x - 1, y - 1, x + w, y + h), "#2b2b30")
        draw.line((x - 1, y - 1, x + w - 1, y - 1), slot_dark)
        draw.line((x - 1, y - 1, x - 1, y + h - 1), slot_dark)
        draw.line((x, y + h, x + w, y + h), white)
        draw.line((x + w, y, x + w, y + h), white)
    if arrows:
        arrow(draw, 57, 43, slot, slot, slot)
    arrow(draw, 176, 0, "#f4f4f4", white, "#b9b9b9")
    for i, row in enumerate(FLAME.strip("\n").split("\n")):
        for j, ch in enumerate(row):
            if ch != ".":
                draw.point((176 + j, 16 + i), ["#b8320a", "#f07818", "#ffc53a", "#fff3b0"][int(ch)])
                if flame:
                    draw.point((flame[0] + j, flame[1] + i), slot)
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


def bricks(seed=2):
    """Staggered bricks, 8 by 4."""
    rng = random.Random(seed)
    img = blank()
    for y in range(16):
        row, line = divmod(y, 4)
        shade = {}
        for x in range(16):
            u = (x + 4 * (row % 2)) % 16
            brick = u // 8
            if line == 3 or u % 8 == 7:
                img.putpixel((x, y), RAMPS["stone"][1])
                continue
            shade.setdefault(brick, random.Random(seed * 100 + row * 7 + brick).choice([2, 3, 3]))
            s = shade[brick] + (1 if line == 0 and u % 8 < 6 else 0) - (1 if rng.random() < 0.15 else 0)
            img.putpixel((x, y), RAMPS["brick"][s])
    return img


def firebox_front(lit):
    """Bricks around an opening with bars."""
    img = bricks()
    fire = ["#7a1c06", "#c94a0c", "#f78a1d", "#ffc84a", "#fff0a8"]
    draw = ImageDraw.Draw(img)
    for y in range(4, 14):
        for x in range(3, 13):
            if x in (3, 12) or y in (4, 13):
                draw.point((x, y), RAMPS["steel"][2 if y == 4 else 1])
            elif x in (6, 9):
                draw.point((x, y), RAMPS["steel"][1 if lit else 2])
            elif lit:
                heat = (y - 5) * 0.45 + 1.1 * math.sin(x * 1.7 + y * 0.6)
                draw.point((x, y), fire[max(0, min(4, int(heat)))])
            else:
                draw.point((x, y), RAMPS["coal"][1 if y > 10 and (x + y) % 2 else 0])
    return img


def riveted(ramp, seed, edges=(), rivets=True, border=None):
    """A metal plate. Edges get a raised band in the border's colours."""
    rng = random.Random(seed)
    img = blank()
    for y in range(16):
        for x in range(0, 16, 4):
            # Short brush strokes, and only slightly darker ones, so that a wall of these stays calm.
            s = 3 if rng.random() > 0.18 else 2
            for i in range(4):
                img.putpixel((x + i, y), RAMPS[ramp][s])
    d = {"top": lambda x, y: y, "bottom": lambda x, y: 15 - y, "left": lambda x, y: x, "right": lambda x, y: 15 - x}
    for y in range(16):
        for x in range(16):
            near = [(d[e](x, y), e) for e in edges]
            if near and min(near)[0] < 3:
                depth, e = min(near)
                light = e in ("top", "left")
                s = (4 if light else 3, 3, 1)[depth]
                img.putpixel((x, y), RAMPS[border or ramp][s])
                along = x if e in ("top", "bottom") else y
                if rivets and depth == 1 and along % 4 == 1:
                    img.putpixel((x, y), RAMPS[border or ramp][5])
    return img


def boiler_wall(*edges):
    """Plates that overlap at the left, held by a row of rivets."""
    img = riveted("iron", 3)
    for y in range(16):
        img.putpixel((0, y), RAMPS["iron"][1])
        img.putpixel((1, y), RAMPS["iron"][4])
        if y % 4 == 2:
            img.putpixel((3, y), RAMPS["iron"][5])
            img.putpixel((3, y + 1), RAMPS["iron"][1])
    for x in range(16):
        img.putpixel((x, 15), RAMPS["iron"][1])
    band = riveted("iron", 3, edges, border="bronze")
    for e in edges:
        box = (0, 0, 16, 3) if e == "top" else (0, 13, 16, 16)
        img.paste(band.crop(box), box[:2])
    return img


def steel_frame():
    img = riveted("steel", 5, ("top", "bottom", "left", "right"))
    for i in range(3, 13):
        for x in (i, 15 - i):
            for w in (0, 1):
                img.putpixel((min(12, x + w), i), RAMPS["steel"][4 if w == 0 else 1])
    for cx, cy in ((0, 0), (12, 0), (0, 12), (12, 12)):
        for y in range(4):
            for x in range(4):
                img.putpixel((cx + x, cy + y), RAMPS["bronze"][4 if x == 0 or y == 0 else 1 if x == 3 or y == 3 else 3])
        img.putpixel((cx + 1, cy + 1), RAMPS["bronze"][5])
    return img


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


def steam_background():
    """Dim bricks for the second tab."""
    return bricks(6).convert("RGB").point(lambda v: int(v * 0.6))


def wheel_beam():
    """Dark wood with a light edge, for the thin beams of the water wheel."""
    rng = random.Random(3)
    img = blank()
    for y in range(16):
        for x in range(16):
            shade = 3 if y % 16 == 0 else 2 if rng.random() > 0.25 else 1
            img.putpixel((x, y), RAMPS["wood"][shade + (1 if x % 8 == 3 else 0)])
    return img


def brushed(ramp):
    """Brushed metal without a pattern, so that it can wrap around any shape."""
    rng = random.Random(9)
    img = blank()
    for y in range(16):
        shade = rng.choice([2, 3, 3])
        for x in range(16):
            img.putpixel((x, y), RAMPS[ramp][min(4, shade + (1 if rng.random() < 0.15 else 0))])
    return img


def sail():
    """Off-white cloth with a weave and two seams."""
    rng = random.Random(4)
    img = blank()
    for y in range(16):
        for x in range(16):
            shade = 2 if x in (5, 10) else 4 if (x + y) % 2 else 3
            if rng.random() < 0.08:
                shade = 2
            img.putpixel((x, y), RAMPS["flour"][shade])
    return img


def clutch(on):
    """Planks with a round plate that carries a redstone light."""
    img = planks(5)
    light = ["#ff4a30", "#ffb09a"] if on else ["#5a1410", "#7d2a22"]
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 4.6:
                img.putpixel((x, y), RAMPS["iron"][1 if r > 3.7 else 3])
    ImageDraw.Draw(img).rectangle((6, 6, 9, 9), light[0])
    ImageDraw.Draw(img).point((6, 6), light[1])
    return img


def belt():
    """Ribbed rubber with arrows that point up. The moving one is a strip of 4 pictures, each 2 pixels further."""
    still = blank()
    for y in range(16):
        for x in range(16):
            shade = 1 if y % 4 == 3 else 3 if y % 4 == 0 else 2
            if x in (0, 15):
                shade = 0
            # Two arrows, 8 pixels apart.
            if y % 8 == 1 + int(abs(x - 7.5)) and abs(x - 7.5) < 4:
                shade = 5
            still.putpixel((x, y), RAMPS["rubber"][shade])
    save(still, "block/belt")
    strip = Image.new("RGBA", (16, 64))
    for i in range(4):
        for y in range(16):
            strip.paste(still.crop((0, (y + 2 * i) % 16, 16, (y + 2 * i) % 16 + 1)), (0, 16 * i + y))
    save(strip, "block/belt_moving")
    (OUT / "textures/block/belt_moving.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": 1\n  }\n}\n')


def hatch_opening():
    """Looking into the wide end of the hatch."""
    img = brushed("bronze")
    for y in range(16):
        for x in range(16):
            d = min(x, y, 15 - x, 15 - y)
            if d >= 3:
                img.putpixel((x, y), RAMPS["coal"][min(3, 5 - d) if d < 5 else 0])
    return img


def technology_background():
    """Dim planks, so that the steps of the advancement tab stand out."""
    return planks(11).convert("RGB").point(lambda v: int(v * 0.62))


def main():
    for metal in ("tin", "bronze", "steel"):
        save(ascii_sprite(INGOT, metal), f"item/{metal}_ingot")
    save(ascii_sprite(RAW, "tin"), "item/raw_tin")
    for dust in ("tin", "iron", "copper", "gold", "coal"):
        save(ascii_sprite(DUST, dust), f"item/{dust}_dust")
    save(ascii_sprite(DUST, "flour"), "item/flour")
    blend = ascii_sprite(DUST, "copper")
    grains = ascii_sprite(DUST, "tin")
    for y in range(16):
        for x in range(16):
            if (x * 7 + y * 5) % 4 == 0 and blend.getpixel((x, y))[3]:
                blend.putpixel((x, y), grains.getpixel((x, y)))
    save(blend, "item/bronze_blend")
    for plate in ("bronze", "iron", "copper", "gold", "steel"):
        save(ascii_sprite(PLATE, plate), f"item/{plate}_plate")
    save(gear("bronze"), "item/bronze_gear")
    save(hammer(), "item/forge_hammer")

    save(ore_overlay(), "block/tin_ore_overlay")
    save(timber_frame(), "block/timber_frame")
    save(planks(5), "block/timber")
    save(tub_side(), "block/millstone_tub")
    save(millstone_top(), "block/millstone_top")
    save(noise_tile("stone", [2, 3, 3, 4], 21), "block/millstone_stone")
    save(shaft_side(), "block/shaft_side")
    save(shaft_end(), "block/shaft_end")
    save(wheel_beam(), "block/wheel_beam")
    save(brushed("bronze"), "block/cog_metal")
    save(brushed("iron"), "block/iron_metal")
    belt()
    save(hatch_opening(), "block/hatch_opening")
    save(brushed("sap"), "block/sap")
    save(ascii_sprite(DUST, "dough"), "item/dough")
    save(ascii_sprite(DROP, "sap"), "item/sap")
    save(ascii_sprite(INGOT, "rubber"), "item/rubber")
    save(screen([(34, 42), (126, 42)]), "gui/container/one_input")
    save(screen([(16, 24), (34, 24), (16, 42), (34, 42), (126, 42)]), "gui/container/four_inputs")
    save(sail(), "block/sail")
    save(clutch(False), "block/clutch")
    save(clutch(True), "block/clutch_on")
    save(technology_background(), "gui/advancements/backgrounds/technology")

    save(bricks(), "block/firebox_side")
    save(firebox_front(False), "block/firebox_front")
    save(firebox_front(True), "block/firebox_front_lit")
    save(steel_frame(), "block/steel_frame")
    every = ("top", "bottom", "left", "right")
    save(riveted("iron", 3, every, border="bronze"), "block/boiler_loose")
    save(boiler_wall("bottom"), "block/boiler_bottom")
    save(boiler_wall(), "block/boiler_middle")
    save(boiler_wall("top"), "block/boiler_top")
    save(brushed("copper"), "block/copper_metal")
    save(brushed("steel"), "block/steel_metal")
    save(brushed("brick"), "block/valve_closed")
    save(tank_glass(), "block/tank_glass")
    liquid("steam", "c3cbd1 d3dade e2e7ea f0f3f5 ffffff", 1)
    liquid("molten_iron", "c2380c e0560f f57a1b ffa53a ffd277", 2)
    liquid("molten_copper", "b8340f d9501c ef6c33 ff9257 ffc08f", 3)
    liquid("molten_gold", "d97a08 f09c12 fbbd2a ffd955 fff29c", 4)
    liquid("molten_tin", "8f9aa6 a9b4be c3ccd4 dce3e8 f6f9fa", 5)
    liquid("molten_bronze", "a8560f c87218 e0912c f2b04c ffd583", 6)
    liquid("molten_steel", "b5401e d96a3a ee9562 fcc091 ffe7c8", 7)
    save(screen([(80, 42)], False, flame=(81, 24)), "gui/container/firebox")
    save(screen([], gauges=[(34, 17, 16, 41), (126, 17, 16, 41)]), "gui/container/boiler")
    save(screen([(16, 42), (34, 42)], gauges=[(126, 17, 16, 41)]), "gui/container/crucible")
    save(screen([(126, 42)], gauges=[(34, 17, 16, 41)]), "gui/container/casting_table")
    save(screen([(34, 42), (126, 42)], gauges=[(12, 17, 10, 41)]), "gui/container/steam_hammer")
    save(steam_background(), "gui/advancements/backgrounds/steam")

    icon = Image.new("RGBA", (128, 128))
    icon.alpha_composite(timber_frame().resize((128, 128), Image.Resampling.NEAREST))
    icon.alpha_composite(gear("bronze").resize((96, 96), Image.Resampling.NEAREST), (16, 16))
    icon.save(OUT / "icon.png")


if __name__ == "__main__":
    main()
