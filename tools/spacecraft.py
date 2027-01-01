"""Builds the crashed spacecraft, and writes it in the game's own file format. y = 0 takes the place of the grass."""
import gzip
import math
import random
import struct

WORLD_VERSION = 5141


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


def spacecraft():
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
            plan.data[28, floor, z] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/spacecraft"}
        else:
            plan.put(28, floor, z, "barrel", facing="up", open="false")
            plan.data[28, floor, z] = {"id": "minecraft:barrel", "LootTable": "bigfatmod:chests/spacecraft"}
    cy, _ = line(22)
    plan.put(22, math.floor(cy - 1.4) + 1, mid + 1, "redstone_lamp", lit="false")
    cy, _ = line(7)
    plan.put(7, math.floor(cy - 1.4) + 1, mid, "polished_blackstone_brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false")
    plan.own(5, math.floor(cy - 1.4) + 1, mid, "hull_light")
    return plan.finish()


def packed_text(value):
    raw = value.encode()
    return struct.pack(">H", len(raw)) + raw


def payload(value):
    """Returns the type number and the bytes of a value in the game's file format."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, packed_text(value)
    if isinstance(value, dict):
        out = b""
        for key, entry in value.items():
            kind, raw = payload(entry)
            out += bytes([kind]) + packed_text(key) + raw
        return 10, out + b"\0"
    parts = [payload(entry) for entry in value]
    return 9, bytes([parts[0][0] if parts else 0]) + struct.pack(">i", len(parts)) + b"".join(raw for _, raw in parts)


def write_structure(path, world, data, size):
    states = sorted(set(world.values()))
    palette = [{"id": name, **({"properties": dict(properties)} if properties else {})} for name, properties in states]
    blocks = []
    for pos in sorted(world, key=lambda p: (p[1], p[2], p[0])):
        entry = {"pos": list(pos), "state": states.index(world[pos])}
        if pos in data:
            entry["nbt"] = data[pos]
        blocks.append(entry)
    root = {"DataVersion": WORLD_VERSION, "size": list(size), "palette": palette, "blocks": blocks, "entities": []}
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(b"\x0a\0\0" + payload(root)[1], mtime=0))
