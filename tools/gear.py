"""The art, models, recipes and texts of tools, building blocks, the engineer and drones. textures.py and resources.py call this; don't run it by itself."""
import math
import random

from PIL import Image, ImageDraw

from network import AMBER, BLUE, DYES, GREEN, RED, VIOLET, gem, mixed, rgb, unlit

SETS = ("hull", "novium", "nexite")
TOOLS = {"sword": [" X ", " X ", " S "], "pickaxe": ["XXX", " S ", " S "], "axe": ["XX", "XS", " S"], "shovel": ["X", "S", "S"], "hoe": ["XX", " S", " S"]}
# For each level: what the engineer wants and gives, and how much its work teaches.
TRADES = {
    1: (("copper_plate", 6, "emerald", 1, 2), ("emerald", 1, "coal_dust", 12, 1), ("emerald", 1, "quartz_dust", 6, 1), ("steel_ingot", 4, "emerald", 1, 2)),
    2: (("emerald", 2, "silicon", 3, 5), ("rubber", 8, "emerald", 1, 10), ("emerald", 4, "novium_dust", 2, 5)),
    3: (("emerald", 6, "signal_chip", 1, 10), ("novium_crystal", 3, "emerald", 2, 20), ("emerald", 5, "charged_crystal", 1, 10)),
    4: (("emerald", 9, "memory_chip", 1, 15), ("emerald", 7, "nexite_crystal", 2, 15)),
    5: (("emerald", 16, "quantum_chip", 1, 30), ("emerald", 24, "worn_seed_block", 1, 30)),
}
VANILLA = {"emerald"}


