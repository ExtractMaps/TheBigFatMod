"""Draws the tooltip frames and the letters of the tooltip tags. Run from the quality-of-life folder: python3 tools/tooltips.py

A frame is a 48 pixel square that the game stretches: the 20 pixel corners stay as drawn, the 8 pixels between them repeat.
The text starts 12 pixels in, so nothing may be drawn there. Moving frames are stacked below each other in one image.
"""
import json
import math
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/bigfatmod")
SPRITES = ASSETS / "textures/gui/sprites/tooltip"
SIZE = 48
TEXT = 12  # where the text starts
LINE = 8  # the coloured line of the frame

# outline, dark, middle, light, glow, then the background from top to bottom
TIERS = {
    "common": ("15171a", "4a5057", "868e97", "b9c0c7", "e6ebef", "0e0f12", "1b1e23"),
    "uncommon": ("0b1a0c", "245a2a", "3f9a43", "76d160", "c9f7a5", "070d08", "10261a"),
    "rare": ("08152b", "1d4480", "2f7fd1", "63b9ff", "d3f1ff", "060a14", "0c2140"),
    "epic": ("190a2b", "4c2285", "8442cf", "b982ff", "efd9ff", "0b0612", "251040"),
    "legendary": ("2b1503", "84480d", "cf8417", "ffc23d", "fff2a8", "100a04", "33200a"),
    "artifact": ("240406", "7a1016", "c9252a", "ff5a3c", "ffd08a", "0e0405", "350a0d"),
}


def rgb(code, alpha=255):
    return tuple(bytes.fromhex(code)) + (alpha,)


def mirrored(corner):
    """Turns the top left quarter of a frame into the whole frame."""
    half = SIZE // 2
    img = Image.new("RGBA", (SIZE, SIZE))
    img.paste(corner, (0, 0))
    img.paste(corner.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (half, 0))
    img.paste(img.crop((0, 0, SIZE, half)).transpose(Image.Transpose.FLIP_TOP_BOTTOM), (0, half))
    return img


def sprite(rows, colors):
    """O is the outline, 1 to 4 go from dark to glowing."""
    img = Image.new("RGBA", (24, 24))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), colors["O1234".index(ch)])
    return img


BRACKET = """
........................
........................
........................
........................
....OOOOOOOOOOO.........
....O3333333332O........
....O3222222221O........
....O32OOO22221O........
....O32O4O221OO.........
....O32OOO21O...........
....O322222O............
....O32222O.............
....O3221O..............
....O221O...............
....O21O................
.....OO.................
""".split("\n")[1:-1]

LEAVES = """
........................
........OOO.............
.......O332O..OOO.......
...OO..O3421OO332O......
..O33O.O2421O3421O......
..O342OO1421O421O.......
..O2442O1421221OO.......
...O12442212222222......
....OO1222O.............
.OOOOO2222..............
O3322212................
O344442O................
.O22221O................
..OOO12.................
...OO22.................
..O3212.................
.O3421O.................
.O421O2.................
..OOO.2.................
......2.................
""".split("\n")[1:-1]

CRYSTAL = """
......O.................
.....O4O................
.....O4O..O.............
....O432OO4O............
....O432O432O...........
.OO.O4321432O..O........
O44OO43214321OO4O.......
.O33OO432432OO432O......
..O3221343221332222.....
...OO222432O.OOO........
..OO11133O..............
.O4443332O..............
O43333222O..............
.O222221O...............
..OOO321O...............
...O4321O...............
..O4321O................
...O21O.................
....O2..................
.....2..................
""".split("\n")[1:-1]

HORN = """
O.......................
4O......................
34O...OOOO..............
O34OOO3343O..O..........
.O3433222243O4O.........
.O43222O11223432O.......
..O322O44O1122221OO.....
..O22O4334O1OO1222222...
..O32O4334O.............
..O421O44O..............
.O32211OO...............
.O3222O.................
..O422O.................
...O32O.................
..O432O.................
...O21O.................
....O2O.................
....O2..................
.....2..................
.....2..................
""".split("\n")[1:-1]


def gear(colors, turn):
    """A gear behind the corner of the frame, turned by a part of one tooth."""
    img = Image.new("RGBA", (24, 24))
    center, teeth = 6.5, 8
    for y in range(14):
        for x in range(14):
            if x >= TEXT and y >= TEXT:
                continue
            dx, dy = x - center, y - center
            distance = math.hypot(dx, dy)
            angle = (math.atan2(dy, dx) / math.tau * teeth + turn) % 1
            reach = 6.6 if angle < 0.5 else 4.9
            if distance > reach:
                continue
            if distance < 1.2:
                shade = 0
            elif distance < 2.3:
                shade = 4
            elif distance > reach - 1:
                shade = 1
            elif distance < 3.4:
                shade = 2
            else:
                shade = 3 if dx + dy < 1 else 2
            img.putpixel((x, y), colors[shade])
    return img


