"""The art, models, recipes and texts of the far end and the pocket realm. textures.py and resources.py call this; don't run it by itself."""
import json
import math
import random

from PIL import Image, ImageDraw

from network import AMBER, BLUE, GREEN, RED, VIOLET, gem, mixed, ramp, rgb, unlit

FAR_DEVICES = ("space_port", "starforge", "quantum_connector", "realm_console")
TERMINALS = ("nexus", "crafting", "blueprint", "machine")
SPACE_SIZES = (4, 16, 32)
REALM_SIZES = (17, 33, 65)
# Main colour and line colour of the seven walls of a realm. FarScreen shows the same.
WALLS = ("f4f6f9 dfe5ee", "c1cad8 a9b4c6", "7cc0f4 62a6dc", "ac8cec 9474d4", "86dc9c 6cc284", "f0c05c d8a644", "6c7a90 58657a")
# How many blocks are in the ring of a starforge, with the forge.
RING = sum(round(math.hypot(x, z)) == 7 for x in range(-7, 8) for z in range(-7, 8))


def textures(t):
    steel = t.STEEL

    def front(name, seed, draw, suffix="_front"):
        img = t.plate(seed)
        draw(img)
        t.save(img, f"block/{name}{suffix}_on")
        t.save(unlit(img), f"block/{name}{suffix}")

    def swirl(img, colors, x0, y0, x1, y1, turn=0.0):
        mx, my = (x0 + x1) / 2, (y0 + y1) / 2
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                r = math.hypot(x - mx, y - my)
                if r <= (x1 - x0) / 2 + 0.3:
                    img.putpixel((x, y), colors[3] if r < 1 else colors[int(r * 1.1 + math.atan2(y - my, x - mx) * 1.6 + turn) % 3])

    def wormhole(img):
        t.inset(img, 2, 2, 13, 13, 7)
        swirl(img, BLUE, 3, 3, 12, 12)

    front("wormhole_link", 51, wormhole)

    def port(img):
        d = t.inset(img, 2, 2, 13, 13)
        d.rectangle((4, 4, 11, 11), outline=VIOLET[1])
        gem(d, VIOLET, 6, 6, 4)
        for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
            d.point((x, y), VIOLET[3])

    front("space_port", 52, port)

    def anchor(img):
        d = t.inset(img, 2, 2, 13, 13)
        for a in range(3):
            for b in range(3):
                x, y = 3 + a * 3 + a // 2, 3 + b * 3 + b // 2
                color = GREEN[3] if a == b == 1 else GREEN[1 + (a + b) % 2]
                d.rectangle((x, y, x + 2, y + 2), color, GREEN[0] if a != 1 or b != 1 else GREEN[2])

    front("chunk_anchor", 53, anchor, "")

    def gate(img):
        d = t.inset(img, 4, 4, 11, 11, 7)
        gem(d, VIOLET, 5, 5, 6)
        for line in ((7, 1, 8, 1), (7, 14, 8, 14), (1, 7, 1, 8), (14, 7, 14, 8)):
            d.line(line, VIOLET[2])

    front("quantum_gate", 54, gate, "")

    def pylon():
        img = t.plate(55)
        d = t.inset(img, 3, 3, 12, 12)
        gem(d, VIOLET, 5, 5, 6)
        d.rectangle((3, 3, 12, 12), outline=VIOLET[1])
        for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
            d.point((x, y), VIOLET[3])
        return img

    t.save(pylon(), "block/space_pylon")

    # ---- the surface of an open gate, one picture under the other
    frames = 8
    sheet = Image.new("RGBA", (16, 16 * frames))
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                a = 2 * math.pi
                v = math.sin(a * (x / 16 + f / frames)) + math.sin(a * (y / 16 - f / frames)) + math.sin(a * ((x + y) / 16 + 2 * f / frames))
                color = VIOLET[0] if v < -1 else VIOLET[1] if v < 0.6 else VIOLET[2] if v < 1.8 else VIOLET[3]
                sheet.putpixel((x, y + 16 * f), color[:3] + (190 if v < 1.8 else 225,))
    t.save(sheet, "block/gate_surface")
    (t.OUT / "textures/block/gate_surface.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3, "interpolate": True}}) + "\n")

    def star_ring():
        img = t.plate(56)
        d = t.inset(img, 0, 5, 15, 10, 7)
        d.rectangle((0, 6, 15, 9), AMBER[0])
        d.line((0, 7, 15, 7), AMBER[2])
        d.line((0, 8, 15, 8), AMBER[1])
        for x in (3, 11):
            d.rectangle((x, 4, x + 1, 11), steel[2], steel[3])
        return img

    t.save(star_ring(), "block/star_ring")

    def forge(img):
        t.inset(img, 2, 2, 13, 13, 7)
        for y in range(3, 13):
            for x in range(3, 13):
                r = math.hypot(x - 7.5, y - 7.5)
                color = rgb("fff4cc") if r < 1.6 else AMBER[2] if r < 2.8 else rgb("f08828") if r < 3.7 else None
                if color:
                    img.putpixel((x, y), color)
                elif 4.4 < r < 5.4:
                    img.putpixel((x, y), steel[3])

    front("starforge", 57, forge)

    def connector(img):
        d = t.inset(img, 2, 2, 13, 13, 7)
        d.ellipse((3, 3, 12, 12), outline=VIOLET[1])
        d.line((5, 3, 10, 3), VIOLET[2])
        d.polygon([(9, 4), (5, 8), (7, 8), (6, 11), (10, 7), (8, 7)], AMBER[2])
        d.line((8, 5, 6, 7), AMBER[3])

    front("quantum_connector", 58, connector)

    def console(img):
        d = t.inset(img, 2, 2, 13, 13, 7)
        d.rectangle((3, 3, 12, 12), VIOLET[0])
        d.rectangle((5, 5, 10, 10), outline=VIOLET[3])
        d.rectangle((7, 8, 8, 10), VIOLET[2])
        d.line((4, 12, 11, 12), VIOLET[1])

    img = t.plate(59)
    console(img)
    t.save(img, "block/realm_console_front")
    t.save(img, "block/realm_console_front_on")

    for k, wall in enumerate(WALLS):
        main, line = ramp(wall)
        img = Image.new("RGBA", (16, 16), main)
        d = ImageDraw.Draw(img)
        d.line((0, 15, 15, 15), line)
        d.line((15, 0, 15, 15), line)
        light = mixed(main, rgb("ffffff"), 0.5)
        d.line((0, 0, 14, 0), light)
        d.line((0, 0, 0, 14), light)
        t.save(img, f"block/realm_wall_{k}")

    pad = Image.new("RGBA", (16, 16), rgb("f4f6f9"))
    swirl(pad, VIOLET, 2, 2, 13, 13)
    ImageDraw.Draw(pad).rectangle((0, 0, 15, 15), outline=steel[3])
    t.save(pad, "block/return_pad")

    bulb = Image.new("RGBA", (16, 16), BLUE[1])
    gem(ImageDraw.Draw(bulb), BLUE, 5, 5, 6)
    t.save(bulb, "block/beacon_bulb_on")
    t.save(unlit(bulb), "block/beacon_bulb")

    star = Image.new("RGBA", (16, 16), rgb("ffd468"))
    rng = random.Random(4)
    d = ImageDraw.Draw(star)
    for _ in range(26):
        x, y = rng.randrange(16), rng.randrange(16)
        d.rectangle((x, y, x + rng.randint(0, 3), y + rng.randint(0, 1)), rgb(rng.choice(("fff4cc", "fff4cc", "f8b048", "f09030", "ffe898"))))
    t.save(star, "entity/star")

    # ---- items

    def held(screen, colors):
        """A screen with a handle and an aerial."""
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((2, 3, 12, 14), steel[2], steel[4])
        d.line((2, 3, 11, 3), steel[0])
        d.line((2, 3, 2, 13), steel[0])
        d.rectangle((4, 5, 10, 10), colors[0], steel[6])
        screen(d, colors)
        for x in (4, 6, 8, 10):
            d.point((x, 12), steel[5])
        d.line((13, 1, 13, 5), steel[4])
        d.point((13, 0), colors[3])
        return img

    def rows(d, c):
        for y in (6, 8):
            for x in range(5, 10, 2):
                d.point((x, y), c[2 + (x + y) % 2])
        d.line((5, 9, 9, 9), c[1])

    def grid(d, c):
        for y in (6, 7, 8):
            for x in (5, 7, 9):
                d.point((x, y), c[3 if y == 6 else 2])
        d.line((5, 9, 9, 9), c[1])

    def lines(d, c):
        d.line((5, 7, 9, 7), c[2])
        d.line((7, 6, 7, 9), c[2])
        d.point((7, 7), c[3])

    def entries(d, c):
        for y in (6, 8):
            d.point((5, y), c[3])
            d.line((7, y, 9, y), c[2])

    for name, draw, colors in zip(TERMINALS, (rows, grid, lines, entries), (BLUE, GREEN, AMBER, VIOLET)):
        t.save(held(draw, colors), f"item/wireless_{name}_terminal")

    receiver = t.blank()
    d = ImageDraw.Draw(receiver)
    d.polygon([(2, 3), (4, 9), (9, 12), (13, 13), (11, 8), (7, 5)], steel[2], steel[4])
    d.line((3, 4, 7, 9), steel[0])
    d.line((7, 8, 12, 3), steel[5])
    gem(d, VIOLET, 10, 1, 4)
    d.rectangle((3, 11, 6, 14), steel[3], steel[5])
    t.save(receiver, "item/wireless_receiver")

    def card(colors, draw):
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((3, 1, 12, 14), steel[1], steel[4])
        d.line((3, 1, 11, 1), steel[0])
        d.line((3, 1, 3, 13), steel[0])
        d.rectangle((5, 3, 10, 9), colors[0], steel[6])
        draw(d, colors)
        for x in (5, 7, 9):
            d.line((x, 12, x, 13), AMBER[1])
        return img

    def waves(d, c):
        d.point((7, 8), c[3])
        d.line((6, 6, 9, 6), c[2])
        d.line((6, 4, 9, 4), c[1])

    def bolt(d, c):
        d.line((9, 4, 6, 6), c[2])
        d.line((6, 6, 9, 6), c[3])
        d.line((9, 6, 6, 8), c[2])

    t.save(card(BLUE, waves), "item/wireless_booster")
    t.save(card(VIOLET, bolt), "item/connector_upgrade")

    def cube(colors, size):
        """A room in a cell, drawn as a cube."""
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((1, 2, 14, 13), steel[1], steel[4])
        d.line((1, 2, 13, 2), steel[0])
        d.line((1, 2, 1, 12), steel[0])
        d.rectangle((3, 4, 12, 11), steel[7], steel[6])
        half = {4: 1, 16: 2, 32: 3}[size]
        d.rectangle((7 - half, 7 - half + 1, 8 + half - 1, 8 + half), colors[1], colors[2])
        d.point((7 - half + 1, 8 - half + 1), colors[3])
        return img

    for size, colors in zip(SPACE_SIZES, (BLUE, GREEN, VIOLET)):
        t.save(cube(colors, size), f"item/space_cell_{size}")

    ring = t.shade_mask(lambda x, y: 3.1 < math.hypot(x - 7.5, y - 9.5) < 5.5, "gold")
    d = ImageDraw.Draw(ring)
    gem(d, VIOLET, 5, 1, 5)
    t.save(ring, "item/quantum_ring")

    for size, colors in zip(REALM_SIZES, (BLUE, VIOLET, AMBER)):
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.polygon([(7, 0), (8, 0), (15, 4), (15, 11), (8, 15), (7, 15), (0, 11), (0, 4)], rgb("dfe5ee"), steel[4])
        d.polygon([(7, 1), (8, 1), (14, 4), (8, 7), (7, 7), (1, 4)], rgb("ffffff"))
        d.line((7, 8, 7, 14), steel[3])
        d.polygon([(8, 8), (14, 5), (14, 11), (8, 14)], rgb("c1cad8"))
        gem(d, colors, 5, 5, 6)
        t.save(img, f"item/realm_expansion_{size}")

    sky = Image.new("RGBA", (16, 16), rgb("1c1a30"))
    rng = random.Random(9)
    d = ImageDraw.Draw(sky)
    for _ in range(40):
        d.point((rng.randrange(16), rng.randrange(16)), rgb(rng.choice(("242140", "2c2850", "242140", "37305f"))))
    for _ in range(4):
        d.point((rng.randrange(16), rng.randrange(16)), rgb("b9aee8"))
    t.save(sky.convert("RGB"), "gui/advancements/backgrounds/far_end")


SETTINGS = {}


def texts():
    gui = {
        "place": "At %s, %s, %s",
        "wormhole.items": "Items", "wormhole.fluid": "Fluid", "wormhole.power": "Power", "wormhole.redstone": "Redstone", "wormhole.light": "Light", "wormhole.channels": "Channels",
        "wormhole.carries": "Carries: %s", "wormhole.alone": "Not linked", "wormhole.alone.hint": "Copy one wormhole link with a settings card, and use the card on the other. Both must be on the same network",
        "wormhole.gone": "The other end is gone", "wormhole.distance": "Linked, %s blocks away", "wormhole.entrance": "Redstone and light go in here. Click to swap", "wormhole.exit": "Redstone and light come out here. Click to swap",
        "beacon.range": "Range %s blocks", "beacon.booster": "Each booster adds %s", "beacon.near": "%s is in range", "beacon.far": "%s is too far away", "beacon.nobody": "Use a wireless terminal on it", "beacon.more": "%s, and %s more",
        "gate.linked": "Linked to: %s", "gate.alone": "Not linked", "gate.alone.hint": "Put one linked singularity of a pair in here, and the other one in the second gate",
        "gate.here": "This side", "gate.there": "Other side", "gate.no_ring": "No ring", "gate.whole": "Ring complete", "gate.open": "Open", "gate.blocked": "Blocked inside",
        "gate.there.0": "Nowhere", "gate.there.1": "Not loaded", "gate.there.2": "Closed", "gate.there.3": "Open", "gate.power": "Uses %s NV/t", "gate.closed": "Closed",
        "gate.walk.on": "You can walk through: yes", "gate.walk.off": "You can walk through: no",
        "folder.room": "Room %s x %s x %s", "folder.no_room": "No room", "folder.swap": "Swap room", "folder.needs": "Takes %s NV",
        "folder.no_pylons": "Needs 8 space pylons", "folder.no_pylons.hint": "Put one in each corner of the room, at most 32 blocks apart, with the port against one of them",
        "folder.no_cell": "Needs a space cell", "folder.no_cell.hint": "Put it in the slot on the left. The room goes into it, and what was in it comes out",
        "folder.too_big": "Too big for this cell", "folder.too_big.hint": "Use a bigger space cell, or put the pylons closer together",
        "folder.no_power": "Needs %s NV", "folder.no_power.hint": "The network must have this much stored. Batteries count once they are connected by a power inlet",
        "folder.output_full": "Take out the cell", "folder.output_full.hint": "The slot on the right has to be empty",
        "folder.stuck": "Something can't move", "folder.stuck.hint": "Blocks that can't be broken, like bedrock, can't go into a cell",
        "folder.wrong_size": "Wrong size for this cell", "folder.wrong_size.hint": "A cell with a room in it only fits a place of the same size",
        "anchor.chunks": "Chunks kept running: %s", "anchor.too_many": "Too many anchors", "anchor.limit": "Each player can have %s on this server", "anchor.uses": "Uses 60 NV/t",
        "anchor.explain": "Green chunks keep running when you are away",
        "starforge.stable": "Star: stable", "starforge.too_hot": "Star: too hot", "starforge.weak": "Ring field is weak", "starforge.cooling": "Star: cool",
        "starforge.ring": "Ring: %s of %s", "starforge.ring.hint": "Click the button on the left to see where star ring blocks are missing", "starforge.show": "Show what is missing",
        "starforge.blocked": "Middle is blocked", "starforge.charging": "Charging %s%%", "starforge.singularity": "Needs singularity", "starforge.ready": "Ready to light", "starforge.dark": "Ready",
        "starforge.heat": "Heat %s of 20K", "starforge.field": "Ring field %s%%", "starforge.fuel": "Fuel", "starforge.making": "Making %s NV/t", "starforge.lasts": "Fuel for %s min", "starforge.soon": "Nearly out of fuel",
        "starforge.feed": "Feed %s", "starforge.light": "Light the star", "starforge.put_out": "Put it out",
        "realm.of": "%s's realm", "realm.size": "%1$s's realm: %2$s blocks wide", "realm.next": "Next size: %s", "realm.biggest": "It can't get any bigger", "realm.expand": "Expand", "realm.home": "Go home",
        "realm.walls": "Walls", "realm.light": "Light", "realm.guests": "May enter:", "realm.no_guests": "Nobody else may enter", "realm.name": "Player name", "realm.invite": "Invite", "realm.remove": "Click to remove %s",
        "connector.alone": "No partner", "connector.alone.hint": "Place the other one of the pair, in any dimension", "connector.linked": "Linked to: %s", "connector.asleep": "Not loaded: %s",
        "connector.entrance": "This end: power in", "connector.exit": "This end: power out", "connector.carries": "Carries %s of %s NV/t", "connector.holds": "%s NV waiting",
        "connector.sending": "Sends %s NV/t", "connector.giving": "Gives %s NV/t",
        "engraver.name": "Name", "engraver.hint": "Use the plate on a machine or animal",
    }
    lang = {"gui.bigfatmod." + k: v for k, v in gui.items()}
    lang.update({
        "item.bigfatmod.space_cell.size": "Rooms up to %s blocks long", "item.bigfatmod.space_cell.room": "Holds a room of %s x %s x %s",
        "item.bigfatmod.wireless.not_linked": "Use it on a wireless beacon", "item.bigfatmod.wireless.linked": "Beacon at %s, %s, %s",
        "item.bigfatmod.realm_expansion.size": "Makes a pocket realm %s blocks wide", "item.bigfatmod.quantum_ring.hint": "Use it to enter your realm. Sneak to choose another realm",
        "message.bigfatmod.wormhole.failed": "Both ends must be on the same network", "message.bigfatmod.wormhole.linked": "Wormhole linked",
        "message.bigfatmod.wireless.linked": "Linked to this beacon", "message.bigfatmod.wireless.not_linked": "Use it on a wireless beacon first", "message.bigfatmod.wireless.empty": "It is empty. Put it in a charger",
        "message.bigfatmod.wireless.too_far": "Too far from the beacon", "message.bigfatmod.wireless.offline": "The beacon doesn't work right now",
        "message.bigfatmod.realm.not_yours": "Only %s can change this realm", "message.bigfatmod.realm.nobody": "%s is not online", "message.bigfatmod.realm.own": "Your own realm",
        "message.bigfatmod.realm.invited": "%s lets you into their pocket realm. Sneak and use a Quantum Ring to choose it",
        "gamerule.bigfatmod.chunk_anchors": "Chunk anchors for each player", "gamerule.bigfatmod.starforge_accidents": "Starforges explode when they fail",
        "dimension.bigfatmod.pocket_realm": "Pocket Realm", "biome.bigfatmod.pocket_realm": "Pocket Realm",
    })
    return lang


def resources(r):
    M, A, D = r.M, r.A, r.D
    crystal, glass, pearl, iron, hull = M + "nexite_crystal", "minecraft:glass", M + "nexite_pearl", r.IRON, r.HULL
    quantum, memory, dense, linked = M + "quantum_chip", M + "memory_chip", M + "dense_matter", M + "linked_singularity"
    plating, cable = M + "hull_plating", "#bigfatmod:network_cables"
    turns = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}

    for suffix in ("", "_on"):
        panel = r.box((0, 0, 13), (16, 16, 16), "side", cull=True)
        panel["faces"]["north"]["texture"] = "#front"
        r.model("wormhole_link" + suffix, {"side": "machine_side", "front": f"wormhole_link_front{suffix}"}, [panel])
        r.model("wireless_beacon" + suffix, {"side": "pale_metal", "bulb": f"beacon_bulb{suffix}"}, [
            r.box((3, 0, 3), (13, 3, 13), "side", cull=True), r.box((6.5, 3, 6.5), (9.5, 10, 9.5), "side"),
            r.box((5, 10, 5), (11, 11, 11), "side"), r.box((5.5, 11, 5.5), (10.5, 16, 10.5), "bulb")])
    r.blockstate("wormhole_link", {f"facing={d},lit={lit}": r.variant("wormhole_link" + "_on" * (lit == "true"), **turn) for lit in ("false", "true") for d, turn in turns.items()})
    r.item_from_block("wormhole_link", "wormhole_link_on")
    r.block_data("wormhole_link")
    r.blockstate("wireless_beacon", {f"lit={lit}": r.variant("wireless_beacon" + "_on" * (lit == "true")) for lit in ("false", "true")})
    r.item_from_block("wireless_beacon", "wireless_beacon_on")
    r.block_data("wireless_beacon")
    for name in ("chunk_anchor", "quantum_gate"):
        for suffix in ("", "_on"):
            r.write(A / f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}block/{name}{suffix}"}})
        r.blockstate(name, {f"lit={lit}": r.variant(name + "_on" * (lit == "true")) for lit in ("false", "true")})
        r.item_from_block(name, name + "_on")
        r.block_data(name)
    for name in FAR_DEVICES:
        r.device(name)
    r.block_data("space_port", "Space Folder Port")
    r.block_data("quantum_connector", keeps=M + "link")
    for name in ("space_pylon", "star_ring"):
        r.cube(name)

    surface = r.box((0, 0, 7), (16, 16, 9), "all", skip=("up", "down", "east", "west"))
    r.model("gate_surface", {"all": "gate_surface"}, [surface])
    r.blockstate("gate_surface", {"axis=x": r.variant("gate_surface"), "axis=z": r.variant("gate_surface", y=90)})
    r.LANG["block.bigfatmod.gate_surface"] = "Quantum Gate"
    for k in range(len(WALLS)):
        r.write(A / f"models/block/realm_wall_{k}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}block/realm_wall_{k}"}})
    r.blockstate("realm_wall", {f"color={k}": r.variant(f"realm_wall_{k}") for k in range(len(WALLS))})
    r.write(A / "models/block/return_pad.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": M + "block/return_pad", "bottom": M + "block/realm_wall_0", "side": M + "block/realm_wall_0"}})
    r.blockstate("return_pad", {"": r.variant("return_pad")})
    r.LANG.update({"block.bigfatmod.realm_wall": "Realm Wall", "block.bigfatmod.return_pad": "Return Pad"})
    for name in ("realm_console", "realm_wall", "return_pad"):
        # Nothing breaks these, so they have no loot and no item.
        (D / f"loot_table/blocks/{name}.json").unlink(missing_ok=True)
    (A / "items/realm_console.json").unlink(missing_ok=True)
    r.TAGS["data/minecraft/tags/block/mineable/pickaxe.json"].remove(M + "realm_console")
    unbreakable = [M + n for n in ("realm_console", "realm_wall", "return_pad")]
    for kind in ("wither_immune", "dragon_immune"):
        r.tag(f"block/{kind}", *unbreakable, ns="minecraft")

    # ---- the realm
    r.write(D / "worldgen/biome/pocket_realm.json", {
        "attributes": {"minecraft:visual/sky_color": "#dfe5ee", "minecraft:visual/fog_color": "#dfe5ee"}, "carvers": [], "downfall": 0.5, "effects": {"water_color": "#3f76e4"}, "features": [],
        "has_precipitation": False, "temperature": 0.5})
    r.write(D / "dimension_type/pocket_realm.json", {
        "ambient_light": 0.1, "coordinate_scale": 1.0, "has_ceiling": False, "has_ender_dragon_fight": False, "has_fixed_time": True, "has_skylight": False, "height": 256, "logical_height": 256,
        "infiniburn": "#minecraft:infiniburn_overworld", "min_y": 0, "monster_spawn_block_light_limit": 0, "monster_spawn_light_level": 0, "skybox": "none"})
    r.write(D / "dimension/pocket_realm.json", {"type": M + "pocket_realm", "generator": {"type": "minecraft:flat", "settings": {
        "biome": M + "pocket_realm", "features": False, "lakes": False, "layers": [], "structure_overrides": []}}})

    # ---- items and recipes
    r.shaped("wormhole_link", ["III", " Q ", " N "], {"I": iron, "Q": quantum, "N": crystal}, quantum, 2)
    for name in ("wireless_receiver", "wireless_booster", "connector_upgrade", "quantum_ring"):
        r.flat_item(name)
    r.shapeless("wireless_receiver", [pearl, M + "receiver_core", iron], pearl)
    r.shaped("wireless_booster", ["DND", "III"], {"D": "#c:dusts/novium", "N": crystal, "I": iron}, M + "wireless_receiver", 2)
    r.shapeless("wireless_beacon", [M + "wireless_receiver", memory, cable], M + "wireless_receiver")
    for name in TERMINALS:
        r.flat_item(f"wireless_{name}_terminal")
        r.shapeless(f"wireless_{name}_terminal", [f"{M}{name}_terminal", M + "wireless_receiver", M + "small_battery"], M + "wireless_receiver")
    r.shaped("space_port", ["QPQ", " D "], {"Q": quantum, "P": pearl, "D": M + "drive_bay"}, M + "drive_bay")
    r.shaped("space_pylon", ["GNG", "NPN", "GNG"], {"G": glass, "N": crystal, "P": pearl}, pearl, 4)
    small = None
    for size in SPACE_SIZES:
        r.flat_item(f"space_cell_{size}", f"{size}-Block Space Cell")
        if small:
            r.shaped(f"space_cell_{size}", [" C ", "CQC", " C "], {"C": small, "Q": quantum}, small)
        else:
            r.shaped(f"space_cell_{size}", [" P ", "PSP", " Q "], {"P": pearl, "S": M + "cell_shell", "Q": quantum}, pearl)
        small = f"{M}space_cell_{size}"
    r.shapeless("chunk_anchor", [hull, M + "space_pylon", quantum], M + "space_pylon")
    r.shaped("quantum_gate", ["HNH", "NQN", "HNH"], {"H": plating, "N": crystal, "Q": quantum}, quantum, 4)
    r.shaped("quantum_ring", ["GPG", "QLQ", "G G"], {"G": "#c:ingots/gold", "P": pearl, "Q": quantum, "L": linked}, linked)
    last = M + "space_pylon"
    for size in REALM_SIZES:
        r.flat_item(f"realm_expansion_{size}", f"{size}-Block Realm Expansion")
        r.shaped(f"realm_expansion_{size}", ["DED", "EQE", "DED"], {"D": dense, "E": last, "Q": quantum}, M + "quantum_ring")
        last = f"{M}realm_expansion_{size}"
    r.shaped("quantum_connector", ["NLN", "QSQ", "NLN"], {"N": "minecraft:netherite_ingot", "L": linked, "Q": quantum, "S": M + "singularity"}, linked, 2)
    r.shaped("connector_upgrade", ["D D", " Q ", "D D"], {"D": dense, "Q": quantum}, M + "quantum_connector")
    r.shaped("star_ring", ["HSH", "SDS", "HSH"], {"H": plating, "S": "#c:plates/steel", "D": dense}, dense, 4)
    r.shaped("starforge", ["QPQ", "RHR", "QGQ"], {"Q": quantum, "P": pearl, "R": M + "star_ring", "H": hull, "G": M + "resonance_generator"}, M + "star_ring")

    # ---- tags
    machines = [M + n for n in ("wormhole_link", "wireless_beacon", "space_port", "chunk_anchor", "quantum_gate", "quantum_connector", "starforge")]
    parts = [M + n for n in ("wireless_receiver", "wireless_booster", "connector_upgrade", *(f"realm_expansion_{s}" for s in REALM_SIZES))]
    tools = [M + n for n in (*(f"wireless_{n}_terminal" for n in TERMINALS), *(f"space_cell_{s}" for s in SPACE_SIZES))]
    r.tag("item/category/machine", *machines, ns="bigfatmod")
    r.tag("item/category/material", *parts, ns="bigfatmod")
    r.tag("item/category/tool", *tools, ns="bigfatmod")
    r.tag("item/category/artifact", M + "quantum_ring", ns="bigfatmod")
    r.tag("item/trinket/ring", M + "quantum_ring", ns="bigfatmod")
    r.tag("item/tier/rare", *machines, *parts, *tools, M + "space_pylon", M + "star_ring", ns="bigfatmod")
    r.tag("item/tier/epic", M + "quantum_ring", ns="bigfatmod")

    r.LANG.update(texts())
    progression(r)