def textures(t):
    steel = t.STEEL

    def along(x, y):
        """How far up the diagonal from the bottom left, and how far beside it."""
        return (x + 15 - y) / 2, (x - 15 + y) / 2

    def over(*images):
        img = t.blank()
        for each in images:
            img.alpha_composite(each)
        return img

    def rod(ramp, start, end, width=0.8):
        return t.shade_mask(lambda x, y: start <= along(x, y)[0] <= end and abs(along(x, y)[1]) <= width, ramp)

    # ---- tool sets

    def arc(x, y):
        r = math.hypot(x - 2, y - 13)
        angle = math.degrees(math.atan2(13 - y, x - 2))
        return 9.2 < r < 12.1 and 8 < angle < 82

    heads = {
        "sword": lambda x, y: (5.5 <= along(x, y)[0] <= 14.5 and abs(along(x, y)[1]) <= min(1.1, 15 - along(x, y)[0])) or (4.5 <= along(x, y)[0] <= 5.5 and abs(along(x, y)[1]) <= 3),
        "pickaxe": arc,
        "axe": lambda x, y: -4.6 <= along(x, y)[1] <= 1.4 and abs(along(x, y)[0] - 10) <= 1.3 - min(0, along(x, y)[1]) * 0.55,
        "shovel": lambda x, y: math.hypot((along(x, y)[0] - 11.4) / 3.3, along(x, y)[1] / 2.1) < 1,
        "hoe": lambda x, y: 9.6 <= along(x, y)[0] <= 11.9 and -4.1 <= along(x, y)[1] <= 1.2,
    }
    for ramp in ("novium", "nexite"):
        for name, inside in heads.items():
            handle = rod("steel", 0.5, 5 if name == "sword" else 10.5)
            t.save(over(handle, t.shade_mask(inside, ramp)), f"item/{ramp}_{name}")

    # ---- tools

    def tool(colors, draw, end=8.5):
        img = rod("steel", 0.5, end)
        draw(ImageDraw.Draw(img), colors)
        return img

    wrench = over(rod("pale", 0.5, 10, 1.1), t.shade_mask(lambda x, y: math.hypot(x - 11, y - 4) < 4.4 and not (along(x, y)[0] > 11 and abs(along(x, y)[1]) < 1.3), "pale"))
    d = ImageDraw.Draw(wrench)
    for k in range(4):
        d.point((3 + k, 12 - k), BLUE[1 + k % 2])
    t.save(wrench, "item/wrench")

    def screen(colors, draw):
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((1, 2, 14, 13), steel[1], steel[4])
        d.line((1, 2, 13, 2), steel[0])
        d.line((1, 2, 1, 12), steel[0])
        d.rectangle((3, 4, 12, 10), colors[0], steel[6])
        for x in (4, 7, 10):
            d.line((x, 12, x + 1, 12), steel[3])
        draw(d, colors)
        return img

    def words(d, c):
        for y, end in ((5, 10), (7, 8), (9, 11)):
            d.line((5, y, end, y), c[3] if y == 5 else c[2])

    def pulse(d, c):
        d.line((4, 7, 5, 7), c[2])
        d.line((6, 6, 6, 5), c[3])
        d.line((7, 7, 7, 9), c[3])
        d.line((8, 8, 8, 6), c[2])
        d.line((9, 7, 11, 7), c[2])
        d.point((11, 5), RED[2])

    t.save(screen(BLUE, words), "item/guide_tablet")
    t.save(screen(GREEN, pulse), "item/network_scanner")

    def sprayer(d, c):
        d.rectangle((6, 4, 10, 9), steel[1], steel[4])
        d.line((6, 4, 9, 4), steel[0])
        d.rectangle((7, 6, 9, 8), c[1])
        d.point((7, 6), c[3])
        d.rectangle((10, 2, 11, 4), steel[3], steel[5])
        for (x, y), color in (((13, 1), BLUE[2]), ((14, 3), VIOLET[2]), ((12, 0), GREEN[2]), ((13, 5), AMBER[2]), ((15, 1), RED[2]), ((15, 5), BLUE[1])):
            d.point((x, y), color)

    t.save(tool(GREEN, sprayer, 6), "item/color_sprayer")

    def heat(d, c):
        d.rectangle((7, 4, 10, 8), steel[1], steel[4])
        d.point((8, 6), AMBER[3])
        d.point((9, 6), BLUE[3])
        d.rectangle((6, 1, 8, 4), AMBER[1], AMBER[0])
        d.line((7, 1, 7, 3), AMBER[3])
        d.rectangle((11, 6, 14, 8), BLUE[1], BLUE[0])
        d.line((12, 7, 14, 7), BLUE[3])

    t.save(tool(AMBER, heat, 6), "item/heat_tool")

    def cannon():
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((1, 5, 14, 7), steel[1], steel[5])
        d.line((2, 5, 13, 5), steel[0])
        d.rectangle((3, 9, 13, 10), steel[3], steel[5])
        d.line((5, 8, 14, 8), AMBER[2])
        d.line((9, 8, 14, 8), AMBER[3])
        d.rectangle((2, 8, 4, 13), steel[4], steel[6])
        d.line((3, 9, 3, 12), steel[2])
        d.rectangle((6, 3, 9, 4), BLUE[1], BLUE[0])
        d.point((7, 3), BLUE[3])
        return img

    t.save(cannon(), "item/rail_cannon")
    t.save(over(rod("pale", 0.5, 10), t.shade_mask(lambda x, y: abs(x - 11.5) + abs(y - 3.5) < 3.6, "charged")), "item/charged_staff")
    t.save(over(rod("steel", 0.5, 8), t.shade_mask(lambda x, y: 7 <= along(x, y)[0] <= 13 and abs(along(x, y)[1]) <= (13.2 - along(x, y)[0]) / 3.2, "novium")), "item/engraver")

    plate = t.blank()
    d = ImageDraw.Draw(plate)
    d.rectangle((1, 4, 14, 11), steel[1], steel[4])
    d.line((1, 4, 13, 4), steel[0])
    for x in (2, 13):
        d.point((x, 5), steel[5])
        d.point((x, 10), steel[5])
    d.line((4, 7, 11, 7), steel[6])
    d.line((4, 9, 8, 9), steel[6])
    t.save(plate, "item/name_plate")

    # ---- building blocks

    def bricks(colors, seed):
        light, main, low, gap = colors
        rng = random.Random(seed)
        img = Image.new("RGBA", (16, 16), gap)
        d = ImageDraw.Draw(img)
        for row in range(4):
            for column in range(-1, 2):
                x, y = column * 8 + (row % 2) * 4, row * 4
                d.rectangle((x, y, x + 6, y + 2), mixed(main, low, rng.choice((0, 0.2, 0.35))))
                d.line((x, y, x + 6, y), light)
                d.line((x + 1, y + 2, x + 6, y + 2), low)
        # What sticks out on the right comes back on the left.
        for row in (1, 3):
            part = img.crop((4, row * 4, 8, row * 4 + 3))
            img.paste(part, (0, row * 4))
            d.line((3, row * 4, 3, row * 4 + 2), gap)
        return img

    def pillar(colors):
        light, main, low, gap = colors
        side = Image.new("RGBA", (16, 16), main)
        d = ImageDraw.Draw(side)
        for x, color in ((0, light), (1, main), (2, low), (3, gap), (4, light), (7, low), (8, gap), (9, light), (11, low), (12, gap), (13, light), (15, gap)):
            d.line((x, 0, x, 15), color)
        end = Image.new("RGBA", (16, 16), main)
        d = ImageDraw.Draw(end)
        for k, color in ((0, gap), (1, light), (3, low), (4, gap), (5, light)):
            d.rectangle((k, k, 15 - k, 15 - k), outline=color)
        return side, end

    novium, nexite = t.RAMPS["novium"], t.RAMPS["nexite"]
    palettes = {
        "hull": (steel[0], steel[1], steel[2], steel[4]),
        "novium": (novium[4], mixed(novium[3], steel[1], 0.45), mixed(novium[2], steel[2], 0.4), mixed(novium[1], steel[4], 0.3)),
        "nexite": (nexite[4], mixed(nexite[3], steel[1], 0.4), mixed(nexite[2], steel[2], 0.35), mixed(nexite[1], steel[4], 0.3)),
    }
    for seed, (name, colors) in enumerate(palettes.items()):
        t.save(bricks(colors, seed), f"block/{name}_bricks")
        side, end = pillar(colors)
        t.save(side, f"block/{name}_pillar")
        t.save(end, f"block/{name}_pillar_end")

    light, main, low, gap = palettes["novium"]
    block = Image.new("RGBA", (16, 16), main)
    d = ImageDraw.Draw(block)
    d.rectangle((0, 0, 15, 15), outline=gap)
    d.line((0, 0, 14, 0), light)
    d.line((0, 0, 0, 14), light)
    d.rectangle((3, 3, 12, 12), outline=low)
    d.line((4, 12, 12, 12), light)
    d.line((12, 4, 12, 12), light)
    for x, y in ((5, 9), (6, 8), (7, 7), (8, 6), (9, 5), (8, 9), (9, 8)):
        d.point((x, y), light)
    t.save(block, "block/novium_block")

    crystal = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(crystal)
    for x, y in ((0, 0), (8, 0), (0, 8), (8, 8)):
        gem(d, [nexite[1], nexite[3], nexite[4], nexite[5]] if (x + y) % 16 else [nexite[1], nexite[2], nexite[3], nexite[4]], x, y, 8)
        d.line((x + 2, y + 5, x + 5, y + 2), nexite[4])
    t.save(crystal, "block/nexite_block")

    def framed(inner, edge, name):
        """The middle, the edge that the model adds, and both together for the item."""
        t.save(inner, f"block/{name}")
        t.save(edge, f"block/{name}_edge")
        whole = inner.copy()
        d = ImageDraw.Draw(whole)
        for box in ((0, 0, 15, 0), (0, 15, 15, 15), (0, 0, 0, 15), (15, 0, 15, 15)):
            whole.paste(edge.crop((box[0], box[1], box[2] + 1, box[3] + 1)), box[:2])
        t.save(whole, f"block/{name}_framed")

    edge = t.plate(70)
    edge.paste(Image.new("RGBA", (16, 1), steel[0]), (0, 0))
    framed(Image.new("RGBA", (16, 16), rgb("eef6ff")[:3] + (18,)), edge, "clear_glass")
    framed(Image.new("RGBA", (16, 16), rgb("ffe9a8")[:3] + (110,)), Image.new("RGBA", (16, 16), rgb("fff4cc")), "glowing_glass")

    for lit in (False, True):
        lamp = t.plate(71)
        d = ImageDraw.Draw(lamp)
        d.rectangle((2, 2, 13, 13), steel[1], steel[4])
        d.rectangle((4, 4, 11, 11), rgb("fff4cc") if lit else steel[3], rgb("ffdf90") if lit else steel[4])
        if lit:
            d.rectangle((6, 6, 9, 9), rgb("ffffff"))
        t.save(lamp, "block/light_fixture" + "_on" * lit)
        d.rectangle((7, 2, 8, 3), BLUE[2], BLUE[0])
        d.point((7, 2), BLUE[3])
        d.point((8, 2), BLUE[3])
        t.save(lamp, "block/sensor_light" + "_on" * lit)

    charge = Image.new("RGBA", (16, 16), rgb("c8402f"))
    d = ImageDraw.Draw(charge)
    d.line((0, 0, 0, 15), rgb("e8705a"))
    for x in (3, 7, 11, 15):
        d.line((x, 0, x, 15), rgb("94281d"))
        d.line((x + 1, 0, x + 1, 15), rgb("e8705a"))
    d.rectangle((0, 10, 15, 13), steel[1])
    d.line((0, 13, 15, 13), steel[3])
    for x in (5, 9):
        d.rectangle((x, 11, x + 1, 12), steel[6])
    t.save(charge, "block/tiny_explosive_side")
    top = Image.new("RGBA", (16, 16), rgb("94281d"))
    d = ImageDraw.Draw(top)
    for x in (4, 8):
        for y in (4, 8):
            d.rectangle((x, y, x + 3, y + 3), rgb("c8402f"), rgb("94281d"))
            d.point((x + 1, y + 1), rgb("e8705a"))
    d.rectangle((7, 7, 8, 8), steel[6])
    t.save(top, "block/tiny_explosive_top")
    fuse = Image.new("RGBA", (16, 16), rgb("d8c8a0"))
    t.save(fuse, "block/tiny_explosive_fuse")
    t.save(Image.new("RGBA", (16, 16), rgb("ffd468")), "block/tiny_explosive_fuse_on")

    # ---- drones

    def dock(img):
        d = t.inset(img, 2, 2, 13, 13)
        for x, y in ((4, 4), (9, 4), (4, 9), (9, 9)):
            d.rectangle((x, y, x + 2, y + 2), BLUE[1], BLUE[0])
            d.point((x + 1, y + 1), BLUE[3])
        d.rectangle((6, 6, 9, 9), steel[1], steel[4])

    front = t.plate(72)
    dock(front)
    t.save(front, "block/drone_dock_front_on")
    t.save(unlit(front), "block/drone_dock_front")
    pad = t.plate(73)
    d = ImageDraw.Draw(pad)
    d.ellipse((2, 2, 13, 13), outline=BLUE[1])
    d.line((7, 4, 7, 11), BLUE[2])
    d.line((8, 4, 8, 11), BLUE[2])
    d.line((4, 7, 11, 7), BLUE[2])
    d.line((4, 8, 11, 8), BLUE[2])
    t.save(pad, "block/drone_dock_top")
    body = t.plate(74)
    d = ImageDraw.Draw(body)
    d.rectangle((4, 5, 11, 10), steel[6])
    d.rectangle((5, 6, 10, 9), BLUE[1], BLUE[0])
    d.line((6, 6, 8, 6), BLUE[3])
    t.save(body, "entity/drone")
    rotor = Image.new("RGBA", (16, 16), steel[3])
    ImageDraw.Draw(rotor).rectangle((6, 0, 9, 15), steel[5])
    t.save(rotor, "entity/drone_rotor")

    # ---- the engineer, on the same layout as all villagers
    suit = Image.new("RGBA", (64, 64))
    d = ImageDraw.Draw(suit)
    # A band with goggles around the hat.
    d.rectangle((32, 11, 63, 12), steel[6])
    d.rectangle((40, 10, 47, 13), steel[6])
    for x in (41, 45):
        d.rectangle((x, 10, x + 1, 13), steel[3])
        d.rectangle((x, 11, x + 1, 12), BLUE[2])
        d.point((x, 11), BLUE[3])
    # A pale coat over the robe.
    d.rectangle((0, 44, 27, 63), steel[1])
    d.rectangle((6, 38, 17, 43), steel[1])
    for x in (0, 6, 14, 20):
        d.line((x, 44, x, 63), steel[2])
    d.line((9, 44, 9, 63), steel[3])
    d.line((10, 44, 10, 63), steel[0])
    d.rectangle((0, 53, 27, 54), steel[5])
    d.rectangle((9, 53, 10, 54), AMBER[2])
    d.rectangle((7, 47, 8, 49), BLUE[1])
    d.point((7, 47), BLUE[3])
    d.line((0, 63, 27, 63), BLUE[1])
    t.save(suit, "entity/villager/profession/engineer")
    t.save(suit, "entity/zombie_villager/profession/engineer")


