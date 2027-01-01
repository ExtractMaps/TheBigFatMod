"""The art, models, recipes and texts of everything that moves items, and of autocrafting. textures.py and resources.py call this; don't run it by itself."""
from PIL import Image, ImageDraw

from network import AMBER, BLUE, GREEN, RED, SIZES, VIOLET, gem, ramp, rgb, unlit

CARDS = {
    "redstone": "Redstone Card", "filter_size": "List Card", "speed": "Speed Card", "power": "Power Card", "match_any": "Any Damage Card",
    "invert": "Invert Card", "crafting": "Crafting Card", "even_split": "Even Split Card", "overflow": "Overflow Card",
}
ARMS = ("importer", "exporter", "storage_link")
FLAT = ("interface_panel", "breaker_panel", "placer_panel")
SCREENS = ("blueprint_terminal", "machine_terminal")
MAINFRAME = ("mainframe_unit", *(f"mainframe_memory_{size}k" for size in SIZES), "mainframe_processor", "mainframe_monitor")
COPPER = ramp("7d3a20 c0653c e39a6c ffd9b8")


def textures(t):
    steel = t.STEEL

    def front(name, seed, draw):
        img = t.plate(seed)
        draw(img)
        t.save(img, f"block/{name}_front_on")
        t.save(unlit(img), f"block/{name}_front")

    # ---- arms. The middle of the front is what shows on the smaller ones.

    def mouth(colors, inwards):
        def paint(img):
            d = t.inset(img, 5, 5, 10, 10, 7)
            for k in range(3):
                y = 9 - k if inwards else 6 + k
                d.line((7 - k, y, 8 + k, y), colors[2 if k else 3])
            d.rectangle((4, 4, 11, 11), outline=steel[2])
            d.line((4, 4, 11, 4), steel[0])
            d.line((4, 11, 11, 11), steel[4])
        return paint

    def link(img):
        d = t.inset(img, 4, 4, 11, 11)
        d.rectangle((5, 6, 10, 10), AMBER[1], AMBER[0])
        d.line((5, 7, 10, 7), AMBER[2])
        d.rectangle((7, 7, 8, 8), AMBER[3])

    front("importer", 31, mouth(VIOLET, True))
    front("exporter", 32, mouth(BLUE, False))
    front("storage_link", 33, link)
    for name, colors in (("violet", VIOLET), ("blue", BLUE), ("amber", AMBER)):
        band = Image.new("RGBA", (16, 16), colors[1])
        d = ImageDraw.Draw(band)
        for k in range(0, 16, 4):
            d.line((0, k, 15, k), colors[2])
        t.save(band, f"block/arm_band_{name}_on")
        t.save(unlit(band), f"block/arm_band_{name}")

    def grid(img):
        t.inset(img, 3, 3, 12, 12)
        d = ImageDraw.Draw(img)
        for k in range(9):
            x, y = 4 + k % 3 * 3, 4 + k // 3 * 3
            color = (BLUE, VIOLET)[k % 2]
            d.rectangle((x, y, x + 1, y + 1), color[1])
            d.point((x, y), color[3])

    def teeth(img):
        d = t.inset(img, 2, 2, 13, 13, 7)
        for k in range(3):
            for a, b in ((3 + k * 4, 3), (3 + k * 4, 10)):
                d.rectangle((a, b, a + 1, b + 2), steel[2])
                d.line((a, b, a, b + 2), steel[0])
        d.line((3, 7, 12, 7), VIOLET[2])
        d.line((3, 8, 12, 8), VIOLET[1])

    def hatch(img):
        d = t.inset(img, 2, 2, 13, 13, 7)
        d.rectangle((3, 3, 12, 12), outline=steel[3])
        d.rectangle((5, 5, 10, 10), outline=BLUE[1])
        gem(d, BLUE, 6, 6, 4)

    front("interface", 34, grid)
    front("interface_panel", 34, grid)
    front("breaker_panel", 35, teeth)
    front("placer_panel", 36, hatch)

    def level(img):
        d = t.inset(img, 4, 4, 11, 11)
        for k, color in enumerate((GREEN, AMBER, RED)):
            d.rectangle((5 + k * 2, 9 - k * 2, 5 + k * 2, 10), color[2])

    front("level_sensor", 37, level)
    for name, color in (("sensor_lamp", ramp("3c1210 5a1a16 74302a 8c4a42")), ("sensor_lamp_on", ramp("b01818 ff3b2a ff7a6a ffd0c8"))):
        lamp = Image.new("RGBA", (16, 16), color[1])
        d = ImageDraw.Draw(lamp)
        d.rectangle((6, 6, 9, 9), color[2])
        d.point((7, 7), color[3])
        t.save(lamp, f"block/{name}")

    # ---- autocrafting

    def dispatcher(img):
        d = t.inset(img, 2, 2, 13, 13)
        for k in range(9):
            x, y = 3 + k % 3 * 3 + k % 3 // 2, 3 + k // 3 * 3 + k // 3 // 2
            d.rectangle((x, y, x + 2, y + 2), BLUE[0])
            d.line((x, y, x + 2, y), BLUE[2])
            d.point((x + 1, y + 1), BLUE[3] if k % 2 == 0 else BLUE[2])

    front("dispatcher", 38, dispatcher)

    def screen(colors, draw):
        def paint(img):
            d = t.inset(img, 2, 2, 13, 13, 7)
            d.rectangle((3, 3, 12, 12), colors[0])
            draw(d)
        return paint

    def lines(d):
        for k in range(4, 12, 2):
            d.line((4, k, 11, k), BLUE[1])
            d.line((k, 4, k, 11), BLUE[1])
        d.rectangle((6, 6, 9, 9), BLUE[2], BLUE[3])

    def rows(d):
        for y in (4, 7, 10):
            d.rectangle((4, y, 5, y + 1), VIOLET[3])
            for x in (7, 9, 11):
                d.rectangle((x, y, x, y + 1), VIOLET[2])

    front("blueprint_terminal", 9, screen(BLUE, lines))
    front("machine_terminal", 9, screen(VIOLET, rows))

    emitter = t.plate(39)
    d = t.inset(emitter, 4, 4, 11, 11)
    d.rectangle((6, 6, 9, 9), BLUE[1], BLUE[0])
    d.line((6, 6, 9, 6), BLUE[3])
    for line in ((7, 2, 8, 2), (7, 13, 8, 13), (2, 7, 2, 8), (13, 7, 13, 8)):
        d.line(line, BLUE[2])
    t.save(emitter, "block/fabricator_emitter_on")
    t.save(unlit(emitter), "block/fabricator_emitter")

    # ---- the mainframe. Alone each block has an edge. In a finished one, NetworkModels draws the edge around the whole.

    def skin(img, draw):
        """The same block without its edge."""
        inner = Image.new("RGBA", (16, 16), steel[1])
        d = ImageDraw.Draw(inner)
        for y in (3, 9, 13):
            d.line((0, y, 15, y), steel[2])
        draw(inner)
        return inner

    def unit(img):
        d = ImageDraw.Draw(img)
        for y in (4, 7, 10):
            d.line((4, y, 11, y), steel[5])
            d.line((4, y + 1, 11, y + 1), steel[0])

    def memory(colors, count):
        def paint(img):
            d = t.inset(img, 2, 2, 13, 13)
            for k in range(9):
                x, y = 3 + k % 3 * 3 + k % 3 // 2, 3 + k // 3 * 3 + k // 3 // 2
                if k in {1: (4,), 2: (3, 5), 3: (1, 3, 5), 4: (0, 2, 6, 8), 5: (0, 2, 4, 6, 8)}[count]:
                    gem(d, colors, x, y, 3)
                else:
                    d.rectangle((x, y, x + 2, y + 2), steel[5], steel[7])
        return paint

    def processor(img):
        d = t.inset(img, 2, 2, 13, 13)
        for k in (4, 7, 8, 11):
            for pin in ((k, 3, k, 4), (k, 11, k, 12), (3, k, 4, k), (11, k, 12, k)):
                d.line(pin, AMBER[2])
        d.rectangle((5, 5, 10, 10), steel[3], steel[1])
        gem(d, AMBER, 6, 6, 4)

    def monitor(img):
        d = t.inset(img, 1, 1, 14, 14, 7)
        d.rectangle((2, 2, 13, 13), rgb("16202c"), rgb("24344a"))

    looks = [("mainframe_unit", unit), *((f"mainframe_memory_{size}k", memory(ramp(codes), i + 1)) for i, (size, codes) in enumerate(SIZES.items())), ("mainframe_processor", processor), ("mainframe_monitor", monitor)]
    for i, (name, draw) in enumerate(looks):
        img = t.plate(40 + i)
        draw(img)
        t.save(img, f"block/{name}_on")
        t.save(unlit(img), f"block/{name}")
        joined = skin(img, draw)
        t.save(joined, f"block/{name}_joined_on")
        t.save(unlit(joined), f"block/{name}_joined")
    edge = Image.new("RGBA", (16, 16), steel[3])
    d = ImageDraw.Draw(edge)
    d.rectangle((0, 0, 15, 15), outline=steel[4])
    d.line((0, 0, 14, 0), steel[2])
    d.line((0, 0, 0, 14), steel[2])
    t.save(edge, "block/mainframe_edge")

    # ---- items

    paper = t.blank()
    d = ImageDraw.Draw(paper)
    d.rectangle((2, 1, 13, 14), steel[1], steel[4])
    d.line((3, 2, 12, 2), steel[0])
    d.rectangle((4, 4, 11, 12), BLUE[1], BLUE[0])
    for k in (6, 9):
        d.line((k, 5, k, 11), BLUE[2])
    for k in (7, 9):
        d.line((5, k, 10, k), BLUE[2])
    d.line((5, 5, 7, 5), BLUE[3])
    d.point((12, 13), AMBER[2])
    t.save(paper, "item/blueprint")

    def card(colors, sign=()):
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.polygon([(2, 2), (10, 2), (13, 5), (13, 13), (2, 13)], steel[1], steel[5])
        d.line((3, 3, 9, 3), steel[0])
        d.line((3, 3, 3, 12), steel[0])
        d.line((4, 12, 12, 12), steel[3])
        for x in (4, 6, 8, 10):
            d.line((x, 14, x, 14), COPPER[2])
            d.point((x, 13), COPPER[1])
        t.inset(img, 4, 5, 11, 11, 7)
        for y, row in enumerate(sign):
            for x, letter in enumerate(row):
                if letter != ".":
                    d.point((5 + x, 6 + y), colors[{"o": 1, "x": 2, "#": 3}[letter]])
        return img

    signs = {
        "redstone": (RED, ("..##..", "..xx..", "..oo..", "..oo..", "..oo..")),
        "filter_size": (BLUE, ("xxxxxx", "......", "xxxxxx", "......", "######")),
        "speed": (GREEN, ("x..x..", ".x..x.", "..#..#", ".x..x.", "x..x..")),
        "power": (AMBER, ("...xx.", "..xx..", ".####.", "..xx..", ".xx...")),
        "match_any": (VIOLET, ("..#...", "x.#.x.", ".xxx..", "x.#.x.", "..#...")),
        "invert": (RED, ("x....x", ".x..x.", "..##..", ".x..x.", "x....x")),
        "crafting": (COPPER, ("xx.xx.", "xx.xx.", "......", "xx.##.", "xx.##.")),
        "even_split": (BLUE, ("x.x.x.", "x.x.x.", "#.#.#.", "x.x.x.", "x.x.x.")),
        "overflow": (AMBER, ("x....x", "x.##.x", "x.##.x", "xooo.x", "xxxxxx")),
    }
    t.save(card(BLUE), "item/blank_card")
    for name, (colors, sign) in signs.items():
        t.save(card(colors, sign), f"item/{name}_card")
    t.save(card(GREEN, ("xxxxxx", ".xxxx.", "..##..", "..##..", "..#...")), "item/terminal_filter_card")
    t.save(card(VIOLET, ("xxxx..", "x..x..", "x.####", "xx#..#", "..####")), "item/settings_card")