def epic_star(colors, phase):
    """A star stone that breathes, held by two blades that lie on the frame."""
    img = Image.new("RGBA", (24, 24))
    for i in range(6, 20):
        thickness = 2 if i < 13 else 1
        for t in range(-thickness, thickness + 1):
            shade = 0 if abs(t) == thickness else (3 if t <= 0 else 2)
            for at in ((i, 7 + t), (7 + t, i)):
                if not (at[0] >= TEXT and at[1] >= TEXT):
                    img.putpixel(at, colors[shade])
    pulse = (math.sin(phase * math.tau) + 1) / 2
    for y in range(14):
        for x in range(14):
            dx, dy = abs(x - 7), abs(y - 7)
            star = dx + dy + 1.2 * min(dx, dy)
            if star <= 6.6 and not (x >= TEXT and y >= TEXT):
                level = star - 1.6 * pulse
                img.putpixel((x, y), colors[4 if level < 1 else 3 if level < 2.6 else 2 if level < 4 else 1 if level < 5.6 else 0])
    return img


def glowing(img, colors, phase):
    """Lets the two lightest shades wander between each other, so that a stone seems lit from inside."""
    out = img.copy()
    for y in range(24):
        for x in range(24):
            pixel = img.getpixel((x, y))
            if pixel in (colors[3], colors[4]):
                wave = math.sin((phase + (x + y) / 18) * math.tau)
                out.putpixel((x, y), colors[4] if wave > 0.45 else colors[3] if wave > -0.6 else colors[2])
    return out


def quarter(name, colors, phase):
    """One corner: two lines, then the ornament on top."""
    img = Image.new("RGBA", (24, 24))
    lines = [(LINE - 1, colors[0]), (LINE, colors[2]), (LINE + 1, colors[0])]
    if name in ("epic", "legendary", "artifact"):
        lines = [(LINE - 2, colors[0]), (LINE - 1, colors[2]), (LINE, colors[3]), (LINE + 1, colors[0])]
    for at, color in lines:
        for i in range(at, 24):
            img.putpixel((i, at), color)
            img.putpixel((at, i), color)
    if name == "common":
        ornament = sprite(BRACKET, colors)
    elif name == "uncommon":
        ornament = sprite(LEAVES, colors)
    elif name == "rare":
        ornament = glowing(sprite(CRYSTAL, colors), colors, phase)
    elif name == "epic":
        ornament = epic_star(colors, phase)
    elif name == "legendary":
        ornament = gear(colors, phase)
    else:
        ornament = glowing(sprite(HORN, colors), colors, phase)
    img.alpha_composite(ornament)
    for y in range(TEXT, 24):
        for x in range(TEXT, 24):
            assert img.getpixel((x, y))[3] == 0, f"{name} draws over the text"
    return img


def background(top, bottom):
    img = Image.new("RGBA", (SIZE, SIZE))
    inside = SIZE - 2 * LINE
    for y in range(inside):
        # Steps of 4 pixels, so that it looks like pixel art and not like a smooth blend.
        part = (y // 4) / (inside // 4 - 1)
        color = tuple(round(a + (b - a) * part) for a, b in zip(rgb(top)[:3], rgb(bottom)[:3])) + (244,)
        for x in range(inside):
            img.putpixel((LINE + x, LINE + y), color)
    return img


def save(frames, name, border, time=None, stretch=False):
    strip = Image.new("RGBA", (SIZE, SIZE * len(frames)))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, SIZE * i))
    SPRITES.mkdir(parents=True, exist_ok=True)
    strip.save(SPRITES / f"{name}.png")
    scaling = {"type": "nine_slice", "width": SIZE, "height": SIZE, "border": border}
    if stretch:
        scaling["stretch_inner"] = True
    meta = {"gui": {"scaling": scaling}}
    if len(frames) > 1:
        meta["animation"] = {"frametime": time, "width": SIZE, "height": SIZE}
    (SPRITES / f"{name}.png.mcmeta").write_text(json.dumps(meta, indent=2) + "\n")


