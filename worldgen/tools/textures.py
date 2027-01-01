"""Draws every texture of the world part. Run from the worldgen folder: python3 tools/textures.py [contact-sheet.png]

Leaves and hedges are drawn in grey, because the game colours them by biome.
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/bigfatmod/textures")
RAMPS = {
    "willow": "4a4526 655f36 7d7646 918a55 a39c65 b5af78",
    "willow_bark": "2b2a22 3b392e 4c493b 5d5a49 6e6a57 807c67",
    "maple": "6b3a22 8d5230 a9663c bd7a4a cf8f5c e0a874",
    "maple_bark": "2e2622 40352f 53463e 66574d 7a695d 8e7c6e",
    "larch": "74462f 966042 b17a56 c48d67 d5a27c e6ba96",
    "larch_bark": "2f1d16 47291d 5f3827 764833 8c5a42 a06e54",
    "heather": "5d2f63 7f4288 a35bab c482c8 e0aee0",
    "cranberry": "6e0f1a 9c1626 cc2a36 ec6a66",
    "grey": "4a4a4a 6e6e6e 8f8f8f adadad c9c9c9 e6e6e6",
    "stone": "4b4a48 666563 7d7c79 93918d a8a6a1 bebbb5",
    "moss": "36481f 4a6128 5f7a33 759341",
    "thatch": "6b5320 8d6f2b ab8a39 c7a64c dcc067 eed88a",
    "stem": "2f5a1e 3f7528 549236 6fae48",
    "bluebell": "2f2f86 4444b4 5f62d8 8488ee b2b6fb",
    "apple": "7a1414 b02020 d83a32 f0786a",
    "pear": "6f7a1a 9aa82a c3cf48 e4ea86",
    "plum": "35164f 542478 7638a3 a468cf",
    "chain": "1f2433 343b50 4d5670 6b7590",
    "reed": "4d5a24 687a32 879a45 a8b961",
    "palm": "8a6236 a87c48 c0955c d2ab72 e2c08a f0d5a6",
    "palm_bark": "4f3a22 6a5030 846640 9c7c52 b39468 c8ac82",
    "rubberwood": "a07a5a ba9472 cfaa88 dfbf9f ecd1b5 f6e2cb",
    "rubberwood_bark": "5d5a50 757165 8c887a a29e90 b8b4a6 cdcabe",
    "ochre_stone": "9a6a1e b9842c d09a3c dfae52 ebc26e f4d792",
    "cinder_rock": "17151a 221f26 2d2a32 38343e 46414c 575160",
    "salt": "c9d3d8 dbe3e6 e9eef0 f3f6f7 fbfcfc ffffff",
    "warm": "6a3f2e 85523a a06848 b67e5a c8956f d9ac88",
    "fern": "1f5a24 2f7a30 479a3e 6cb852",
    "lotus": "b83f78 dc6ca0 f29cc2 fcd0e2",
    "chalk": "b9b6a6 cfccbd dedbcf e9e7dc f2f1e9 fbfaf5",
    "driftwood": "6a645a 847d71 9c958a b2aca0 c6c1b6 d8d4cb",
    "frostfern": "4f8f95 74b3b5 9fd3d1 cdeeea",
    "starfish": "a8431c d8622a f08a45 f9b878",
    "wisteria": "7a5a6a 9a7686 b28e9c c5a4b0 d6bac4 e8d2da",
    "wisteria_bark": "3b3438 50474c 675c61 7d7176 93868b a99ca1",
    "blossom": "6a45a8 8b64c8 a985e0 c7abf2 e6d6fd",
    "glowcap": "0f5f78 1a86a0 2fb0c4 62d6dc b4f5f0",
    "glowstem": "8a93a0 a5aeb8 bec6cc d3d9dc e4e8e9 f4f6f5",
    "hollow": "2c332e 3a423b 49524a 566057 647064 748072",
    "pale": "3f8a4a 62b85c 96e07c d2ffb0",
    "stone_grey": "5c5c5c 686868 747474 7f7f7f 888888 8f8f8f",
    "glowpad": "123f4a 1b5a64 2a7a80 49a8a4",
    "tin": "6f7f86 93a5ac b6c6cb d9e6e9 f4fafa",
    "glimmer": "2a8fb0 52c8d8 9cf0ee e6ffff",
    "lumen": "2f5a8c 3f78ac 5596c6 72b3dc 92cdec b8e6f8",
    "lumen_bark": "15172e 1f2344 2b315c 394176 4a5490 5f6aac",
    "glowblue": "3446c8 4f78f0 6fb0ff a8dcff e8f8ff",
    "glowviolet": "5a2a9c 8a45d0 b872f2 e2b0ff fbe8ff",
    "meteor_rock": "1d151c 2a2028 382c36 463945 564855 6a5a69",
    "novium": "2a4a8c 3f7ad0 62b4f4 a6e4ff f0fcff",
    "hull": "5f6b76 7c8994 97a4ae b1bdc5 cad4da e4ebee",
    "burnt": "24262a 34373c 474b50 5c6066 737880 8c929a",
    "ash": "3d3a3a 4a4645 545050 5e5958 696462 75706d",
    "crystal": "1a6f9a 2aa0c8 54cce6 98ecf6 e0ffff f6ffff",
    "cattail": "4a2c16 6b4222 8a5a31",
}
RAMPS = {k: [tuple(bytes.fromhex(c)) + (255,) for c in v.split()] for k, v in RAMPS.items()}
WHITE, CREAM = (250, 250, 250, 255), (255, 236, 200, 255)


def image(w=16, h=16):
    return Image.new("RGBA", (w, h))


def save(img, name):
    path = OUT / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def put(img, x, y, color):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((int(x), int(y)), color)


def grain(img, box, ramp, rng, low=2, high=4):
    """Fills a box with streaks along the x axis, like the face of a board."""
    colors = RAMPS[ramp]
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        x, shade = x0, rng.randint(low, high)
        while x < x1:
            for _ in range(rng.randint(2, 6)):
                if x < x1:
                    img.putpixel((x, y), colors[shade])
                    x += 1
            shade = max(low, min(high, shade + rng.choice((-1, 0, 1))))


def planks(wood, w=16, h=16, seed=1):
    rng = random.Random(seed)
    img = image(w, h)
    colors = RAMPS[wood]
    for top in range(0, h, 4):
        grain(img, (0, top, w, min(h, top + 4)), wood, rng, 2, 4)
        for x in range(w):
            put(img, x, top, colors[5 if rng.random() < 0.55 else 4])
            put(img, x, top + 3, colors[1 if rng.random() < 0.75 else 0])
        for seam in range((top * 5 // 4 + 3) % 16, w, 16):
            for y in range(top, top + 3):
                put(img, seam, y, colors[1])
                put(img, seam + 1, y, colors[5])
    return img


def log_side(ramp, seed, rough=True, cracks=True):
    rng = random.Random(seed)
    img, colors = image(), RAMPS[ramp]
    for x in range(16):
        base = rng.choice((1, 2, 2, 3, 4) if rough else (3, 3, 4))
        y = 0
        while y < 16:
            shade = max(0, min(5, base + rng.choice((-1, 0, 0, 1)))) if rough else max(2, min(5, base + rng.choice((-1, 0, 0, 0))))
            for _ in range(rng.randint(3, 6)):
                put(img, x, y, colors[shade])
                y += 1
    if rough and cracks:
        # Long cracks, the thing that makes old willow bark easy to recognise.
        for x in (2, 6, 11, 14):
            for y in range(16):
                if rng.random() < 0.25:
                    x = max(0, min(15, x + rng.choice((-1, 1))))
                put(img, x, y, colors[0])
                if rng.random() < 0.6:
                    put(img, x + 1, y, colors[4])
    return img


def log_top(wood, rim):
    rng = random.Random(5)
    img, colors = image(), RAMPS[wood]
    for y in range(16):
        for x in range(16):
            ring = int(max(abs(x - 7.5), abs(y - 7.5)))
            if ring == 7:
                img.putpixel((x, y), RAMPS[rim][rng.choice((1, 2, 3)) if rim != wood else 2])
            else:
                img.putpixel((x, y), colors[(5, 3, 4, 2, 4, 3, 5)[ring] - (rng.random() < 0.15)])
    return img


def rock(ramp, seed, streak=4):
    """Natural stone: short overlapping streaks in the middle shades, with a few dark pits."""
    rng, img, colors = random.Random(seed), image(), RAMPS[ramp]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), colors[3])
    for _ in range(46):
        x, y, shade = rng.randrange(16), rng.randrange(16), rng.choice((2, 2, 4, 4, 5))
        for i in range(rng.randint(2, streak)):
            img.putpixel(((x + i) % 16, y), colors[shade])
    for _ in range(7):
        x, y = rng.randrange(16), rng.randrange(16)
        img.putpixel((x, y), colors[1]), img.putpixel(((x + 1) % 16, y), colors[2])
    return img


def bricks(ramp, seed):
    """Two sizes of worn blocks, light on top and dark below."""
    rng, img, colors = random.Random(seed), rock(ramp, seed), RAMPS[ramp]
    for row, (top, seams) in enumerate(((0, (7, 15)), (4, (3, 11)), (8, (7, 15)), (12, (3, 11)))):
        for x in range(16):
            img.putpixel((x, top + 3), colors[0 if rng.random() < 0.7 else 1])
            if rng.random() < 0.8:
                img.putpixel((x, top), colors[5 if rng.random() < 0.5 else 4])
        for x in seams:
            for y in range(top, top + 3):
                img.putpixel((x, y), colors[1])
    return img


def coast():
    """Chalk, driftwood and what lies on the beach, and the plants of the far north."""
    save(rock("chalk", 201), "block/chalk")
    save(bricks("chalk", 202), "block/chalk_bricks")
    save(log_side("driftwood", 203), "block/driftwood")
    save(log_top("driftwood", "driftwood"), "block/driftwood_top")
    save(rock("stone", 204, 2), "block/pebbles")
    item, c = image(), RAMPS["stone"]
    for cx, cy, w, h in ((5, 10, 3.4, 2.4), (11, 11, 2.6, 2.0), (9, 6, 2.4, 1.8)):
        for y in range(16):
            for x in range(16):
                r = ((x - cx) / w) ** 2 + ((y - cy) / h) ** 2
                if r < 1:
                    put(item, x, y, c[0 if r > 0.6 and y > cy else 4 if y < cy and x < cx + 1 else 2])
    save(item, "item/pebbles")
    for name, seed in (("ochre_stone", 206), ("cinder_rock", 208)):
        save(rock(name, seed), f"block/{name}"), save(bricks(name, seed + 1), f"block/{name}_bricks")
    vent, c = rock("cinder_rock", 210), RAMPS["cinder_rock"]
    for x, y in ((3, 6), (4, 7), (5, 7), (6, 8), (7, 8), (8, 7), (9, 7), (10, 8), (11, 9), (12, 9), (7, 9), (8, 9), (8, 10), (9, 11), (6, 6), (5, 5)):
        put(vent, x, y, (8, 6, 9, 255)), put(vent, x, y + 1, (214, 92, 34, 255) if (x + y) % 3 == 0 else (126, 46, 28, 255))
        put(vent, x, y - 1, c[5]) if (x * y) % 2 else None
    save(vent, "block/steam_vent_top")
    crust, c = rock("salt", 211, 3), RAMPS["salt"]
    rng = random.Random(212)
    # Salt dries into plates with thin raised edges.
    seeds = [(rng.randrange(16), rng.randrange(16)) for _ in range(6)]
    for y in range(16):
        for x in range(16):
            far = sorted(min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2 for a, b in seeds)
            if far[1] - far[0] < 9:
                put(crust, x, y, c[0 if far[1] - far[0] < 3 else 5])
    save(crust, "block/salt_crust")
    warm = rock("warm", 213)
    rng = random.Random(214)
    for _ in range(14):
        put(warm, rng.randrange(16), rng.randrange(16), (240, 150, 84, 255))
    save(warm, "block/hot_spring_stone")
    save(leaves(220, 0.9, droop=True), "block/palm_leaves"), save(leaves(221, 1.0), "block/rubberwood_leaves"), save(needles(222, 1), "block/juniper_leaves")
    big, c = image(32, 32), RAMPS["fern"]
    for reach, top in ((14, 12), (9, 4), (3, 0)):
        for side in (-1, 1):
            for i in range(40):
                t = i / 39
                x, y = 15.5 + side * reach * t, 31 - (31 - top) * math.sin(t * 1.9) / math.sin(1.57)
                put(big, x, y, c[0]), put(big, x, y + 1, c[1])
                if i > 6 and i % 2 == 0:
                    for w in range(1, max(2, round(5 * (1 - abs(t - 0.45) * 1.4)))):
                        put(big, x + side * w * 0.4, y + w, c[min(3, 1 + w // 2)]), put(big, x - side * w * 0.3, y - w * 0.8, c[min(3, 2 + w // 3)])
    save(big, "block/giant_fern")
    pad, c = image(), RAMPS["stem"]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, turn = math.hypot(dx, dy), math.atan2(dy, dx)
            if r < 7.6 and not (abs(turn - 0.7) < 0.16 and r > 1.5):
                put(pad, x, y, c[0 if r > 6.8 else 3 if abs(math.sin(turn * 4)) < 0.16 else 2 if (x + y) % 5 else 1])
    save(pad, "block/lotus_pad")
    bloom, c = image(), RAMPS["lotus"]
    for cx, lean, high, shade in ((8, -5, 9, 1), (8, 5, 9, 1), (8, -3, 12, 2), (8, 3, 12, 2), (8, 0, 14, 2)):
        for i in range(high):
            t = i / (high - 1)
            x, half = cx - 0.5 + lean * t, 2.2 * math.sin(math.pi * min(1, t * 0.9 + 0.12))
            for w in range(-3, 4):
                if abs(w) <= half:
                    put(bloom, x + w, 15 - i, c[3 if t > 0.75 else max(0, shade - (abs(w) >= half - 0.8))])
    for x, y in ((7, 9), (8, 8), (7, 7), (8, 10)):
        put(bloom, x, y, (250, 214, 96, 255))
    save(bloom, "block/lotus_flower")
    star, c = image(), RAMPS["starfish"]
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, turn = math.hypot(dx, dy), math.atan2(dy, dx) + 0.3
            arm = 2.2 + 4.6 * max(0, math.cos(2.5 * ((turn % (math.tau / 5)) - math.tau / 10))) ** 5
            if r < arm:
                put(star, x, y, c[0 if r > arm - 0.9 else 3 if (x + y) % 3 == 0 else 2 if dy < 0 else 1])
    save(star, "block/starfish")
    save(needles(205, 2), "block/hoarfrost_leaves")
    fern, c = image(), RAMPS["frostfern"]
    for top, lean in ((1, 0), (4, -1), (4, 1), (8, -2), (8, 2)):
        for i, y in enumerate(range(15, top, -1)):
            x = 7.5 + lean * i * 0.55
            put(fern, x, y, c[0])
            if i > 1 and i % 2 == 0:
                wide = max(1, min(3, (y - top) // 2))
                for w in range(1, wide + 1):
                    put(fern, x - w, y - w // 2, c[min(3, 1 + w)]), put(fern, x + w, y - w // 2, c[min(3, w)])
        put(fern, 7.5 + lean * (15 - top) * 0.55, top, c[3])
    save(fern, "block/frostfern")


def underground():
    """What grows and lies in the caves, and the blossom of the wisteria."""
    save(leaves(301, 0.95, droop=True), "block/wisteria_leaves")
    c = RAMPS["blossom"]
    for name, tip in (("wisteria_strands", False), ("wisteria_strands_tip", True)):
        rng, img = random.Random(302), image()
        for i, x0 in enumerate((2, 7, 12)):
            end = (11, 15, 9)[i] if tip else 16
            for y in range(end):
                # Bunches are wide on top and end in one petal.
                wide = max(0, min(2, (end - y) // 3)) if tip else 2 - (y + i) % 2
                for x in range(x0 - wide, x0 + wide + 1):
                    if rng.random() < 0.82 or x == x0:
                        put(img, x, y, c[max(0, min(4, rng.choice((1, 2, 2, 3)) + (x < x0) + (tip and y > end - 4)))])
        save(img, f"block/{name}")
    cap, c = image(), RAMPS["glowcap"]
    rng = random.Random(304)
    for y in range(16):
        for x in range(16):
            put(cap, x, y, c[rng.choice((1, 1, 2, 2, 2))])
    for cx, cy, size in ((3, 4, 2.3), (11, 2, 1.6), (9, 10, 2.7), (2, 12, 1.5), (14, 13, 1.7)):
        for y in range(16):
            for x in range(16):
                far = math.hypot(x - cx, y - cy)
                if far < size:
                    put(cap, x, y, c[4 if far < size - 1 else 3])
                elif far < size + 0.8:
                    put(cap, x, y, c[1])
    save(cap, "block/glowcap_block")
    save(log_side("glowstem", 305, rough=False), "block/glowcap_stem")
    img, stem = image(), RAMPS["glowstem"]
    for cx, top, wide in ((5, 4, 3), (11, 8, 2), (9, 11, 1)):
        for y in range(top + 2, 16):
            put(img, cx, y, stem[4 if y % 3 else 2])
        for y in range(3):
            for x in range(cx - wide + (y == 0), cx + wide + 1 - (y == 0)):
                put(img, x, top + y, c[4 if (x + y) % 3 == 0 and y < 2 else 3 if y == 0 else 2 if y == 1 else 1])
    save(img, "block/glowcap")
    stone, c = rock("hollow", 306), RAMPS["pale"]
    rng = random.Random(307)
    for _ in range(4):
        x, y = rng.randrange(16), rng.randrange(16)
        for i in range(rng.randint(3, 6)):
            put(stone, x % 16, y % 16, c[2 if i in (1, 2) else 1 if i else 0])
            x, y = x + rng.choice((0, 1, 1)), y + rng.choice((0, 1, -1))
    save(stone, "block/hollow_stone")
    img = image()
    for x0, top, bend in ((4, 7, -1), (8, 2, 1), (11, 6, 1), (6, 10, -1)):
        for y in range(top, 16):
            x = x0 + (bend if y < top + 3 else 0)
            put(img, x, y, c[0 if y > 12 else 1])
        put(img, x0 + bend, top - 1, c[3]), put(img, x0 + bend, top, c[2]), put(img, x0 + 2 * bend, top, c[2]), put(img, x0 + 2 * bend, top + 1, c[1])
    save(img, "block/pale_sprout")
    ore, c = rock("stone_grey", 308), RAMPS["tin"]
    for cx, cy, size in ((3, 3, 2.1), (11, 4, 2.6), (6, 10, 2.6), (13, 12, 2.0), (1, 13, 1.4)):
        for y in range(16):
            for x in range(16):
                far = abs(x - cx) * 0.9 + abs(y - cy)
                if far < size:
                    put(ore, x, y, c[4 if x - cx + y - cy < -1 else 3 if x - cx + y - cy < 1 else 2])
                elif far < size + 1.1:
                    put(ore, x, y, c[0] if x - cx + y - cy > 0 else c[1])
    save(ore, "block/rich_tin_ore")
    # The alien things.
    c = RAMPS["glowblue"]
    for name, tip in (("lumen_strands", False), ("lumen_strands_tip", True)):
        img = image()
        for i, x in enumerate((2, 6, 9, 13)):
            end = (12, 7, 15, 10)[i] if tip else 16
            for y in range(end):
                put(img, x + ((y + i) % 6 > 3), y, c[1 if y % 2 else 0])
                if (y + 2 * i) % 5 == 0:
                    put(img, x, y, c[3]), put(img, x + 1, y, c[2])
            if tip:
                put(img, x, end - 1, c[4]), put(img, x + 1, end - 1, c[4]), put(img, x, end, c[3]), put(img, x + 1, end, c[3])
        save(img, f"block/{name}")
    save(leaves(311, 1.0), "block/lumen_leaves")
    rng, moss = random.Random(312), image()
    teal = [tuple(bytes.fromhex(h)) + (255,) for h in ("12303a", "183f48", "1f5058", "27636a")]
    for y in range(16):
        for x in range(16):
            put(moss, x, y, rng.choice(teal))
    for _ in range(9):
        put(moss, rng.randrange(16), rng.randrange(16), rng.choice((c[2], c[3], RAMPS["glowviolet"][2])))
    save(moss, "block/lumen_moss")
    img, v = image(), RAMPS["glowviolet"]
    for cx, top, size in ((5, 3, 2.6), (11, 7, 2.0)):
        for y in range(top + 2, 16):
            put(img, cx, y, teal[3 if y % 2 else 2])
        for y in range(16):
            for x in range(16):
                far = math.hypot(x - cx, y - top - 1)
                if far < size:
                    put(img, x, y, v[4 if far < size * 0.35 else 3 if x <= cx and y <= top + 1 else 2 if far < size * 0.8 else 1])
    save(img, "block/lumen_bulb")
    img = image()
    for i, (x0, high, lean) in enumerate(((2, 7, -0.1), (4, 10, 0.12), (7, 12, -0.08), (9, 9, 0.1), (11, 11, 0.12), (13, 6, 0.1))):
        for k in range(high):
            put(img, x0 + lean * k, 15 - k, c[3] if k == high - 1 else c[1] if k > high * 0.6 else teal[3])
    save(img, "block/lumen_grass")
    save(rock("meteor_rock", 313), "block/meteor_rock"), save(bricks("meteor_rock", 314), "block/meteor_rock_bricks")
    ore, c = rock("meteor_rock", 315), RAMPS["novium"]
    for cx, cy, size in ((4, 3, 2.3), (12, 5, 2.0), (7, 10, 2.8), (14, 13, 1.7), (2, 14, 1.5)):
        for y in range(16):
            for x in range(16):
                far = max(abs(x - cx), abs(y - cy)) * 0.6 + (abs(x - cx) + abs(y - cy)) * 0.4
                if far < size:
                    put(ore, x, y, c[4 if x - cx + y - cy < -1 else 3 if x < cx else 2])
                elif far < size + 0.9:
                    put(ore, x, y, c[0])
    save(ore, "block/novium_ore")
    metal = image()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            light = x + y < 15
            put(metal, x, y, c[0] if edge == 0 and not light else c[3] if edge == 0 else c[2] if edge > 1 and (x + y) % 7 > 1 else c[3] if edge > 1 else c[1])
    save(metal, "block/novium_block")

    def plate(ramp, seed):
        rng, img, c = random.Random(seed), image(), RAMPS[ramp]
        for y in range(16):
            for x in range(16):
                put(img, x, y, c[rng.choice((3, 3, 3, 2, 4))])
        for i in range(16):
            put(img, i, 0, c[5]), put(img, 0, i, c[4]), put(img, i, 15, c[0]), put(img, 15, i, c[1]), put(img, i, 8, c[1]), put(img, i, 9, c[4])
        for y in range(1, 8):
            put(img, 9, y, c[1]), put(img, 10, y, c[4])
        for y in range(10, 15):
            put(img, 5, y, c[1]), put(img, 6, y, c[4])
        for x, y in ((2, 2), (7, 2), (12, 2), (13, 6), (2, 12), (3, 6), (8, 12), (13, 12)):
            put(img, x, y, c[0]), put(img, x, y - 1, c[5])
        return img

    save(plate("hull", 316), "block/hull_plating")
    burnt, rng = plate("burnt", 317), random.Random(318)
    for _ in range(26):
        x, y = rng.randrange(16), rng.randrange(16)
        put(burnt, x, y, RAMPS["burnt"][0]), put(burnt, x + 1, y, RAMPS["burnt"][1])
    for x, y in ((3, 4), (4, 5), (5, 5), (11, 11), (12, 12)):
        put(burnt, x, y, (150, 84, 46, 255))
    save(burnt, "block/scorched_hull")
    lamp, c = plate("hull", 316), RAMPS["novium"]
    for y in range(5, 11):
        for x in range(2, 14):
            put(lamp, x, y, c[1] if y in (5, 10) or x in (2, 13) else c[4] if y in (7, 8) else c[3])
    save(lamp, "block/hull_light")
    save(rock("ash", 319, 3), "block/ash")
    gem, c, rng = image(), RAMPS["crystal"], random.Random(320)
    for y in range(16):
        for x in range(16):
            band = (x * 2 + y) % 16
            put(gem, x, y, c[3 if band < 3 else 2 if band < 8 else 1 if band < 13 else 2])
    for i in range(16):
        put(gem, (20 - i // 2) % 16, i, c[4]), put(gem, (9 - i // 2) % 16, i, c[0])
    for _ in range(5):
        put(gem, rng.randrange(16), rng.randrange(16), c[5])
    save(gem, "block/sky_crystal")
    img = image()
    for x0, high, lean in ((5, 9, -0.25), (8, 13, 0.05), (11, 8, 0.3), (7, 5, -0.6)):
        for k in range(high):
            wide = 1 if k < high - 3 else 0
            for w in range(-wide, wide + 1):
                put(img, x0 + lean * k + w, 15 - k, c[4 if w < 0 else 2 if w == 0 else 1] if wide else c[5])
    save(img, "block/sky_shards")
    img, c = image(), RAMPS["novium"]
    for cx, cy, size in ((6, 9, 3.6), (10, 7, 3.2), (9, 11, 2.6)):
        for y in range(16):
            for x in range(16):
                far = math.hypot(x - cx, y - cy)
                if far < size:
                    put(img, x, y, c[0] if far > size - 0.9 and y >= cy else c[4 if x + y < cx + cy - 2 else 3 if x + y < cx + cy else 2 if x + y < cx + cy + 2 else 1])
    save(img, "item/raw_novium")
    img = image()
    for i in range(10):
        for k in range(6):
            x, y = 2 + i + k // 2, 11 - i // 2 + k // 2 - (k % 2)
            put(img, x, y, c[4] if k < 2 else c[3] if k < 3 else c[2] if k < 5 else c[0])
    save(img, "item/novium_ingot")
    img, v = image(), RAMPS["glowviolet"]
    for y in range(3, 14):
        for x in range(2, 14):
            put(img, x, y, teal[0] if x in (2, 13) or y in (3, 13) else teal[2 if (x + y) % 2 else 1])
    for x, y in ((4, 5), (5, 5), (6, 5), (6, 6), (6, 7), (10, 11), (10, 10), (9, 10), (11, 6), (11, 7), (10, 7), (4, 9), (4, 10), (4, 11), (5, 11)):
        put(img, x, y, c[3])
    for x in (7, 8, 9):
        for y in (7, 8, 9):
            put(img, x, y, v[4 if x == 8 and y == 8 else 2])
    for x in (4, 7, 10):
        put(img, x, 2, c[2]), put(img, x + 1, 14, c[2])
    save(img, "item/strange_circuit")
    tile = rock("ash", 401, 3)
    for y in range(16):
        for x in range(16):
            r, g, b, _ = tile.getpixel((x, y))
            put(tile, x, y, (r * 5 // 8, g * 7 // 8, b * 9 // 16, 255))
    save(tile, "gui/advancements/backgrounds/exploration")
    for part, ramp, source in (("pad", "glowpad", "stem"), ("flower", "glimmer", "lotus")):
        img = Image.open(OUT / f"block/lotus_{part}.png").convert("RGBA")
        swap = dict(zip(RAMPS[source], RAMPS[ramp]))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), swap.get(img.getpixel((x, y)), img.getpixel((x, y))))
        save(img, f"block/glimmer_lily_{part}")


def panel(img, x0, y0, x1, y1, ramp):
    """A framed board: light on the top and left, dark on the bottom and right."""
    colors = RAMPS[ramp]
    for x in range(x0, x1):
        put(img, x, y0, colors[5])
        put(img, x, y1 - 1, colors[1])
    for y in range(y0, y1):
        put(img, x0, y, colors[4])
        put(img, x1 - 1, y, colors[1])


def door(wood):
    for half in ("top", "bottom"):
        img = planks(wood, seed=8)
        img = img.rotate(90)
        panel(img, 0, 0, 16, 16, wood)
        if half == "top":
            # A round window split by a cross.
            for y in range(3, 12):
                for x in range(3, 13):
                    r = ((x - 7.5) / 4.6) ** 2 + ((y - 7) / 4.2) ** 2
                    if r < 0.62:
                        put(img, x, y, (0, 0, 0, 0))
                    elif r < 1.05:
                        put(img, x, y, RAMPS[wood][1 if y > 7 else 5])
            for i in range(4, 12):
                put(img, i, 7, RAMPS[wood][2])
            for i in range(4, 11):
                put(img, 7, i, RAMPS[wood][3])
                put(img, 8, i, RAMPS[wood][2])
        else:
            for x in range(1, 15):
                put(img, x, 9, RAMPS[wood][1])
                put(img, x, 10, RAMPS[wood][5])
            for p in ((2, 2), (2, 3), (13, 2), (12, 2)):
                put(img, *p, RAMPS["chain"][3])
            put(img, 2, 1, RAMPS["chain"][1])
        save(img, f"block/{wood}_door_{half}")

    item = image()
    top, bottom = (Image.open(OUT / f"block/{wood}_door_{h}.png").resize((8, 7), Image.NEAREST) for h in ("top", "bottom"))
    item.paste(top, (4, 1), top)
    item.paste(bottom, (4, 8), bottom)
    panel(item, 4, 1, 12, 15, wood)
    put(item, 10, 8, RAMPS["chain"][3])
    save(item, f"item/{wood}_door")


def trapdoor(wood):
    img = planks(wood, seed=12)
    panel(img, 0, 0, 16, 16, wood)
    for ox in (3, 9):
        for oy in (3, 9):
            for y in range(oy, oy + 4):
                for x in range(ox, ox + 4):
                    put(img, x, y, (0, 0, 0, 0))
            panel(img, ox - 1, oy - 1, ox + 5, oy + 5, wood)
    save(img, f"block/{wood}_trapdoor")


def chain(img, x, y0, y1):
    for y in range(y0, y1):
        put(img, x + (y % 2), y, RAMPS["chain"][1 + y % 3])


def signs(wood):
    sign = planks(wood, 32, 32, seed=21)
    bark = log_side(f"{wood}_bark", 22)
    for y in range(32):
        for x in range(28, 32):
            sign.putpixel((x, y), bark.getpixel((x - 28, y % 16)))
    save(sign, f"block/{wood}_sign")

    hanging = image(32, 32)
    rng = random.Random(23)
    grain(hanging, (0, 0, 20, 14), wood, rng, 2, 4)
    grain(hanging, (0, 14, 32, 28), wood, rng, 3, 4)
    panel(hanging, 2, 16, 16, 26, wood)
    panel(hanging, 18, 16, 32, 26, wood)
    for y in range(14):
        for x in range(20, 32):
            hanging.putpixel((x, y), (0, 0, 0, 0))
    for x in (23, 29):
        chain(hanging, x, 7, 13)
    for i in range(6):
        put(hanging, 26 - i, i, RAMPS["chain"][1 + i % 3])
        put(hanging, 27 + i, i, RAMPS["chain"][1 + i % 3])
    save(hanging, f"block/{wood}_hanging_sign")

    for name, source in (("sign", planks(wood, seed=24)), ("hanging_sign", None)):
        item = image()
        if name == "sign":
            for y in range(2, 10):
                for x in range(1, 15):
                    item.putpixel((x, y), source.getpixel((x, y)))
            panel(item, 1, 2, 15, 10, wood)
            for y in range(10, 15):
                put(item, 7, y, RAMPS[f"{wood}_bark"][4])
                put(item, 8, y, RAMPS[f"{wood}_bark"][2])
        else:
            grain(item, (1, 1, 15, 3), wood, rng, 3, 5)
            chain(item, 4, 3, 6)
            chain(item, 10, 3, 6)
            grain(item, (2, 6, 14, 14), wood, rng, 3, 4)
            panel(item, 2, 6, 14, 14, wood)
        for x in range(4, 12):
            for y in ((4, 6) if name == "sign" else (8, 10)):
                if rng.random() < 0.7:
                    put(item, x, y, RAMPS[wood][0])
        save(item, f"item/{wood}_{name}")

    screen = image(24, 26)
    screen.paste(planks(wood, 24, 12, seed=25), (0, 0))
    panel(screen, 0, 0, 24, 12, wood)
    for y in range(12, 26):
        put(screen, 11, y, RAMPS[f"{wood}_bark"][4])
        put(screen, 12, y, RAMPS[f"{wood}_bark"][2])
    save(screen, f"gui/signs/{wood}")
    screen = image()
    grain(screen, (0, 0, 16, 2), wood, rng, 3, 5)
    chain(screen, 2, 2, 6)
    chain(screen, 12, 2, 6)
    grain(screen, (1, 6, 15, 16), wood, rng, 3, 4)
    panel(screen, 1, 6, 15, 16, wood)
    save(screen, f"gui/hanging_signs/{wood}")


def shelf(wood):
    img = planks(wood, 32, 32, seed=31)
    rng = random.Random(32)
    grain(img, (0, 0, 32, 16), wood, rng, 3, 4)
    for box in ((0, 0, 16, 4), (16, 0, 32, 16), (0, 12, 16, 16)):
        panel(img, *box, wood)
    for box in ((0, 16, 32, 24), (0, 24, 16, 32), (16, 24, 32, 32), (0, 4, 16, 12)):
        grain(img, box, wood, rng, 1, 2)
        for x in range(box[0], box[2]):
            put(img, x, box[1], RAMPS[wood][0])
    save(img, f"block/{wood}_shelf")


def leaves(seed, cover=0.8, droop=False, dark=0):
    """Small overlapping leaves, each with a light and a dark side."""
    rng = random.Random(seed)
    img, colors = image(), RAMPS["grey"]
    for _ in range(int(110 * cover)):
        x, y, shade = rng.randrange(16), rng.randrange(16), rng.randint(1, 4)
        shape = ((0, 0), (0, 1), (0, 2), (1, 3)) if droop else ((0, 0), (1, 0), (0, 1))
        for i, (dx, dy) in enumerate(shape):
            img.putpixel(((x + dx) % 16, (y + dy) % 16), colors[max(0, min(5, shade + (1 if i == 0 else 0) - dark))])
    return img


def needles(seed, bright=0):
    """Tufts of short needles that point every way, with gaps between them."""
    rng = random.Random(seed)
    img, colors = image(), RAMPS["grey"]
    for _ in range(34):
        x, y, shade = rng.randrange(16), rng.randrange(16), rng.randint(1, 4)
        for dx, dy in ((0, 0), (1, 1), (-1, 1), (2, 2), (-2, 2), (0, 1), (0, 2)):
            img.putpixel(((x + dx) % 16, (y + dy) % 16), colors[max(bright, min(5, shade + bright + (dy == 0) - (dy == 2)))])
    return img


def fruit_leaves():
    for index, name in enumerate(("apple", "pear", "plum")):
        base = leaves(40 + index, 0.82)
        save(base, f"block/{name}_leaves")
        rng = random.Random(50 + index)
        blossom, ripe = image(), image()
        petals = {"apple": ((255, 220, 228, 255), (250, 178, 196, 255)), "pear": (WHITE, (226, 232, 214, 255)), "plum": ((246, 214, 246, 255), (214, 158, 220, 255))}[name]
        for x, y in ((2, 3), (9, 1), (13, 6), (5, 9), (11, 12), (1, 13)):
            for dx, dy in ((0, 1), (1, 0), (2, 1), (1, 2)):
                put(blossom, x + dx, y + dy, petals[rng.random() < 0.35])
            put(blossom, x + 1, y + 1, (244, 200, 70, 255))
        c = RAMPS[name]
        for x, y in ((2, 2), (10, 4), (5, 9), (12, 11)):
            tall = 4 if name == "pear" else 3
            for dy in range(tall):
                for dx in range(3):
                    if name == "pear" and dy == 0 and dx != 1:
                        continue
                    put(ripe, x + dx, y + dy, c[2 if dx < 2 and dy < tall - 1 else 1])
            put(ripe, x + (1 if name == "pear" else 0), y + (1 if name == "pear" else 0), c[3])
            put(ripe, x + 2, y + tall - 1, c[0])
            put(ripe, x + 1, y - 1, (74, 52, 24, 255))
        save(blossom, f"block/{name}_leaves_blossom")
        save(ripe, f"block/{name}_leaves_ripe")


def fruit_items():
    for name, widths in (("pear", (2, 4, 4, 6, 8, 10, 10, 10, 8, 6)), ("plum", (4, 8, 10, 10, 10, 10, 10, 8, 4))):
        img, c = image(), RAMPS[name]
        top = 15 - len(widths)
        for row, w in enumerate(widths):
            x0 = 8 - w // 2
            for x in range(x0, x0 + w):
                edge = x in (x0, x0 + w - 1) or row in (0, len(widths) - 1)
                light = x - x0 < w * 0.45 and row < len(widths) * 0.7
                put(img, x, top + row, c[0 if edge else 2 if light else 1])
        for dx, dy in ((0, 0), (0, 1), (1, 0)):
            put(img, 5 + dx, top + len(widths) // 2 - 1 + dy, c[3])
        for x, y in ((8, top - 1), (8, top - 2), (9, top - 3)):
            put(img, x, y, (84, 58, 28, 255))
        for x, y, s in ((10, top - 2, 2), (11, top - 3, 3), (11, top - 2, 1), (12, top - 3, 2)):
            put(img, x, y, RAMPS["stem"][s])
        save(img, f"item/{name}")


def saplings():
    rng = random.Random(61)
    for name, colors in (("willow", "9db858 86a047 b6cf72"), ("apple", "5b9a36 48802a 75b64c"), ("pear", "6fa53c 588a2e 8cc254"), ("plum", "6a8a45 557136 86a75e"), ("maple", "d0432b ee8a2c b03020"), ("larch", "e3b23a c4922a f2cc62"), ("palm", "9bbf4a 7fa23a b6d664"), ("rubberwood", "3f8038 2f6a2c 58994a"), ("juniper", "8aa878 6f8d60 a4bd92"), ("wisteria", "b48ce0 9468c8 d8bcf6"), ("lumen", "5a78f0 3f56c8 8fc0ff")):
        tint = [tuple(bytes.fromhex(c)) + (255,) for c in colors.split()]
        img = image()
        for y in range(8, 16):
            put(img, 7, y, RAMPS["willow_bark"][4])
            put(img, 8, y, RAMPS["willow_bark"][2])
        for x, y in ((6, 9), (5, 8), (9, 10), (10, 9)):
            put(img, x, y, RAMPS["willow_bark"][3])
        for y in range(1, 11):
            for x in range(2, 14):
                if ((x - 7.5) / 5.4) ** 2 + ((y - 5) / 4.4) ** 2 < 1 and rng.random() < 0.8:
                    put(img, x, y, rng.choice(tint))
        if name == "willow":
            for x in (2, 4, 11, 13):
                for y in range(6, rng.randint(11, 14)):
                    put(img, x, y, rng.choice(tint))
        elif name in RAMPS and name not in ("maple", "larch", "palm", "rubberwood", "wisteria", "lumen"):
            for x, y in ((4, 3), (9, 2), (11, 6), (6, 7)):
                put(img, x, y, RAMPS[name][2])
                put(img, x + 1, y, RAMPS[name][1])
        save(img, f"block/{name}_sapling")


def strands():
    colors = RAMPS["grey"]
    for name, tip in (("willow_strands", False), ("willow_strands_tip", True)):
        rng = random.Random(70)
        img = image()
        for i, x0 in enumerate((1, 4, 7, 10, 13)):
            x = x0
            end = (10, 15, 12, 16, 9)[i] if tip else 16
            for y in range(end):
                put(img, x, y, colors[2])
                side = 1 if (y + i) % 4 < 2 else -1
                if (y + i) % 2 == 0:
                    put(img, x + side, y, colors[rng.choice((3, 4, 5))])
                    put(img, x + side, y + 1, colors[3]) if y + 1 < end else None
        save(img, f"block/{name}")


def hedge():
    base = leaves(80, 1.9, dark=0)
    dark = RAMPS["grey"][0]
    for y in range(16):
        for x in range(16):
            if base.getpixel((x, y))[3] == 0:
                base.putpixel((x, y), dark)
    save(base, "block/hedge")
    flowers, rng = image(), random.Random(81)
    for x, y in ((2, 2), (9, 4), (13, 10), (5, 11), (11, 14), (1, 7)):
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            put(flowers, x + dx, y + dy, WHITE if rng.random() < 0.6 else (246, 200, 214, 255))
    save(flowers, "block/hedge_flowers")


def low_wall():
    rng = random.Random(90)
    img, c = image(), RAMPS["stone"]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[0])
    y = 0
    for height in (3, 4, 3, 3, 3):
        x = -rng.randint(0, 3)
        while x < 16:
            w, shade = rng.randint(4, 7), rng.randint(2, 3)
            for dy in range(height - 1):
                for dx in range(w - 1):
                    corner = (dx in (0, w - 2)) and height == 4 and dy in (0, height - 2)
                    if not corner:
                        put(img, x + dx, y + dy, c[min(5, shade + (dy == 0) + (rng.random() < 0.2))])
            x += w
        y += height
    for _ in range(26):
        x, y = rng.randrange(16), rng.choice((0, 1, 2, 3, 5, 6, 9, 12))
        put(img, x, y, RAMPS["moss"][rng.randint(1, 3)])
        put(img, x + 1, y, RAMPS["moss"][rng.randint(0, 2)])
    save(img, "block/low_stone_wall")


def plants():
    rng = random.Random(100)
    stem = RAMPS["stem"]
    # Bluebells: bending stems with bells along one side.
    img, c = image(), RAMPS["bluebell"]
    for x, top, lean in ((4, 5, -1), (8, 2, 1), (12, 6, 1)):
        for y in range(top, 16):
            put(img, x, y, stem[1 + (y % 2)])
        put(img, x + lean, top, stem[2])
        for i, y in enumerate(range(top, top + 7, 2)):
            side = lean if i % 2 == 0 else -lean
            bx = x + side * (2 if i == 0 else 1) + (-1 if side < 0 else 0)
            put(img, bx, y + 1, c[3]), put(img, bx + 1, y + 1, c[2])
            put(img, bx, y + 2, c[2]), put(img, bx + 1, y + 2, c[1])
    for x, y in ((2, 13), (3, 14), (6, 12), (6, 13), (10, 12), (10, 13), (14, 13), (13, 14)):
        put(img, x, y, stem[3]), put(img, x, y + 1, stem[1])
    save(img, "block/bluebells")

    # Heather: woody twigs under many small purple flowers.
    img, c = image(), RAMPS["heather"]
    for x, top, lean in ((2, 7, -1), (4, 4, 0), (6, 6, 1), (8, 3, 0), (10, 5, -1), (12, 4, 1), (14, 8, 0)):
        for y in range(top, 16):
            at = x + (lean if y < top + 4 else 0)
            put(img, at, y, stem[0] if y > 11 else c[rng.randint(1, 3)])
            if y < 12 and y % 2 == 0:
                put(img, at + 1, y, c[rng.randint(2, 4)])
                put(img, at - 1, y + 1, c[rng.randint(0, 2)])
            elif y > 11 and rng.random() < 0.5:
                put(img, at + 1, y, stem[rng.randint(1, 2)])
    save(img, "block/heather")

    # Cranberry mats seen from above: small dark leaves, later with berries.
    for age in range(3):
        rng, img, c = random.Random(105), image(), RAMPS["cranberry"]
        for _ in range(64):
            x, y = rng.randrange(16), rng.randrange(16)
            shade = rng.randint(0, 2)
            put(img, x, y, stem[shade + 1]), put(img, (x + 1) % 16, y, stem[shade])
        for x, y in ((2, 3), (7, 1), (12, 4), (4, 8), (9, 7), (14, 10), (1, 13), (6, 12), (11, 13)):
            if age == 1:
                put(img, x, y, (226, 196, 170, 255))
            if age == 2:
                put(img, x, y, c[3]), put(img, x + 1, y, c[2]), put(img, x, y + 1, c[2]), put(img, x + 1, y + 1, c[0])
        save(img, f"block/cranberry_mat_{age}")
    item, c = image(), RAMPS["cranberry"]
    for cx, cy in ((5, 10), (10, 11), (8, 6)):
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if abs(dx) + abs(dy) < 4:
                    edge = abs(dx) + abs(dy) == 3 or 2 in (dx, dy)
                    put(item, cx + dx, cy + dy, c[0 if edge and dx + dy > 0 else 1 if edge else 2])
        put(item, cx - 1, cy - 1, c[3])
    for x, y, shade in ((8, 3, 1), (9, 2, 2), (10, 1, 2), (11, 2, 3), (12, 3, 3), (11, 3, 1), (7, 3, 2), (5, 7, 1), (6, 6, 1)):
        put(item, x, y, stem[shade])
    save(item, "item/cranberries")

    # Clover seen from above, mixed with white and pink heads. The game cuts the texture into four quarters.
    img = image()
    for qx in (0, 8):
        for qy in (0, 8):
            for x, y in ((1, 1), (5, 2), (2, 5), (6, 6)):
                cx, cy = qx + x - (qx > 0 and x > 5), qy + y
                for dx, dy in ((0, 0), (1, 0), (0, 1)):
                    put(img, min(cx + dx, qx + 7), min(cy + dy, qy + 7), stem[rng.randint(1, 3)])
            x, y = qx + rng.randint(3, 4), qy + rng.randint(3, 4)
            head = rng.choice((((250, 246, 250, 255), (222, 206, 222, 255)), ((240, 170, 206, 255), (214, 128, 172, 255))))
            put(img, x, y, head[0]), put(img, x + 1, y, head[1]), put(img, x, y + 1, head[1]), put(img, x + 1, y + 1, head[0])
    save(img, "block/clover")
    item = image()
    for cx, cy in ((5, 6), (10, 5), (8, 10)):
        for dx, dy in ((-2, 0), (-1, 0), (1, 0), (2, 0), (0, -2), (0, -1), (0, 1), (-1, -1), (1, -1)):
            put(item, cx + dx, cy + dy, stem[3 if dy < 0 else 2])
        put(item, cx, cy, stem[1])
    for y in range(11, 15):
        put(item, 8, y, stem[1])
    save(item, "item/clover")

    # Reeds: two blocks tall with brown heads.
    tall, c = image(16, 32), RAMPS["reed"]
    for x, top, lean in ((3, 9, 0), (6, 4, 1), (9, 2, 0), (12, 7, -1), (14, 14, 0), (1, 16, 0)):
        for y in range(top, 32):
            put(tall, x + (lean if y < top + 6 else 0), y, c[1 + (x + y // 3) % 3])
        if top < 10:
            for y in range(top + 1, top + 7):
                put(tall, x + lean, y, RAMPS["cattail"][1]), put(tall, x + lean + 1, y, RAMPS["cattail"][0 if y % 3 else 2])
    for x, y0, d in ((4, 20, 1), (8, 16, -1), (11, 22, 1), (13, 18, -1)):
        for i in range(5):
            put(tall, x + d * (i // 2), y0 + 5 - i, c[3])
    save(tall.crop((0, 0, 16, 16)), "block/reeds_top")
    save(tall.crop((0, 16, 16, 32)), "block/reeds_bottom")
    save(tall.resize((8, 16), Image.NEAREST).crop((0, 0, 8, 16)).resize((8, 16)), "item/reeds")
    item = image()
    item.paste(Image.open(OUT / "item/reeds.png"), (4, 0))
    save(item, "item/reeds")

    # Thatch grass: thin golden blades with heavier tips.
    img, c = image(), RAMPS["thatch"]
    for x, top, lean in ((1, 7, -1), (3, 3, 0), (5, 5, 1), (7, 1, 0), (9, 4, -1), (11, 2, 1), (13, 6, 0), (14, 8, 1)):
        for y in range(top, 16):
            put(img, x + (lean if y < top + 3 else 0), y, c[1 + min(3, (16 - y) // 4)])
        put(img, x + lean, top, c[5]), put(img, x + lean, top + 1, c[4])
    save(img, "block/thatch_grass")

    # Thatch: bundles that overlap like shingles.
    rng, img = random.Random(110), image()
    for y in range(16):
        for x in range(16):
            row = (y + (x % 3 == 0)) % 8
            shade = (1, 5, 4, 4, 3, 3, 2, 2)[row]
            img.putpixel((x, y), c[max(0, min(5, shade + rng.choice((-1, 0, 0, 1))))])
    save(img, "block/thatch")


def icon():
    """Rolling hills and a willow, for the mod list."""
    img = image(32, 32)
    for y in range(32):
        for x in range(32):
            img.putpixel((x, y), (130 + y * 3, 190 + y, 240, 255))
    hill = lambda x, a, b, c: a + b * ((x - c) / 16) ** 2
    for x in range(32):
        for y in range(32):
            if y > hill(x, 18, 5, 24):
                img.putpixel((x, y), (126, 168, 88, 255))
            if y > hill(x, 21, 6, 6):
                img.putpixel((x, y), (96, 148, 66, 255))
    for y in range(12, 24):
        for x in (10, 11):
            img.putpixel((x, y), RAMPS["willow_bark"][4 if x == 10 else 2])
    rng = random.Random(3)
    for x in range(3, 19):
        for y in range(5, 21):
            inside = ((x - 10.5) / 7.5) ** 2 + ((y - 10) / 5) ** 2 < 1
            hang = x in (3, 4, 6, 15, 17, 18) and 9 < y < 15 + x % 5
            if inside or hang:
                img.putpixel((x, y), rng.choice(((157, 184, 88, 255), (134, 160, 71, 255), (182, 207, 114, 255))))
    path = OUT.parent.parent / "bigfatmod_world/icon.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.resize((128, 128), Image.NEAREST).save(path)


def main():
    for wood in ("willow", "maple", "larch", "palm", "rubberwood", "wisteria", "lumen"):
        save(planks(wood), f"block/{wood}_planks")
        save(log_side(f"{wood}_bark", 3, cracks=wood not in ("maple", "rubberwood")), f"block/{wood}_log")
        save(log_top(wood, f"{wood}_bark"), f"block/{wood}_log_top")
        save(log_side(wood, 4, rough=False), f"block/stripped_{wood}_log")
        save(log_top(wood, wood), f"block/stripped_{wood}_log_top")
        door(wood), trapdoor(wood), signs(wood), shelf(wood)
    save(leaves(34, 0.95), "block/red_maple_leaves")
    save(leaves(35, 0.9), "block/orange_maple_leaves")
    save(needles(36), "block/larch_leaves")
    save(leaves(33, 0.72, droop=True), "block/willow_leaves")
    fruit_leaves(), fruit_items(), saplings(), strands(), hedge(), low_wall(), plants(), coast(), underground(), icon()
    if len(sys.argv) > 1:
        files = sorted(OUT.rglob("*.png"))
        sheet = Image.new("RGBA", (10 * 150, (len(files) // 10 + 1) * 150), (120, 150, 190, 255))
        for i, f in enumerate(files):
            img = Image.open(f).convert("RGBA")
            img = img.resize((img.width * 128 // max(img.size), img.height * 128 // max(img.size)), Image.NEAREST)
            sheet.paste(img, (i % 10 * 150 + 10, i // 10 * 150 + 10), img)
        sheet.save(sys.argv[1])


main()