def texts():
    gui = {
        "priority.title": "Priority", "amount": "How many?", "amount.order": "How many should be made?", "amount.next": "Next", "amount.wrong": "From %s to %s",
        "blueprint.crafting": "Crafting recipe", "blueprint.machine": "Machine recipe", "blueprint.smithing": "Smithing recipe", "blueprint.stonecutting": "Stonecutting recipe",
        "blueprint.tab.crafting": "Craft", "blueprint.tab.machine": "Machine", "blueprint.tab.smithing": "Smith", "blueprint.tab.stonecutting": "Cut",
        "blueprint.crafting.hint": "For a crafting table recipe. Fabricators make it", "blueprint.machine.hint": "For a machine beside a dispatcher. Put in what goes in and what comes out, and middle-click for the amount",
        "blueprint.smithing.hint": "For a smithing table recipe. Fabricators make it", "blueprint.stonecutting.hint": "For a stonecutter recipe. Fabricators make it",
        "blueprint.write": "Write", "blueprint.clear": "Clear the recipe", "blueprint.next": "Next result",
        "jobs": "Crafting jobs", "jobs.free": "Waiting for work", "jobs.size": "%sk memory, processors: %s", "jobs.starting": "Working out how long", "jobs.seconds": "About %s s left", "jobs.minutes": "About %s min left",
        "plan": "Crafting plan: %s %s", "plan.start": "Start", "plan.again": "Check again", "plan.size": "Crafts: %s. Needs memory for %s items",
        "plan.ready": "Everything is there", "plan.started": "Started", "plan.missing": "Some things are missing", "plan.too_long": "Too many steps. Order fewer",
        "plan.no_mainframe": "There is no mainframe in this network", "plan.too_little_memory": "No mainframe has enough memory", "plan.busy": "Every mainframe is busy",
        "plan.node.missing": "%s missing", "plan.node.crafted": "make %s", "plan.node.stored": "in stock",
        "plan.tip.stored": "From the network: %s", "plan.tip.crafted": "Will be made: %s", "plan.tip.missing": "Missing: %s", "plan.tip.fold": "Click to fold", "plan.tip.unfold": "Click to unfold",
        "terminal.craft": "+", "terminal.order": "Middle-click to order more", "terminal.order.first": "Click to order", "terminal.settings": "Terminal settings", "terminal.shows.craftable": "Showing what can be ordered",
        "mainframe": "Mainframe", "mainframe.memory": "%sk memory", "mainframe.processors": "Processors: %s", "mainframe.use": "Takes jobs of", "mainframe.use.both": "Everyone", "mainframe.use.players": "Players",
        "mainframe.use.automation": "Crafting cards", "mainframe.free": "Waiting for work", "mainframe.making": "Making %s %s", "mainframe.steps": "%s of %s, %s", "mainframe.cancel": "Cancel job",
        "machine_terminal.nothing": "No dispatchers in this network", "machine_terminal.not_found": "Nothing found", "machine_terminal.count": "%s ×%s",
        "dispatcher.list": "Blueprints", "dispatcher.alone": "No machine beside it", "dispatcher.feeds": "Feeds: %s",
        "dispatcher.for_room": "Waits for empty inputs", "dispatcher.until_done": "Waits for the results", "dispatcher.never": "Sends right away",
        "dispatcher.for_room.hint": "Sends the next ingredients when a machine has used up the last ones",
        "dispatcher.until_done.hint": "Sends the next ingredients when the results of the last ones are back. Good for machines that make several things",
        "dispatcher.never.hint": "Sends ingredients as long as they fit",
        "logistics.needs_redstone_card": "Always works. Put in a redstone card to change that",
        "logistics.watches_items": "Watching items. Click to watch stored power", "logistics.watches_power": "Watching stored power. Click to watch items",
        "logistics.limit": "Amount to watch for", "logistics.stored_now": "Stored: %s", "logistics.stored_power": "Power: %s NV", "logistics.signal_on": "Gives a signal", "logistics.signal_off": "No signal",
        "logistics.keeps_making": "Keeps this amount in stock",
        "logistics.speed": "Items a second: %s", "logistics.linked": "Items in it: %s",
        "logistics.importer.empty": "Takes everything", "logistics.importer.only": "Takes only these", "logistics.importer.except": "Takes everything but these",
        "logistics.exporter.empty": "List what to send out", "logistics.exporter.only": "Sends out these", "logistics.exporter.except": "Sends out these",
        "logistics.storage_link.empty": "Stores everything", "logistics.storage_link.only": "Stores only these", "logistics.storage_link.except": "Stores everything but these",
        "logistics.breaker.empty": "Breaks everything", "logistics.breaker.only": "Breaks only these", "logistics.breaker.except": "Breaks everything but these",
        "logistics.placer.empty": "List what to place", "logistics.placer.only": "Places these", "logistics.placer.except": "Places these",
        "logistics.interface.list": "Keep these in stock here",
        "logistics.storage_link.option.0": "Stores and takes", "logistics.storage_link.option.1": "Only takes out", "logistics.storage_link.option.2": "Only stores",
        "logistics.placer.option.0": "Place as blocks", "logistics.placer.option.1": "Drop as items",
        "logistics.level_sensor.option.0": "At least", "logistics.level_sensor.option.1": "Less than",
    }
    cards = {
        "redstone": "Lets a redstone signal switch it on and off", "filter_size": "Nine more places in the list", "speed": "Works faster, and uses more power", "power": "Uses less power",
        "match_any": "Ignores damage, enchantments and names", "invert": "The list says what to leave alone", "crafting": "Orders what is not in stock",
        "even_split": "Every kind gets the same room in a cell", "overflow": "Deletes what no longer fits",
    }
    return {
        **{"gui.bigfatmod." + key: text for key, text in gui.items()},
        **{"item.bigfatmod.card." + key: text for key, text in cards.items()},
        "item.bigfatmod.blueprint.of": "Blueprint: %s", "item.bigfatmod.blueprint.blank": "Write on it in a blueprint terminal", "item.bigfatmod.blueprint.needs": "Needs:",
        "item.bigfatmod.settings_card.empty": "Sneak and use it on a device to copy its settings", "item.bigfatmod.settings_card.from": "Settings of: %s",
        "message.bigfatmod.job_done": "Crafting done: %s %s", "message.bigfatmod.mainframe.unfinished": "A mainframe has to be a solid box with memory in it, and no gaps",
        "message.bigfatmod.settings_card.nothing": "This has no settings to copy", "message.bigfatmod.settings_card.copied": "Settings copied", "message.bigfatmod.settings_card.empty": "The card is empty. Sneak and use it to copy",
        "message.bigfatmod.settings_card.other": "These settings are for: %s", "message.bigfatmod.settings_card.pasted": "Settings pasted",
        "message.bigfatmod.switch_cable.with_signal": "Connects with a redstone signal", "message.bigfatmod.switch_cable.without_signal": "Connects without a redstone signal",
    }