def texts():
    return {
        "gui.bigfatmod.guide": "Guide", "gui.bigfatmod.guide.search": "Search",
        "gui.bigfatmod.dock.doing.0": "Drone is home", "gui.bigfatmod.dock.doing.1": "Fixing a cable", "gui.bigfatmod.dock.doing.2": "Bringing items",
        "gui.bigfatmod.dock.home": "Drone is home", "gui.bigfatmod.dock.flying": "Drone is flying",
        "gui.bigfatmod.dock.broken": "%s broken", "gui.bigfatmod.dock.list": "Keep on %s:", "gui.bigfatmod.dock.range": "Works within %s blocks",
        "gui.bigfatmod.dock.repair.on": "Repairs: on", "gui.bigfatmod.dock.repair.off": "Repairs: off", "gui.bigfatmod.dock.bring.on": "Brings: on", "gui.bigfatmod.dock.bring.off": "Brings: off",
        "item.bigfatmod.color_sprayer.clean": "Cleans", "item.bigfatmod.color_sprayer.hint": "Sneak and use it to change the colour",
        "item.bigfatmod.heat_tool.heat": "Heats", "item.bigfatmod.heat_tool.cold": "Cools", "item.bigfatmod.heat_tool.hint": "Sneak and use it in the air to swap",
        "item.bigfatmod.name_plate.hint": "Use it on a machine or an animal", "item.bigfatmod.rail_cannon.hint": "Shoots dense matter or nuggets", "item.bigfatmod.charged_staff.hint": "Hits much harder with power",
        "message.bigfatmod.sprayer.empty": "You have no %s dye", "message.bigfatmod.sprayer.no_dye": "You have no dye with you", "message.bigfatmod.cannon.no_ammo": "No dense matter or nuggets",
        "message.bigfatmod.tool.no_power": "It is empty. Put it in a charger", "message.bigfatmod.name_plate": "Named %s",
        "entity.bigfatmod.villager.engineer": "Engineer", "entity.minecraft.villager.bigfatmod.engineer": "Engineer",
    }


