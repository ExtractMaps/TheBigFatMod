"""Builds the standing stones, the old windmill and the lighthouse. In all of them y = 0 takes the place of the grass."""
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
