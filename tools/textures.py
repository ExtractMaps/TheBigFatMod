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


def screen(slots):
    """The 176 by 166 window, in vanilla's greys. To the right of it is the filled arrow."""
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

    arrow(draw, 57, 43, slot, slot, slot)
    arrow(draw, 176, 0, "#f4f4f4", white, "#b9b9b9")
    return img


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
    for metal in ("tin", "bronze"):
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
    for plate in ("bronze", "iron", "copper", "gold"):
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

    icon = Image.new("RGBA", (128, 128))
    icon.alpha_composite(timber_frame().resize((128, 128), Image.Resampling.NEAREST))
    icon.alpha_composite(gear("bronze").resize((96, 96), Image.Resampling.NEAREST), (16, 16))
    icon.save(OUT / "icon.png")


if __name__ == "__main__":
    main()