def building_blocks(r):
    M, A, D = r.M, r.A, r.D
    texture = lambda name: f"{M}block/{name}"

    def stairs(name, bricks):
        for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
            r.write(A / f"models/block/{name}{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": dict.fromkeys(("bottom", "top", "side"), texture(bricks))})
        variants = {}
        for facing, turn in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
            for half in ("bottom", "top"):
                for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                    y = turn
                    if half == "bottom" and shape.endswith("left"):
                        y -= 90
                    elif half == "top" and shape.endswith("right"):
                        y += 90
                    look = {"x": 180} if half == "top" else {}
                    if y % 360:
                        look["y"] = y % 360
                    if look:
                        look["uvlock"] = True
                    variants[f"facing={facing},half={half},shape={shape}"] = r.variant(name + ("" if shape == "straight" else "_" + shape.split("_")[0]), **look)
        r.blockstate(name, variants)
        r.item_from_block(name)

    def slab(name, bricks):
        for suffix, parent in (("", "slab"), ("_top", "slab_top")):
            r.write(A / f"models/block/{name}{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": dict.fromkeys(("bottom", "top", "side"), texture(bricks))})
        r.blockstate(name, {"type=bottom": r.variant(name), "type=top": r.variant(name + "_top"), "type=double": r.variant(bricks)})
        r.item_from_block(name)

    def wall(name, bricks):
        for suffix, parent in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
            r.write(A / f"models/block/{name}{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": {"wall": texture(bricks)}})
        parts = [{"apply": r.variant(name + "_post"), "when": {"up": "true"}}]
        for height, suffix in (("low", "_side"), ("tall", "_side_tall")):
            for side, y in r.NORTH_FIRST.items():
                parts.append({"apply": r.variant(name + suffix, uvlock=True, **({"y": y} if y else {})), "when": {side: height}})
        r.write(A / f"blockstates/{name}.json", {"multipart": parts})
        r.item_from_block(name, name + "_inventory")

    def double_loot(name):
        path = D / f"loot_table/blocks/{name}.json"
        r.write(path, {"type": "minecraft:block", "pools": [{"entries": [{"type": "minecraft:item", "name": M + name, "modifier": [
            {"type": "minecraft:set_count", "condition": {"type": "minecraft:match_block", "blocks": M + name, "state": {"type": "double"}}, "count": 2},
            {"type": "minecraft:explosion_decay"}]}], "rolls": 1}], "random_sequence": f"{M}blocks/{name}"})

    for kind in SETS:
        base = M + ("hull_plating" if kind == "hull" else kind + "_block")
        bricks = f"{kind}_bricks"
        r.cube(bricks)
        stairs(f"{kind}_brick_stairs", bricks)
        slab(f"{kind}_brick_slab", bricks)
        wall(f"{kind}_brick_wall", bricks)
        pillar = f"{kind}_pillar"
        r.write(A / f"models/block/{pillar}.json", {"parent": "minecraft:block/cube_column", "textures": {"side": texture(pillar), "end": texture(pillar + "_end")}})
        r.blockstate(pillar, r.axis_variants(pillar))
        r.item_from_block(pillar)
        shapes = {f"{kind}_brick_stairs": (["X  ", "XX ", "XXX"], 4, 1, "stairs"), f"{kind}_brick_slab": (["XXX"], 6, 2, "slabs"), f"{kind}_brick_wall": (["XXX", "XXX"], 6, 1, "walls")}
        r.shaped(bricks, ["XX", "XX"], {"X": base}, base, 16)
        r.shaped(pillar, ["X", "X"], {"X": M + bricks}, M + bricks, 2)
        r.recipe(bricks + "_cut", {"type": "minecraft:stonecutting", "ingredient": base, "result": r.result(bricks, 4)}, base)
        r.recipe(pillar + "_cut", {"type": "minecraft:stonecutting", "ingredient": M + bricks, "result": r.result(pillar, 1)}, M + bricks)
        r.block_data(pillar)
        for name, (pattern, count, cut, tag) in shapes.items():
            r.block_data(name)
            r.shaped(name, pattern, {"X": M + bricks}, M + bricks, count)
            r.recipe(name + "_cut", {"type": "minecraft:stonecutting", "ingredient": M + bricks, "result": r.result(name, cut)}, M + bricks)
            for where in ("block", "item"):
                r.tag(f"{where}/{tag}", M + name, ns="minecraft")
        double_loot(f"{kind}_brick_slab")

    for name, part in (("novium_block", "novium_ingot"), ("nexite_block", "nexite_crystal")):
        r.cube(name)
        unlock = M + part
        r.shaped(name, ["XXX"] * 3, {"X": "#c:ingots/novium" if "novium" in name else unlock}, unlock)
        r.shapeless(part + "_from_block", [M + name], M + name, 9, out=part)
        for where in ("block", "item"):
            r.tag(f"{where}/storage_blocks/{name.split('_')[0]}", M + name)

    for name in ("clear_glass", "glowing_glass"):
        r.write(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": {"force_translucent": True, "sprite": texture(name)}}})
        r.write(A / f"models/block/{name}_framed.json", {"parent": "minecraft:block/cube_all", "textures": {"all": {"force_translucent": True, "sprite": texture(name + "_framed")}}})
        r.blockstate(name, {"": r.variant(name)})
        r.item_from_block(name, name + "_framed")
        r.block_data(name)
        for where in ("block", "item"):
            r.tag(f"{where}/glass_blocks", M + name)
    r.shaped("clear_glass", ["GGG", "GQG", "GGG"], {"G": "minecraft:glass", "Q": "#c:dusts/quartz"}, M + "quartz_dust", 8)
    r.shaped("glowing_glass", ["GGG", "GLG", "GGG"], {"G": M + "clear_glass", "L": "minecraft:glowstone_dust"}, M + "clear_glass", 8)

    for name in ("light_fixture", "sensor_light"):
        for suffix in ("", "_on"):
            r.model(name + suffix, {"side": "machine_end", "front": name + suffix}, [r.box((2, 0, 2), (14, 2, 14), "side", end="front")])
        r.blockstate(name, {f"{k},lit={lit}": v for lit in ("false", "true") for k, v in r.all_variants(name + "_on" * (lit == "true")).items()})
        r.item_from_block(name, name + "_on")
        r.block_data(name)
    r.shapeless("light_fixture", ["#c:plates/steel", "minecraft:glowstone_dust", "minecraft:glass"], M + "steel_plate", 4)
    r.shapeless("sensor_light", [M + "light_fixture", "minecraft:redstone", "#c:dusts/quartz"], M + "light_fixture")

    for suffix in ("", "_on"):
        r.model("tiny_explosive" + suffix, {"side": "tiny_explosive_side", "top": "tiny_explosive_top", "fuse": "tiny_explosive_fuse" + suffix}, [
            r.box((4, 0, 4), (12, 6, 12), "side", end="top"), r.box((7.5, 6, 7.5), (8.5, 8, 8.5), "fuse")])
    r.blockstate("tiny_explosive", {f"lit={lit}": r.variant("tiny_explosive" + "_on" * (lit == "true")) for lit in ("false", "true")})
    r.item_from_block("tiny_explosive")
    r.block_data("tiny_explosive")
    r.TAGS["data/minecraft/tags/block/mineable/pickaxe.json"].remove(M + "tiny_explosive")
    r.shapeless("tiny_explosive", ["minecraft:gunpowder", "#c:dusts/coal", "minecraft:paper"], "minecraft:gunpowder", 4)


def engineer(r):
    M, D = r.M, r.D
    ident = lambda what: what if ":" in what else ("minecraft:" if what in VANILLA else M) + what
    for level, trades in TRADES.items():
        names = []
        for wants, count, gives, amount, xp in trades:
            name = f"engineer/{level}/{wants}_{gives}"
            names.append(M + name)
            r.write(D / f"villager_trade/{name}.json", {
                "gives": {"id": ident(gives), **({"count": amount} if amount > 1 else {})}, "max_uses": 12, "reputation_discount": 0.05 if wants != "emerald" or level < 4 else 0.2,
                "wants": {"id": ident(wants), **({"count": count} if count > 1 else {})}, "xp": xp})
        r.tag(f"villager_trade/engineer/level_{level}", *names, ns="bigfatmod")
        r.write(D / f"trade_set/engineer/level_{level}.json", {"amount": 2, "random_sequence": f"{M}trade_set/engineer/level_{level}", "trades": f"#{M}engineer/level_{level}"})
    r.tag("point_of_interest_type/acquirable_job_site", M + "engineer", ns="minecraft")


def resources(r):
    M, A = r.M, r.A
    plate, battery = "#c:plates/steel", M + "small_battery"

    def handheld(name, title=None):
        r.flat_item(name, title)
        r.write(A / f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{M}item/{name}"}})

    for name in ("wrench", "color_sprayer", "heat_tool", "charged_staff", "engraver"):
        handheld(name)
    for name in ("guide_tablet", "network_scanner", "rail_cannon", "name_plate"):
        r.flat_item(name)
    r.LANG.update({"item.bigfatmod.color_sprayer": "Colour Sprayer", "item.bigfatmod.heat_tool": "Heat and Cold Tool"})
    for kind, head, handle in (("novium", "#c:ingots/novium", "minecraft:stick"), ("nexite", M + "nexite_crystal", "#c:ingots/steel")):
        unlock = M + ("novium_ingot" if kind == "novium" else "nexite_crystal")
        r.tag(f"item/{kind}_tool_materials", unlock, ns="bigfatmod")
        for tool, pattern in TOOLS.items():
            name = f"{kind}_{tool}"
            handheld(name)
            r.shaped(name, pattern, {"X": head, "S": handle}, unlock)
            r.tag(f"item/{tool}s", M + name, ns="minecraft")

    r.shapeless("guide_tablet", ["minecraft:book", "minecraft:redstone", "#c:plates/iron"], "minecraft:book")
    r.shaped("wrench", ["S S", " N ", " S "], {"S": plate, "N": "#c:ingots/novium"}, M + "steel_plate")
    r.shapeless("network_scanner", [M + "light_panel", M + "signal_chip", "#bigfatmod:network_cables", plate], M + "signal_chip")
    r.shaped("color_sprayer", ["GS", "SC", " S"], {"G": "minecraft:glass", "S": plate, "C": M + "signal_chip"}, M + "signal_chip")
    r.shaped("heat_tool", ["HI ", "SCS", "B  "], {"H": M + "heating_coil", "I": "minecraft:blue_ice", "S": plate, "C": M + "memory_chip", "B": battery}, M + "memory_chip")
    r.shaped("rail_cannon", ["SSD", "QBM", "S  "], {"S": plate, "D": M + "dense_matter", "Q": M + "quantum_chip", "B": battery, "M": M + "motor"}, M + "dense_matter")
    r.shaped("charged_staff", ["  C", " S ", "B  "], {"C": M + "charged_crystal", "S": "#c:ingots/steel", "B": battery}, M + "charged_crystal")
    r.shaped("engraver", ["  C", " S ", "S  "], {"C": M + "novium_crystal", "S": "#c:ingots/steel"}, M + "novium_crystal")
    r.shaped("drone_dock", ["MQM", "PHP", " D "], {"M": r.MOTOR, "Q": M + "quantum_chip", "P": M + "nexite_pearl", "H": r.HULL, "D": M + "dense_matter"}, M + "quantum_chip")

    for suffix in ("", "_on"):
        r.write(A / f"models/block/drone_dock{suffix}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": M + "block/drone_dock_top", "bottom": M + "block/machine_end", "side": f"{M}block/drone_dock_front{suffix}"}})
    r.blockstate("drone_dock", {f"lit={lit}": r.variant("drone_dock" + "_on" * (lit == "true")) for lit in ("false", "true")})
    r.item_from_block("drone_dock", "drone_dock_on")
    r.block_data("drone_dock")

    building_blocks(r)
    engineer(r)

    painted = [f"minecraft:{dye}_{what}" for dye in DYES for what in ("wool", "carpet", "concrete", "concrete_powder", "terracotta", "glazed_terracotta", "stained_glass", "stained_glass_pane", "candle", "shulker_box")]
    r.tag("block/paintable", *painted, *(f"minecraft:{n}" for n in ("terracotta", "glass", "glass_pane", "candle", "shulker_box")), ns="bigfatmod")

    tools = [M + n for n in ("guide_tablet", "wrench", "network_scanner", "color_sprayer", "heat_tool", "engraver", *(f"{k}_{t}" for k in ("novium", "nexite") for t in TOOLS if t != "sword"))]
    weapons = [M + n for n in ("rail_cannon", "charged_staff", "novium_sword", "nexite_sword")]
    r.tag("item/category/tool", *tools, ns="bigfatmod")
    r.tag("item/category/weapon", *weapons, ns="bigfatmod")
    r.tag("item/category/machine", M + "drone_dock", ns="bigfatmod")
    r.tag("item/category/material", M + "name_plate", ns="bigfatmod")
    r.tag("item/tier/rare", *(M + n for n in ("drone_dock", "rail_cannon", "heat_tool", *(f"nexite_{t}" for t in TOOLS))), ns="bigfatmod")
    r.LANG.update(texts())

    r.step("guide", "root", "Read Me First", "Join a world with the mod, and you get the guide tablet", "Hold it and use it on any of our blocks to open that block's page", tab="power", icon="guide_tablet", trigger="done")
    r.step("scanner", "root", "Doctor's Orders", "Use a network scanner on a cable", "It lights up the broken device through walls", tab="network", icon="network_scanner", trigger="done")
    far = lambda name, parent, title, how, tip, icon=None: r.step(name, parent, title, how, tip, tab="far_end", icon=icon, trigger="done")
    far("repair_drone", "starforge", "Helping Hands", "Send out a repair drone", "It fixes broken cables with parts from your network", "drone_dock")
    far("color_sprayer", "wormhole_link", "Paint the Town", "Colour a cable with the colour sprayer", "Colours keep networks apart")
    far("heat_tool", "wormhole_link", "Hot and Cold", "Melt or freeze a block with the heat and cold tool", "It turns water to ice, and ice to water")
    far("charged_staff", "wormhole_link", "Big Stick Energy", "Hit something with a charged staff", "Keep a charger by your bed")
    far("rail_cannon", "charged_staff", "Rail Against It", "Fire a rail cannon", "Dense matter hits hardest. Nuggets are cheap")
