"""Builds the empty cottage block by block, and saves buildings as structure files."""
import gzip
import random
import struct

WORLD_VERSION = 5141
WIDTH, HEIGHT, DEPTH = 13, 10, 13


def build():
    """North is z = 0. The door faces south, into the garden. The layer y = 0 takes the place of the grass."""
    world, data = {}, {}
    rng = random.Random(7)

    def put(x, y, z, name, **state):
        name = name if ":" in name else f"minecraft:{name}"
        world[x, y, z] = (name, tuple(sorted(state.items())))

    def own(x, y, z, name, **state):
        put(x, y, z, f"bigfatmod:{name}", **state)

    def stairs(x, y, z, facing, half="bottom"):
        own(x, y, z, "thatch_stairs", facing=facing, half=half, shape="straight", waterlogged="false")

    for x in range(1, 12):
        for z in range(13):
            for y in range(1, 9):
                put(x, y, z, "air")

    # Floor, stone footing, and white walls between willow timbers.
    for x in range(2, 11):
        for z in range(1, 8):
            edge = x in (2, 10) or z in (1, 7)
            if edge:
                put(x, 0, z, "cobblestone")
                put(x, 1, z, rng.choice(("cobblestone", "mossy_cobblestone", "stone_bricks")))
                corner = x in (2, 6, 10) and z in (1, 7) and (x, z) != (6, 7)
                for y in (2, 3):
                    own(x, y, z, "willow_log", axis="y") if corner else put(x, y, z, "calcite")
                own(x, 4, z, "willow_log", axis="x" if z in (1, 7) else "z")
            else:
                own(x, 0, z, "willow_planks")
    for z in range(2, 7):
        own(6, 4, z, "stripped_willow_log", axis="z")

    def window(x, y, z, along_x):
        sides = ("east", "west") if along_x else ("north", "south")
        put(x, y, z, "glass_pane", **{s: str(s in sides).lower() for s in ("north", "east", "south", "west")}, waterlogged="false")

    for x in (4, 8):
        window(x, 2, 1, True), window(x, 2, 7, True)
    window(2, 2, 4, False)

    # Gable walls and the thatched roof, which reaches one block past the walls.
    for x in (2, 10):
        for y, low, high in ((5, 2, 6), (6, 3, 5), (7, 4, 4)):
            for z in range(low, high + 1):
                own(x, y, z, "willow_planks")
        window(x, 5, 4, False)
    for x in range(1, 12):
        for step in range(4):
            stairs(x, 4 + step, step, "south"), stairs(x, 4 + step, 8 - step, "north")
        own(x, 7, 4, "thatch")
        own(x, 8, 4, "thatch_slab", type="bottom", waterlogged="false")

    # Chimney and hearth on the east side.
    for y in range(0, 10):
        put(11, y, 4, "bricks" if y > 1 else "cobblestone")
    for y in range(1, 4):
        put(10, y, 4, "bricks")
    put(10, 1, 4, "furnace", facing="west", lit="false")

    # Door, and things left behind by whoever lived here.
    for y, half in ((1, "lower"), (2, "upper")):
        own(6, y, 7, "willow_door", facing="north", half=half, hinge="left", open="false", powered="false")
    put(3, 1, 2, "white_bed", facing="north", part="head", occupied="false")
    put(3, 1, 3, "white_bed", facing="north", part="foot", occupied="false")
    put(4, 1, 2, "chest", facing="south", type="single", waterlogged="false")
    data[4, 1, 2] = {"id": "minecraft:chest", "LootTable": "bigfatmod:chests/cottage"}
    put(3, 1, 6, "bookshelf")
    put(9, 1, 2, "crafting_table")
    put(8, 1, 2, "barrel", facing="up", open="false")
    data[8, 1, 2] = {"id": "minecraft:barrel"}
    own(9, 1, 6, "willow_planks")
    own(9, 2, 6, "potted_bluebells")
    put(6, 3, 4, "lantern", hanging="true", waterlogged="false")
    for x in (5, 6, 7):
        for z in (4, 5):
            put(x, 1, z, "green_carpet" if (x + z) % 2 else "white_carpet")

    # Garden with a low wall, a gate, a path, a vegetable bed and flowers.
    for x in range(1, 12):
        for z in range(8, 13):
            put(x, 0, z, "grass_block", snowy="false")
    for z in range(8, 13):
        put(6, 0, z, "dirt_path")
    wall = {(x, 12) for x in range(1, 12) if x != 6} | {(x, z) for x in (1, 11) for z in range(9, 12)}
    for x, z in wall:
        joins = {"north": (x, z - 1), "east": (x + 1, z), "south": (x, z + 1), "west": (x - 1, z)}
        own(x, 1, z, "low_stone_wall", **{side: str(at in wall or at == (6, 12)).lower() for side, at in joins.items()}, waterlogged="false")
    own(6, 1, 12, "willow_fence_gate", facing="south", in_wall="false", open="false", powered="false")
    for x in (3, 4, 5, 7, 8, 9):
        own(x, 1, 8, "flowering_hedge" if x in (4, 8) else "hedge")
    for x in (2, 3, 4):
        for z in (10, 11):
            put(x, 0, z, "farmland", moisture="7")
            put(x, 1, z, "carrots" if z == 10 else "potatoes", age=str(rng.randint(4, 7)))
    for x, z, flower in ((8, 10, "oxeye_daisy"), (9, 10, "cornflower"), (10, 10, "poppy"), (8, 11, "allium"), (10, 11, "oxeye_daisy")):
        put(x, 1, z, flower)
    own(9, 1, 11, "bluebells")
    put(10, 1, 9, "composter", level="3")
    return world, data


def text(value):
    raw = value.encode()
    return struct.pack(">H", len(raw)) + raw


def payload(value):
    """Returns the type number and the bytes of a value in the game's file format."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, text(value)
    if isinstance(value, dict):
        out = b""
        for key, entry in value.items():
            kind, raw = payload(entry)
            out += bytes([kind]) + text(key) + raw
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


def write_cottage(path):
    write_structure(path, *build(), (WIDTH, HEIGHT, DEPTH))
