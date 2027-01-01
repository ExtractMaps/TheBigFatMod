"""Builds the standing stones, the old windmill, the lighthouse, the ruined workshop, the wrecked spacecraft and the hot spring bath. In all of them y = 0 takes the place of the grass."""
import math
import random


class Plan:
    """A building that is put together block by block."""

    def __init__(self, seed):
        self.world, self.data, self.rng = {}, {}, random.Random(seed)

    def put(self, x, y, z, name, **state):
        name = name if ":" in name else f"minecraft:{name}"
        self.world[x, y, z] = (name, tuple(sorted(state.items())))

    def own(self, x, y, z, name, **state):
        self.put(x, y, z, f"bigfatmod:{name}", **state)

    def finish(self):
        size = tuple(max(p[i] for p in self.world) + 1 for i in range(3))
        assert min(min(p) for p in self.world) >= 0, "a block is outside the building"
        return self.world, self.data, size


def standing_stones():
    """A ring of old stones on a hill. Two pairs still carry their lintel."""
    plan = Plan(11)
    rng, middle = plan.rng, 8
    rock = lambda: rng.choice(("stone", "stone", "andesite", "mossy_cobblestone", "cobblestone"))
    for x in range(17):
        for z in range(17):
            r = math.hypot(x - middle, z - middle)
            if r < 8.3:
                if r < 2.2 or 5.6 < r < 7.4:
                    plan.put(x, 0, z, rng.choice(("coarse_dirt", "gravel", "moss_block")))
                else:
                    plan.put(x, 0, z, "grass_block", snowy="false")
                for y in range(1, 7):
                    plan.put(x, y, z, "air")
    heights = (4, 4, 3, 5, 1, 4, 4, 2, 5, 3)
    tops = []
    for i, tall in enumerate(heights):
        angle = math.tau * i / len(heights)
        x, z = round(middle + 6.4 * math.cos(angle)), round(middle + 6.4 * math.sin(angle))
        tops.append((x, z, tall))
        for y in range(0, tall + 1):
            plan.put(x, y, z, rock())
        if tall > 2:
            dx, dz = (1, 0) if abs(math.sin(angle)) > 0.7 else (0, 1)
            for y in range(0, tall):
                plan.put(x + dx, y, z + dz, rock())
    for a, b in ((0, 1), (5, 6)):
        (x0, z0, tall), (x1, z1, _) = tops[a], tops[b]
        steps = max(abs(x1 - x0), abs(z1 - z0))
        for i in range(steps + 1):
            x, z = round(x0 + (x1 - x0) * i / steps), round(z0 + (z1 - z0) * i / steps)
            plan.put(x, tall + 1, z, rock())
            if i < steps:
                plan.put(round(x0 + (x1 - x0) * (i + 1) / steps), tall + 1, z, rock())
    plan.put(middle, 0, middle, "chiseled_stone_bricks")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        plan.put(middle + dx, 1, middle + dz, "stone_brick_slab", type="bottom", waterlogged="false")
    plan.put(middle, 1, middle, "mossy_stone_bricks")
    return plan.finish()