# Letters of the tags, 5 pixels high.
LETTERS = {
    "A": ".#. #.# ### #.# #.#", "B": "##. #.# ##. #.# ##.", "C": ".## #.. #.. #.. .##", "D": "##. #.# #.# #.# ##.",
    "E": "### #.. ##. #.. ###", "F": "### #.. ##. #.. #..", "G": ".## #.. #.# #.# .##", "H": "#.# #.# ### #.# #.#",
    "I": "# # # # #", "J": "..# ..# ..# #.# .#.", "K": "#.# #.# ##. #.# #.#", "L": "#.. #.. #.. #.. ###",
    "M": "#...# ##.## #.#.# #...# #...#", "N": "#..# ##.# #.## #..# #..#", "O": ".#. #.# #.# #.# .#.", "P": "##. #.# ##. #.. #..",
    "Q": ".#. #.# #.# ##. .##", "R": "##. #.# ##. #.# #.#", "S": ".## #.. .#. ..# ##.", "T": "### .#. .#. .#. .#.",
    "U": "#.# #.# #.# #.# ###", "V": "#...# #...# .#.#. .#.#. ..#..", "W": "#...# #...# #.#.# ##.## #...#", "X": "#.# #.# .#. #.# #.#",
    "Y": "#.# #.# .#. .#. .#.", "Z": "### ..# .#. #.. ###", " ": ". . . . .", "-": ".. .. ## .. ..",
    "0": "### #.# #.# #.# ###", "1": ".# ## .# .# .#", "2": "##. ..# .#. #.. ###", "3": "##. ..# .#. ..# ##.",
    "4": "#.# #.# ### ..# ..#", "5": "### #.. ##. ..# ##.", "6": ".## #.. ### #.# ###", "7": "### ..# .#. .#. .#.",
    "8": "### #.# ### #.# ###", "9": "### #.# ### ..# ##.",
}
# The plate behind the letters, from top to bottom. The game multiplies it with the colour of the tag.
PLATE = [150, 104, 92, 92, 92, 92, 92, 84, 58]


def font():
    """Every letter brings its own piece of the plate, so that a tag can hold any word in any colour."""
    cell = 7
    chars = list(LETTERS) + ["\ue000", "\ue001"]
    sheet = Image.new("RGBA", (cell * len(chars), 9))
    for i, char in enumerate(chars):
        rows = LETTERS[char].split(" ") if char in LETTERS and char != " " else None
        width = len(rows[0]) + 1 if rows else 2 if char == " " else 2 if char == "\ue000" else 1
        for y in range(9):
            for x in range(width):
                edge = char == "\ue000" and x == 0 or char == "\ue001"
                if edge and y in (0, 8):
                    continue
                v = PLATE[y] if not edge else min(PLATE[y] + 20, 130)
                if rows and 2 <= y < 7 and x < width - 1 and rows[y - 2][x] == "#":
                    v = 255
                sheet.putpixel((i * cell + x, y), (v, v, v, 255))
    path = ASSETS / "textures/font/tag.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)
    definition = {
        "providers": [
            {"type": "space", "advances": {"\u200c": -1}},
            {"type": "bitmap", "file": "bigfatmod:font/tag.png", "height": 9, "ascent": 7, "chars": ["".join(chars)]},
            {"type": "reference", "id": "minecraft:default"},
        ]
    }
    (ASSETS / "font").mkdir(exist_ok=True)
    (ASSETS / "font/tag.json").write_text(json.dumps(definition, indent=2) + "\n")


# The pale steel of the machines, like the icon of The Big Fat Mod, with a heart and a star in place of the fire.
ICON = """
aaaaaaaaaaaaaaab
accccccccccccccb
acddddddddddddcb
aedffffffffyfhcb
acdfddddddywyhcb
acdfdddddddyfhcb
acdfddddddddfhcb
acdfdooddoodfhcb
acdfopooooorfhcb
acdfooooooorfhcb
acdfdoooorrdfhcb
acdfddoorrddfhcb
acdfdddordddfhcb
acdhhhhhhhhhhhcb
aeeeeeeeeeeeeeeb
abbbbbbbbbbbbbbb
"""
ICON_COLORS = {
    "a": "f4f6fa", "b": "717b90", "c": "dbe1ea", "d": "272d3d", "e": "bcc5d3", "f": "343b4e", "h": "4d566b",
    "o": "e8453c", "r": "a82433", "p": "ffc2b0", "y": "f2bd55", "w": "ffe7ad",
}


def icon():
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ICON.split()):
        for x, dot in enumerate(row):
            img.putpixel((x, y), rgb(ICON_COLORS[dot]))
    path = Path("src/main/resources/assets/bigfatmod_qol/icon.png")
    path.parent.mkdir(parents=True, exist_ok=True)
    img.resize((128, 128), Image.Resampling.NEAREST).save(path)


BUTTONS = {
    # Three bars, from long to short
    "sort": ["######", "......", "####..", "......", "##...."],
    # An arrow into a tray
    "deposit": ["..##..", "..##..", "######", ".####.", "..##.."],
}