SETTINGS = {
    "pin_orders": ("Pin what I ordered", "What you ordered stays at the top of the list until you take it"),
    "close_after_order": ("Close after ordering", "The terminal closes when a crafting job starts"),
}


def resources(r):
    M, A = r.M, r.A
    crystal, glass, chip = M + "nexite_crystal", "minecraft:glass", {k: f"{M}{k}_chip" for k in ("signal", "memory", "quantum")}
    send, take, iron, table, cable = M + "sender_core", M + "receiver_core", r.IRON, "minecraft:crafting_table", "#bigfatmod:network_cables"
    turns = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}

    def facing(name, **also):
        """One model when it works and one when it doesn't."""
        r.blockstate(name, {f"facing={d},lit={lit}": r.variant(name + "_on" * (lit == "true"), **turn) for lit in ("false", "true") for d, turn in turns.items()})
        r.item_from_block(name, name + "_on")
        r.block_data(name, **also)

    # ---- arms, made facing north
    for name, color in zip(ARMS, ("violet", "blue", "amber")):
        for suffix in ("", "_on"):
            wide = name == "storage_link"
            low, high = (2, 14) if wide else (4, 12)
            head = r.box((low, low, 0), (high, high, 3 if wide else 4), "side", cull=True)
            head["faces"]["north"]["texture"] = "#front"
            r.model(name + suffix, {"side": "pale_metal", "front": f"{name}_front{suffix}", "band": f"arm_band_{color}{suffix}"}, [
                head, r.box((5, 5, 3 if wide else 4), (11, 11, 13), "side"), r.box((4.5, 4.5, 7), (11.5, 11.5, 9), "band"), r.box((4, 4, 13), (12, 12, 16), "side", cull=True)])
        facing(name)
    for name in (*FLAT, *SCREENS):
        for suffix in ("", "_on"):
            panel = r.box((0, 0, 13), (16, 16, 16), "side", cull=True)
            panel["faces"]["north"]["texture"] = "#front"
            r.model(name + suffix, {"side": "machine_side", "front": f"{name}_front{suffix}"}, [panel])
        facing(name, **({"keeps": "minecraft:enchantments"} if name == "breaker_panel" else {}))
    for lit in ("", "_on"):
        for lamp in ("", "_powered"):
            tip = r.box((6.5, 6.5, 6), (9.5, 9.5, 9), "lamp")
            r.model("level_sensor" + lit + lamp, {"side": "pale_metal", "front": f"level_sensor_front{lit}", "lamp": "sensor_lamp" + "_on" * bool(lamp)}, [
                r.box((6, 6, 9), (10, 10, 13), "side"), r.box((5, 5, 13), (11, 11, 16), "side", cull=True), tip])
    r.blockstate("level_sensor", {
        f"facing={d},lit={lit},powered={on}": r.variant("level_sensor" + "_on" * (lit == "true") + "_powered" * (on == "true"), **turn)
        for lit in ("false", "true") for on in ("false", "true") for d, turn in turns.items()})
    r.item_from_block("level_sensor", "level_sensor_on_powered")
    r.block_data("level_sensor")

    for name in ("interface", "dispatcher"):
        r.device(name)

    # ---- the fabricator: a glass box, so that the item inside can be seen
    for suffix in ("", "_on"):
        posts = [r.box((x, 3, z), (x + 2, 14, z + 2), "frame") for x in (0, 14) for z in (0, 14)]
        rails = [r.box((0, 14, z), (16, 16, z + 2), "frame", cull=True) for z in (0, 14)] + [r.box((x, 14, 2), (x + 2, 16, 14), "frame", cull=True) for x in (0, 14)]
        base = r.box((0, 0, 0), (16, 3, 16), "side", cull=True)
        base["faces"]["up"]["texture"] = "#emitter"
        panes = [
            r.box(a, b, "glass", skip=[d for d in r.DIRS if d not in sides])
            for a, b, sides in (((2, 3, 1), (14, 14, 1), ("north", "south")), ((2, 3, 15), (14, 14, 15), ("north", "south")), ((1, 3, 2), (1, 14, 14), ("west", "east")), ((15, 3, 2), (15, 14, 14), ("west", "east")), ((2, 15, 2), (14, 15, 14), ("up", "down")))]
        r.model("fabricator" + suffix, {"side": "machine_side", "frame": "pale_metal", "glass": "tank_glass", "emitter": f"fabricator_emitter{suffix}"}, [base, *posts, *rails, *panes])
    r.blockstate("fabricator", {f"lit={lit}": r.variant("fabricator" + "_on" * (lit == "true")) for lit in ("false", "true")})
    r.item_from_block("fabricator", "fabricator_on")
    r.block_data("fabricator")

    # ---- the mainframe
    for name in MAINFRAME:
        for suffix in ("", "_on", "_joined", "_joined_on"):
            if name == "mainframe_monitor":
                plain = f"{M}block/mainframe_unit{suffix}" if "joined" in suffix else M + "block/machine_side"
                r.write(A / f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/orientable", "textures": {"front": f"{M}block/{name}{suffix}", "side": plain, "top": plain}})
            else:
                r.write(A / f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}block/{name}{suffix}"}})
        r.blockstate(name, {
            f"{k},formed={formed},lit={lit}": v for formed in ("false", "true") for lit in ("false", "true")
            for k, v in r.horizontal_variants(name + "_joined" * (formed == "true") + "_on" * (lit == "true")).items()})
        r.item_from_block(name, name + "_on")
        r.block_data(name, f"{name.split('_')[-1]} Mainframe Memory" if "memory" in name else None)

    # ---- recipes
    r.shaped("importer", [" T ", "IPI"], {"T": take, "P": "minecraft:sticky_piston", "I": iron}, take)
    r.shaped("exporter", [" S ", "IPI"], {"S": send, "P": "minecraft:piston", "I": iron}, send)
    r.shapeless("storage_link", [M + "importer", M + "exporter", "#c:chests/wooden"], M + "importer")
    r.shaped("interface", ["GSG", " H ", " T "], {"G": glass, "S": send, "T": take, "H": r.HULL}, r.HULL)
    r.shapeless("interface_panel", [M + "interface"], M + "interface")
    r.recipe("interface_from_panel", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [M + "interface_panel"], "result": r.result("interface")}, M + "interface_panel")
    for name, core in (("breaker_panel", take), ("placer_panel", send)):
        r.shaped(name, ["NNN", "ICI"], {"N": crystal, "I": iron, "C": core}, core)
    r.shapeless("level_sensor", ["minecraft:redstone_torch", chip["memory"]], chip["memory"])
    r.shapeless("switch_cable", [cable, r.REDSTONE, "minecraft:lever"], M + "network_cable")
    r.shaped("blueprint", ["GNG", "III"], {"G": glass, "N": "#c:dusts/nexite", "I": iron}, "#c:dusts/nexite", 2)
    r.shapeless("blueprint_terminal", [M + "crafting_terminal", chip["quantum"]], M + "crafting_terminal")
    r.shaped("dispatcher", ["CTC", " H "], {"C": chip["signal"], "H": r.HULL, "T": table}, r.HULL)
    r.shaped("fabricator", ["GTG", "SHR"], {"G": glass, "T": table, "S": send, "R": take, "H": r.HULL}, r.HULL)
    r.shapeless("machine_terminal", [M + "light_panel", chip["quantum"], M + "dispatcher"], M + "dispatcher")
    r.shaped("mainframe_unit", ["SMS", "CHC"], {"S": chip["signal"], "M": chip["memory"], "C": cable, "H": r.HULL}, r.HULL)
    for size in SIZES:
        r.shapeless(f"mainframe_memory_{size}k", [M + "mainframe_unit", f"{M}storage_core_{size}k"], M + "mainframe_unit")
    r.shapeless("mainframe_processor", [M + "mainframe_unit", chip["signal"], chip["quantum"]], M + "mainframe_unit")
    r.shapeless("mainframe_monitor", [M + "mainframe_unit", M + "stock_display"], M + "mainframe_unit")

    # ---- cards
    r.flat_item("blueprint")
    r.flat_item("blank_card", "Blank Upgrade Card")
    r.shaped("blank_card", ["IMR", "PPP"], {"I": iron, "M": chip["memory"], "R": r.REDSTONE, "P": "#c:plates/copper"}, chip["memory"], 2)
    parts = {
        "redstone": "minecraft:redstone_torch", "filter_size": "minecraft:paper", "speed": M + "novium_crystal", "power": M + "small_battery", "match_any": "#minecraft:wool",
        "invert": "minecraft:comparator", "crafting": table, "even_split": "minecraft:repeater", "overflow": "minecraft:lava_bucket",
    }
    for name, title in CARDS.items():
        r.flat_item(f"{name}_card", title)
        r.shapeless(f"{name}_card", [M + "blank_card", parts[name]], M + "blank_card")
    r.flat_item("terminal_filter_card")
    r.shapeless("terminal_filter_card", [M + "blank_card", M + "light_panel"], M + "blank_card")
    r.flat_item("settings_card")
    r.shapeless("settings_card", [M + "blank_card", chip["signal"]], M + "blank_card")

    # ---- tags
    machines = [M + n for n in (*ARMS, "interface", *FLAT, "level_sensor", "dispatcher", "fabricator", *MAINFRAME, *SCREENS)]
    cards = [M + n for n in ("blank_card", *(f"{c}_card" for c in CARDS), "terminal_filter_card")]
    r.tag("item/category/machine", *machines, ns="bigfatmod")
    r.tag("item/category/material", M + "blueprint", *cards, ns="bigfatmod")
    r.tag("item/category/tool", M + "settings_card", ns="bigfatmod")
    r.tag("item/tier/uncommon", *machines, *cards, M + "blueprint", M + "settings_card", ns="bigfatmod")
    for kind in ("mining", "mining_loot"):
        r.tag(f"item/enchantable/{kind}", M + "breaker_panel", ns="minecraft")

    r.LANG.update(texts())
    r.SETTINGS.update(SETTINGS)
    progression(r)