def progression(r):
    r.step("wireless_terminal", "crafting_terminal", "Cut the Cord", "Use a wireless terminal near a wireless beacon", "Boosters in the beacon add 8 blocks each", tab="network", icon="wireless_crafting_terminal", trigger="done")
    r.tab("far_end", "The Far End", "Wormholes, pocket realms and a star of your own", "quantum_ring")
    far = lambda *args, **more: r.step(*args, tab="far_end", **more)
    far("wormhole_link", "root", "Tunnel Vision", "Craft 3 iron, a quantum chip and a nexite crystal", "One tunnel carries 32 channels through one block")
    far("chunk_anchor", "wormhole_link", "Stay Put", "Place a chunk anchor", "Your base keeps working while you explore")
    far("space_folder", "wormhole_link", "Fold Space", "Swap a room into a space cell", "Anything inside goes too, and that includes you", icon="space_port", trigger="done")
    far("quantum_gate", "wormhole_link", "Mind the Gap", "Link two quantum gates", "The network crosses dimensions. Keep power on both sides", trigger="done")
    far("quantum_ring", "wormhole_link", "One Ring", "Use a Quantum Ring to enter your realm", "Use it again to go back to where you stood", frame="goal", trigger="done")
    far("realm_guest", "quantum_ring", "Room for One", "Invite a friend at the realm console", "You can change the walls and the light there", icon="wireless_receiver", trigger="done")
    far("bigger_realm", "quantum_ring", "Bigger on the Inside", "Grow your realm to 33 blocks wide", "That is enough space for a Starforge", icon="realm_expansion_33", trigger="done")
    far("quantum_connector", "quantum_ring", "Power to Go", "Take power out of a Quantum Connector", "Pick it up and place it anywhere. It stays linked", trigger="done")
    far("starforge", "quantum_gate", "A Star Is Born", "Light the star in a Starforge", "Watch the ring field. Below 20% it shuts down", frame="goal", trigger="done")
    far("realm_star", "bigger_realm", "Sun in a Box", "Run a Starforge inside your own realm", "With connectors, its power is always with you", icon="star_ring", frame="challenge", trigger="done")