def buttons():
    """Small square buttons for the inventory and the gear button for the settings, each with a brighter one for the mouse."""
    folder = ASSETS / "textures/gui/sprites/button"
    folder.mkdir(parents=True, exist_ok=True)
    for suffix, edge, light, face, shade, ink in (
        ("", "2b2f35", "b9c0c7", "868e97", "5a616a", "ffffff"),
        ("_highlighted", "ffffff", "ffe08a", "cf8417", "84480d", "fff2a8"),
    ):
        for name, size in (("sort", 10), ("deposit", 10), ("settings", 20)):
            img = Image.new("RGBA", (size, size), rgb(edge))
            img.paste(rgb(shade), (1, 1, size - 1, size - 1))
            img.paste(rgb(light), (1, 1, size - 2, size - 2))
            img.paste(rgb(face), (2, 2, size - 2, size - 2))
            if name == "settings":
                for y in range(size):
                    for x in range(size):
                        dx, dy = x - 9.5, y - 9.5
                        away = math.hypot(dx, dy)
                        tooth = math.cos(8 * math.atan2(dy, dx)) > 0
                        if 2.2 < away < (7.2 if tooth else 5.2):
                            img.putpixel((x, y), rgb(ink))
                        elif 2.2 < math.hypot(dx - 1, dy - 1) < 6.2 and away >= 5.2:
                            img.putpixel((x, y), rgb(shade))
            else:
                for y, row in enumerate(BUTTONS[name]):
                    for x, ch in enumerate(row):
                        if ch == "#":
                            img.putpixel((x + 2, y + (3 if name == "sort" else 2)), rgb(ink))
            img.save(folder / f"{name}{suffix}.png")


# The pictures of the categories in the settings, 11 by 11
CATEGORIES = {
    "items": "...........|.#########.|.#.......#.|.#.#####.#.|.#.......#.|.#.###...#.|.#.......#.|.#.####..#.|.#.......#.|.#########.|...........",
    "mining": "...####....|.....####..|.......###.|......#.##.|.....#...##|....#....##|...#.....##|..#.......#|.#.........|#..........|...........",
    "hud": "###########|#.........#|#.###.....#|#.###.....#|#.........#|#.........#|#.........#|#.........#|#..#####..#|#.........#|###########",
    "map": "...........|##...##...#|#.#.#..#.##|#..#...#..#|#..#...#..#|#..#...#..#|#..#...#..#|#..#...#..#|##.#..##.##|..##....##.|...........",
    "view": "...........|...........|...#####...|..#.....#..|.#..###..#.|#..#####..#|.#..###..#.|..#.....#..|...#####...|...........|...........",
    "menus": "...........|###########|#.........#|#.#.#####.#|#.........#|#.#.###...#|#.........#|###########|..##.......|..#........|...........",
    "machines": "....###....|.#..###..#.|..#######..|..##...##..|###.....###|###.....###|###.....###|..##...##..|..#######..|.#..###..#.|....###....",
    "terminals": "###########|#.........#|#.##.##.#.#|#.........#|#.##.##.#.#|#.........#|###########|....###....|....###....|..#######..|...........",
    "help": "...#####...|..#.....#..|.#..###..#.|#..#...#..#|#......#..#|#.....#...#|#....#....#|#.........#|.#...#...#.|..#.....#..|...#####...",
    "other": "...........|.#########.|...........|...........|.#########.|...........|...........|.#########.|...........|...........|...........",
}


def categories():
    folder = ASSETS / "textures/gui/sprites/settings"
    folder.mkdir(parents=True, exist_ok=True)
    for name, picture in CATEGORIES.items():
        img = Image.new("RGBA", (11, 11))
        for y, row in enumerate(picture.split("|")):
            assert len(row) == 11, (name, row)
            for x, dot in enumerate(row):
                if dot == "#":
                    img.putpixel((x, y), rgb("ffffff"))
        img.save(folder / f"{name}.png")


STAR = ["....1....", "...111...", "...121...", "111222111", ".1222221.", "..12221..", ".1221221.", ".121.121.", "111...111"]


def stars():
    """The star next to a world: gold for a favourite, and only its edge if it is not one yet."""
    folder = ASSETS / "textures/gui/sprites/world_list"
    folder.mkdir(parents=True, exist_ok=True)
    for name, edge, inside in (("star", "cf8417", "ffe08a"), ("star_empty", "868e97", None), ("star_empty_highlighted", "ffe08a", None)):
        img = Image.new("RGBA", (9, 9))
        for y, row in enumerate(STAR):
            for x, ch in enumerate(row):
                color = {"1": edge, "2": inside}.get(ch)
                if color:
                    img.putpixel((x, y), rgb(color))
        img.save(folder / f"{name}.png")


def main():
    buttons()
    stars()
    for name, (*codes, top, bottom) in TIERS.items():
        colors = [rgb(c) for c in codes]
        count, time = {"rare": (12, 3), "epic": (12, 3), "legendary": (8, 3), "artifact": (12, 2)}.get(name, (1, None))
        save([mirrored(quarter(name, colors, i / count)) for i in range(count)], f"{name}_frame", 20, time)
        save([background(top, bottom)], f"{name}_background", 10, stretch=True)
    font()
    icon()
    categories()


if __name__ == "__main__":
    main()