def progression(r):
    net = lambda *args, **more: r.step(*args, tab="network", **more)
    net("importer", "nexus_terminal", "Import Duty", "Craft a receiver core, a sticky piston and 2 iron", "Put it on a machine's output side")
    net("exporter", "importer", "Export Trade", "Craft a sender core, a piston and 2 iron", "Always give it a list, or nothing moves")
    net("storage_link", "importer", "Chest Case", "Craft an importer, an exporter and a chest", "Your old chests now show up in the terminal")
    net("interface", "exporter", "Well Stocked", "Craft a machine hull, both cores and 2 glass", "Ask for 64 of something, and it keeps 64 there", any_of=["interface", "interface_panel"])
    net("break_and_place", "importer", "Break and Make", "Craft a breaker panel and a placer panel", "Put a breaker against a full-grown crystal to farm it", ["breaker_panel", "placer_panel"])
    net("level_sensor", "nexus_terminal", "On the Level", "Craft a redstone torch with a memory chip", "Use it to stop a farm when you have enough")
    net("card", "importer", "Card Shark", "Put an upgrade card in a machine", "Speed cards use more power. Check your generator first", icon="speed_card", trigger="done")

    r.tab("autocrafting", "Autocrafting", "Ask for something, and the network makes it", "fabricator")
    auto = lambda *args, **more: r.step(*args, tab="autocrafting", **more)
    auto("blueprint_terminal", "root", "Drawing Board", "Craft a crafting terminal with a quantum chip", "The plus button in Roughly Enough Items fills in the recipe")
    auto("blueprint", "blueprint_terminal", "By the Book", "Write a blueprint", "Sneak and use a blueprint to wipe it clean", trigger="done")
    auto("dispatcher", "blueprint", "Special Delivery", "Put a blueprint in a dispatcher", "It feeds every machine touching it", trigger="done")
    auto("fabricator", "dispatcher", "Assembly Required", "Craft a machine hull, a crafting table, both cores and 2 glass", "Put them around a dispatcher in a checkerboard")
    auto("mainframe", "fabricator", "Main Event", "Build a mainframe with at least one memory block", "It has to be a solid box with no gaps", icon="mainframe_unit", trigger="done")
    auto("order", "mainframe", "Made to Order", "Have the network craft something for you", "The plan shows what is missing. Hold your mouse over it to see how much", icon="nexus_terminal", frame="goal", trigger="done")
    auto("large_memory", "mainframe", "Thanks for the Memory", "Craft a 64k mainframe memory", "Big jobs need memory, not processors", any_of=["mainframe_memory_64k", "mainframe_memory_256k"])
    auto("mainframe_processor", "mainframe", "Overclocked", "Craft a mainframe unit with a signal chip and a quantum chip", "Each one sends out one more craft at the same time")
    auto("machine_terminal", "dispatcher", "Control Room", "Craft a light panel, a quantum chip and a dispatcher", "Change any blueprint in the base from one place")
    auto("chip", "order", "Chip Off the Old Block", "Have the network make a chip by itself", "Use a machine blueprint for the etcher", icon="signal_chip", trigger="done")
    auto("in_stock", "order", "Always in Stock", "Keep an item stocked with a level sensor and a crafting card", "Good for chips, cables and torches", icon="crafting_card", trigger="done")
    auto("large_order", "order", "Industrial Revolution", "Finish one job with 1,000 steps", "Two mainframes can run two jobs at once", icon="mainframe_monitor", frame="challenge", trigger="done")