def windmill():
    """A round tower with a thatched cap. One of its four sails has lost its cloth."""
    plan = Plan(12)
    rng, cx, cz = plan.rng, 8, 5
    for y in range(0, 15):
        radius = 4.3 if y < 5 else 3.7 if y < 10 else 3.2
        for x in range(17):
            for z in range(11):
                r = math.hypot(x - cx, z - cz)
                if r > radius:
                    continue
                shell = any(math.hypot(x + dx - cx, z + dz - cz) > radius for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if y in (5, 10) and not shell:
                    plan.own(x, y, z, "larch_planks")
                elif y == 0:
                    plan.own(x, y, z, "larch_planks") if not shell else plan.put(x, y, z, "cobblestone")
                elif not shell:
                    plan.put(x, y, z, "air")
                elif y < 4:
                    plan.put(x, y, z, rng.choice(("cobblestone", "cobblestone", "mossy_cobblestone", "stone_bricks")))
                elif y in (4, 9, 14):
                    plan.own(x, y, z, "stripped_larch_wood", axis="y")
                else:
                    plan.put(x, y, z, "calcite" if rng.random() > 0.06 else "diorite")
    # The cap: rings of thatch that get smaller.
    for step, radius in enumerate((4.3, 3.4, 2.4, 1.3)):
        for x in range(17):
            for z in range(11):
                if math.hypot(x - cx, z - cz) <= radius:
                    plan.own(x, 15 + step, z, "thatch")
    plan.own(cx, 19, cz, "thatch_slab", type="bottom", waterlogged="false")

    # Door on the south side, windows on every floor, and a ladder along the north wall.
    door = max(z for x, y, z in plan.world if x == cx and y == 1)
    for y, half in ((1, "lower"), (2, "upper")):
        plan.own(cx, y, door, "larch_door", facing="north", half=half, hinge="left", open="true", powered="false")
    for y in (7, 12):
        for x, z, sides in ((min(x for x, h, z in plan.world if z == cz and h == y), cz, ("north", "south")), (max(x for x, h, z in plan.world if z == cz and h == y), cz, ("north", "south"))):
            plan.put(x, y, z, "glass_pane", **{s: str(s in sides).lower() for s in ("north", "east", "south", "west")}, waterlogged="false")
    ladder = 3
    for y in range(1, 11):
        plan.put(cx, y, ladder, "ladder", facing="south", waterlogged="false")
        plan.put(cx, y, ladder - 1, "stripped_spruce_log", axis="y")

    # What the miller left: a shaft through every floor, a grindstone, hay and sacks.
    for y in range(1, 15):
        if y not in (1, 2):
            plan.own(cx + 1, y, cz, "stripped_larch_log", axis="y")
    plan.put(cx + 1, 1, cz, "smooth_stone")
    plan.put(cx + 1, 2, cz, "grindstone", face="floor", facing="north")
    for x, y, z in ((cx - 2, 1, cz + 1), (cx - 2, 1, cz), (cx - 2, 2, cz + 1), (cx - 1, 6, cz + 1)):
        plan.put(x, y, z, "hay_block", axis="y")
    plan.put(cx - 2, 6, cz, "barrel", facing="up", open="false")
    plan.data[cx - 2, 6, cz] = {"id": "minecraft:barrel"}
    plan.put(cx - 1, 11, cz, "chest", facing="east", type="single", waterlogged="false")
    plan.data[cx - 1, 11, cz] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/windmill"}
    plan.put(cx, 4, cz + 1, "lantern", hanging="true", waterlogged="false")

    # Sails on the south side, turned by an axle from the top floor.
    front = cz + 5
    for z in range(cz + 1, front + 1):
        plan.own(cx, 12, z, "larch_log", axis="z")
    for arm, (dx, dy) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        for i in range(1, 8):
            x, y = cx + dx * i, 12 + dy * i
            plan.own(x, y, front, "stripped_larch_log", axis="x" if dx else "y")
            if i > 1:
                sx, sy = x - dy, y + dx
                cloth = arm != 2 and rng.random() > 0.12
                if cloth:
                    plan.put(sx, sy, front, "white_wool")
                elif i % 2:
                    plan.own(sx, sy, front, "larch_fence", north="false", south="false", east="false", west="false", waterlogged="false")
    return plan.finish()


def round_walls(plan, cx, cz, radius, bottom, top, wall, inside="air"):
    """A round tower wall. The wall is a function of x, y and z that places a block."""
    reach = range(-math.ceil(radius), math.ceil(radius) + 1)
    near = lambda dx, dz: math.hypot(dx, dz) <= radius
    for y in range(bottom, top):
        for dx in reach:
            for dz in reach:
                if near(dx, dz):
                    if all(near(dx + a, dz + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                        plan.put(cx + dx, y, cz + dz, inside)
                    else:
                        wall(cx + dx, y, cz + dz)


def lighthouse():
    """A striped tower of chalk bricks with its lamp still burning, and the keeper's room at the foot."""
    plan = Plan(13)
    rng, cx, cz = plan.rng, 6, 6

    def brick(x, y, z):
        if y < 3:
            plan.put(x, y, z, rng.choice(("stone_bricks", "stone_bricks", "cobblestone", "mossy_stone_bricks")))
        elif (y - 3) // 4 % 2:
            plan.put(x, y, z, "red_terracotta")
        else:
            plan.own(x, y, z, "chalk_bricks")

    round_walls(plan, cx, cz, 5.3, 0, 1, lambda x, y, z: plan.put(x, y, z, "cobblestone"), "stone_bricks")
    round_walls(plan, cx, cz, 4.3, 1, 7, brick)
    round_walls(plan, cx, cz, 3.4, 7, 23, brick)
    # The step where the tower gets thinner, the floors, and the balcony around the lamp.
    for y, radius, block in ((7, 4.3, "spruce_planks"), (15, 2.6, "spruce_planks"), (23, 4.7, "stone_bricks")):
        for dx in range(-5, 6):
            for dz in range(-5, 6):
                if math.hypot(dx, dz) <= radius and (y != 7 or plan.world.get((cx + dx, 7, cz + dz), ("minecraft:air",))[0] == "minecraft:air"):
                    plan.put(cx + dx, y, cz + dz, block)
    rail = {(dx, dz) for dx in range(-5, 6) for dz in range(-5, 6) if 3.9 < math.hypot(dx, dz) <= 4.7}
    for dx, dz in rail:
        joins = {"north": (dx, dz - 1), "east": (dx + 1, dz), "south": (dx, dz + 1), "west": (dx - 1, dz)}
        plan.put(cx + dx, 24, cz + dz, "iron_bars", **{side: str(at in rail).lower() for side, at in joins.items()}, waterlogged="false")
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for y in range(24, 28):
                corner = abs(dx) == 2 and abs(dz) == 2
                if y == 27:
                    plan.put(cx + dx, y, cz + dz, "red_terracotta")
                elif corner:
                    plan.own(cx + dx, y, cz + dz, "chalk_brick_wall", north="none", east="none", south="none", west="none", up="true", waterlogged="false")
                elif 2 in (abs(dx), abs(dz)):
                    plan.put(cx + dx, y, cz + dz, "glass")
                else:
                    plan.put(cx + dx, y, cz + dz, "air")
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            plan.put(cx + dx, 28, cz + dz, "red_terracotta")
    plan.put(cx, 29, cz, "lightning_rod", facing="up", powered="false", waterlogged="false")
    plan.put(cx, 24, cz, "stone_bricks")
    for y in (25, 26):
        plan.put(cx, y, cz, "sea_lantern")
    # A ladder from the room to the lamp, along the north wall.
    north = min(z for x, y, z in plan.world if x == cx and y == 10)
    for y in range(1, 24):
        plan.put(cx, y, north, "stone_bricks")
        plan.put(cx, y, north + 1, "ladder", facing="south", waterlogged="false")
    plan.put(cx, 24, cz - 2, "air"), plan.put(cx, 25, cz - 2, "air"), plan.put(cx, 24, north + 1, "air")
    door = max(z for x, y, z in plan.world if x == cx and y == 1)
    for y, half in ((1, "lower"), (2, "upper")):
        plan.put(cx, y, door, "spruce_door", facing="north", half=half, hinge="left", open="false", powered="false")
    for y in (4, 11, 18):
        for x in {min(x for x, h, z in plan.world if z == cz and h == y), max(x for x, h, z in plan.world if z == cz and h == y)}:
            plan.put(x, y, cz, "glass_pane", north="true", south="true", east="false", west="false", waterlogged="false")
    plan.put(cx - 2, 1, cz, "red_bed", facing="north", part="foot", occupied="false")
    plan.put(cx - 2, 1, cz - 1, "red_bed", facing="north", part="head", occupied="false")
    plan.put(cx + 3, 1, cz, "chest", facing="west", type="single", waterlogged="false")
    plan.data[cx + 3, 1, cz] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/lighthouse"}
    plan.put(cx + 2, 1, cz + 2, "barrel", facing="up", open="false")
    plan.data[cx + 2, 1, cz + 2] = {"id": "minecraft:barrel"}
    plan.put(cx - 2, 1, cz + 2, "cartography_table")
    plan.put(cx, 6, cz, "lantern", hanging="true", waterlogged="false")
    return plan.finish()


def workshop():
    """A brick workshop with half its roof gone. The furnaces still stand around a cold forge."""
    plan = Plan(14)
    rng, wide, deep = plan.rng, 13, 10
    for x in range(wide):
        for z in range(deep):
            edge = x in (0, wide - 1) or z in (0, deep - 1)
            plan.put(x, 0, z, rng.choice(("bricks", "bricks", "cobblestone")) if edge else rng.choice(("smooth_stone", "smooth_stone", "polished_andesite", "gravel")))
            # The east end has fallen down further.
            top = 5 - (rng.randint(0, 2) if x > 6 else 0) - (rng.randint(1, 2) if x > 9 else 0)
            for y in range(1, 8):
                corner = x in (0, wide - 1) and z in (0, deep - 1)
                if edge and y < top:
                    plan.put(x, y, z, "polished_andesite" if corner else rng.choice(("bricks", "bricks", "bricks", "bricks", "cobblestone", "mossy_cobblestone")))
                else:
                    plan.put(x, y, z, "air")
    for x in range(0, 8):
        for z in range(deep):
            y = 5 + min(z, deep - 1 - z) // 2
            if x < 5 or rng.random() > 0.45:
                plan.put(x, y, z, "cut_copper_slab" if rng.random() < 0.3 else "exposed_cut_copper_slab" if rng.random() < 0.5 else "weathered_cut_copper_slab", type="bottom" if min(z, deep - 1 - z) % 2 == 0 else "top", waterlogged="false")
    for z in range(1, deep - 1):
        for y in range(5, 5 + min(z, deep - 1 - z) // 2):
            plan.put(0, y, z, "bricks")
    for x in (4, 7):
        for z in range(1, deep - 1):
            plan.put(x, 5, z, "stripped_dark_oak_log", axis="z")
    # A wide doorway on the south side, and windows.
    for x in (5, 6):
        for y in (1, 2, 3):
            plan.put(x, y, deep - 1, "air")
    for x in (2, 9):
        for z in (0, deep - 1):
            plan.put(x, 2, z, "iron_bars", east="true", west="true", north="false", south="false", waterlogged="false")
    # The forge: a chimney between two furnaces.
    for y in range(1, 10):
        plan.put(2, y, 1, "bricks")
    plan.put(1, 1, 1, "blast_furnace", facing="south", lit="false"), plan.put(3, 1, 1, "blast_furnace", facing="south", lit="false")
    plan.put(2, 1, 2, "cauldron"), plan.put(5, 1, 3, "chipped_anvil", facing="east")
    plan.put(1, 1, 4, "smithing_table"), plan.put(1, 1, 5, "crafting_table"), plan.put(8, 1, 1, "stonecutter", facing="south")
    for x, z in ((9, 3), (10, 3), (9, 4), (10, 6)):
        plan.put(x, 1, z, rng.choice(("bricks", "cobblestone", "brick_slab")))
    for y in (1, 2):
        plan.put(11, y, 1, "lightning_rod", facing="up", powered="false", waterlogged="false")
    for x in range(8, 12):
        plan.put(x, 1, 7, "waxed_copper_block" if x % 2 else "waxed_exposed_copper")
    plan.put(4, 4, 5, "iron_chain", axis="y", waterlogged="false"), plan.put(4, 3, 5, "lantern", hanging="true", waterlogged="false")
    plan.put(1, 1, 7, "chest", facing="east", type="single", waterlogged="false")
    plan.data[1, 1, 7] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/workshop"}
    plan.put(1, 1, 8, "barrel", facing="up", open="false")
    plan.data[1, 1, 8] = {"id": "minecraft:barrel"}
    return plan.finish()


def wreck():
    """A small spacecraft that came down nose first. Its back is broken and the tail stands higher than the nose."""
    plan = Plan(16)
    rng, mid, long = plan.rng, 9, 33
    shell = lambda x, y, z: "scorched_hull" if math.sin(x * 0.55 + z * 0.4) + math.sin(y * 0.8 + z * 0.7 - x * 0.3) > 0.75 else "hull_plating"

    def line(x):
        """The height of the middle of the hull, and how thick it is there."""
        t = x / (long - 1)
        return 1.2 + 6.5 * t, 4.3 * min(1.0, (t * 3.2 + 0.08)) ** 0.6 * (1 - 0.25 * max(0, t - 0.7) / 0.3)

    for x in range(long):
        cy, r = line(x)
        gap = 15 <= x <= 18
        for z in range(19):
            for y in range(0, 15):
                dy, dz = y - cy, z - mid
                far = math.hypot(dy * 1.15, dz)
                if far > r:
                    continue
                if far > r - 1.1:
                    hole = rng.random() < (0.72 if gap else 0.015) or (x > 9 and dy > r * 0.45 and dz > 0 and 20 < x < 25)
                    if y == 0:
                        plan.own(x, y, z, "ash")
                    elif hole:
                        plan.put(x, y, z, "air")
                    elif abs(dy) < 0.6 and x % 5 == 2 and not gap:
                        plan.own(x, y, z, "hull_light")
                    elif 2 <= x <= 6 and dy > 0.9:
                        plan.put(x, y, z, "tinted_glass")
                    else:
                        plan.own(x, y, z, shell(x, y, z))
                elif -2.4 < dy <= -1.4:
                    plan.own(x, y, z, "scorched_hull" if gap or rng.random() < 0.25 else "hull_plating")
                else:
                    plan.put(x, y, z, "air" if y else "gravel")
    # Ribs inside the hull.
    for x in (11, 21, 26):
        cy, r = line(x)
        for z in range(19):
            for y in range(1, 15):
                far = math.hypot((y - cy) * 1.15, z - mid)
                if r - 1.9 < far <= r - 1.1 and y - cy > -1.4:
                    plan.put(x, y, z, "polished_basalt", axis="x")
    # Swept wings. The left one has snapped off short.
    for x in range(17, 30):
        cy, r = line(x)
        y = round(cy - 0.6)
        for side, end in ((-1, 5), (1, 2.4)):
            out = r + min(end, (x - 16) * 0.75)
            for z in range(19):
                away = (z - mid) * side
                if r - 0.6 < away <= out:
                    plan.own(x, y, z, "scorched_hull" if away > out - 1 else "hull_plating")
    # Two cold engines.
    cy, r = line(long - 1)
    for dz in (-2, 2):
        for x in range(long - 3, long + 2):
            for z in range(mid + dz - 2, mid + dz + 3):
                for y in range(round(cy) - 2, round(cy) + 3):
                    far = math.hypot(y - round(cy), z - mid - dz)
                    if far <= 1.1 and x == long - 2:
                        plan.own(x, y, z, "hull_light")
                    elif 1.3 < far <= 2.3:
                        plan.own(x, y, z, "scorched_hull")
                    elif far <= 1.3 and x > long - 2:
                        plan.put(x, y, z, "air")
    cy, r = line(28)
    floor = math.floor(cy - 1.4) + 1
    for z, name in ((mid - 1, "chest"), (mid + 1, "barrel")):
        plan.own(28, floor - 1, z, "hull_plating")
        if name == "chest":
            plan.put(28, floor, z, "chest", facing="west", type="single", waterlogged="false")
            plan.data[28, floor, z] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/wreck"}
        else:
            plan.put(28, floor, z, "barrel", facing="up", open="false")
            plan.data[28, floor, z] = {"id": "minecraft:barrel", "LootTable": "bigfatmod:chests/wreck"}
    cy, _ = line(22)
    plan.put(22, math.floor(cy - 1.4) + 1, mid + 1, "redstone_lamp", lit="false")
    cy, _ = line(7)
    plan.put(7, math.floor(cy - 1.4) + 1, mid, "polished_blackstone_brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
    plan.own(5, math.floor(cy - 1.4) + 1, mid, "hull_light")
    return plan.finish()


def engine():
    """An engine that was torn off, lying on its side with its lower half in the ash."""
    plan = Plan(17)
    for x in range(13):
        r = 4.4 if x > 2 else 3.4 + 0.5 * x
        for z in range(11):
            for y in range(-1, 6):
                far = math.hypot(y - 0.4, z - 5)
                if far > r:
                    continue
                if y < 0:
                    plan.own(x, y + 1, z, "ash")
                elif far > r - 1.1:
                    plan.own(x, y + 1, z, "scorched_hull" if x % 5 == 2 or x > 10 else "hull_plating")
                elif far < 1.3 and x < 10:
                    plan.own(x, y + 1, z, "hull_light" if x in (3, 9) else "scorched_hull")
                elif x in (3, 9) and (z == 5 or y == 0):
                    plan.put(x, y + 1, z, "polished_basalt", axis="y" if z == 5 else "z")
                else:
                    plan.put(x, y + 1, z, "air")
    return plan.finish()


def hot_spring_bath():
    """A round pool of warm water with a bench of stone inside it and a small open roof beside it."""
    plan = Plan(15)
    rng, cx, cz = plan.rng, 6, 6
    for x in range(13):
        for z in range(13):
            r = math.hypot(x - cx, z - cz)
            if r > 6.4:
                continue
            for y in range(3, 8):
                plan.put(x, y, z, "air")
            plan.put(x, 0, z, "stone")
            if r < 2.6:
                plan.own(x, 0, z, "hot_spring_stone"), plan.put(x, 1, z, "water", level="0"), plan.put(x, 2, z, "water", level="0")
            elif r < 4.2:
                # The bench: one block higher, so bathers sit with their head above the water.
                plan.own(x, 1, z, "hot_spring_stone"), plan.put(x, 2, z, "water", level="0")
            elif r < 5.3:
                plan.put(x, 1, z, "stone"), plan.put(x, 2, z, rng.choice(("smooth_stone", "andesite", "mossy_cobblestone", "polished_andesite")))
            else:
                plan.put(x, 1, z, "stone"), plan.put(x, 2, z, rng.choice(("gravel", "moss_block", "coarse_dirt", "stone")))
    for x, z in ((2, 1), (10, 1), (2, 2), (10, 2)):
        for y in range(3, 6):
            plan.put(x, y, z, "spruce_fence", north="false", south="false", east="false", west="false", waterlogged="false")
    for x in range(1, 12):
        for z in range(0, 4):
            if math.hypot(x - cx, z - cz) <= 7:
                plan.put(x, 6, z, "spruce_slab", type="bottom" if z in (0, 3) else "top", waterlogged="false")
    for x in (3, 9):
        plan.put(x, 5, 2, "lantern", hanging="true", waterlogged="false")
        plan.put(x, 6, 2, "spruce_planks")
    for x, z in ((1, 7), (11, 5), (4, 11), (9, 10)):
        plan.put(x, 3, z, "moss_carpet")
    plan.put(11, 3, 7, "barrel", facing="up", open="false")
    plan.data[11, 3, 7] = {"id": "minecraft:barrel"}
    return plan.finish()
