"""The art, models, recipes and texts of the network and storage. textures.py and resources.py call this; don't run it by itself."""
import random

from PIL import Image, ImageDraw

DYES = {
    "white": "f9fffe", "orange": "f9801d", "magenta": "c74ebd", "light_blue": "3ab3da", "yellow": "fed83d", "lime": "80c71f", "pink": "f38baa", "gray": "5d6a6f",
    "light_gray": "9d9d97", "cyan": "169c9c", "purple": "8932b8", "blue": "3c44aa", "brown": "835432", "green": "5e7c16", "red": "b02e26", "black": "2b2b30",
}
SIZES = {1: "1d4f9c 3b86dc 74bdf5 c9ecff", 4: "1f6b3e 3fa964 7fdb98 d3f7da", 16: "8a5312 cf8a26 f2bd55 ffe7ad", 64: "4a2f86 7a52c7 a884ea dcc8fb", 256: "7d1f3c c93a5e f07f97 ffd3dc"}
CABLES = ["network_cable", *(f"{dye}_network_cable" for dye in DYES), "smart_cable", "dense_cable", "power_link", "switch_cable"]
SHEET = 64


def rgb(code):
    return tuple(bytes.fromhex(code)) + (255,)


def ramp(codes):
    return [rgb(c) for c in codes.split()]


BLUE, GREEN, AMBER, VIOLET, RED = (ramp(SIZES[size]) for size in (1, 4, 16, 64, 256))


def mixed(a, b, part):
    return tuple(round(x + (y - x) * part) for x, y in zip(a, b))


def shades(color):
    """Dark, middle, light and bright."""
    return [mixed(color, (0, 0, 0, 255), 0.4), color, mixed(color, (255, 255, 255, 255), 0.35), mixed(color, (255, 255, 255, 255), 0.7)]


def unlit(img):
    """The same picture without power: everything colourful gets dark and grey."""
    img = img.copy()
    for x in range(img.width):
        for y in range(img.height):
            r, g, b, a = img.getpixel((x, y))
            if max(r, g, b) - min(r, g, b) > 45:
                grey = (r + g + b) // 3
                img.putpixel((x, y), tuple(int((c * 0.35 + grey * 0.65) * 0.55) for c in (r, g, b)) + (a,))
    return img


def gem(draw, colors, x, y, size):
    """A cut crystal, lit from the top left."""
    end = size - 1
    draw.rectangle((x, y, x + end, y + end), colors[1])
    draw.line((x, y, x + end - 1, y), colors[2])
    draw.line((x, y, x, y + end - 1), colors[2])
    draw.line((x + 1, y + end, x + end, y + end), colors[0])
    draw.line((x + end, y + 1, x + end, y + end), colors[0])
    draw.point((x + 1, y + 1), colors[3])
    if size > 4:
        draw.point((x + 2, y + 1), colors[3])
        draw.line((x + end - 2, y + end - 1, x + end - 1, y + end - 2), colors[2])


def textures(t):
    steel = t.STEEL

    def front(name, seed, draw, always=False):
        img = t.plate(seed)
        draw(img)
        t.save(img, f"block/{name}_front_on")
        t.save(img if always else unlit(img), f"block/{name}_front")
        return img

    # ---- the core

    def core_block():
        img = t.plate(2)
        d = t.inset(img, 3, 3, 12, 12)
        gem(d, BLUE, 5, 5, 6)
        for line in ((7, 1, 7, 2), (8, 13, 8, 14), (1, 8, 2, 8), (13, 7, 14, 7)):
            d.line(line, BLUE[1])
        return img

    def joined_core(blocks):
        """One face of the finished core: a large eye with a crystal in every corner."""
        w = blocks * 16
        img = Image.new("RGBA", (w, w), steel[1])
        d = ImageDraw.Draw(img)
        rng = random.Random(7)
        for _ in range(w * w // 45):
            x, y = rng.randint(2, w - 9), rng.randint(2, w - 3)
            d.line((x, y, x + rng.randint(3, 6), y), rng.choice([steel[2], steel[2], steel[0]]))
        d.rectangle((0, 0, w - 1, w - 1), outline=steel[3])
        d.line((0, 0, w - 2, 0), steel[0])
        d.line((0, 0, 0, w - 2), steel[0])
        d.line((1, w - 1, w - 1, w - 1), steel[4])
        d.line((w - 1, 1, w - 1, w - 1), steel[4])
        for place in ((2, 2), (w - 3, 2), (2, w - 3), (w - 3, w - 3)):
            img.putpixel(place, steel[4])
        middle, radius, corner = (w - 1) / 2, w * 0.27, int(w * 0.17)
        a, b = int(middle), int(middle) + 1
        for line in ((a, 3, b, w - 4), (3, a, w - 4, b)):
            d.rectangle(line, steel[6])
        for at, color in ((a, BLUE[1]), (b, BLUE[2])):
            d.line((at, 4, at, w - 5), color)
            d.line((4, at, w - 5, at), color)
        for cx in (corner, w - 1 - corner):
            for cy in (corner, w - 1 - corner):
                d.line((cx, cy, middle + (5 if cx > middle else -5), middle + (5 if cy > middle else -5)), BLUE[1])
                t.inset(img, cx - 4, cy - 4, cx + 4, cy + 4)
                gem(d, BLUE, cx - 2, cy - 2, 5)
        for y in range(w):
            for x in range(w):
                slant = abs(x - middle) + abs(y - middle)
                out = max(abs(x - middle), abs(y - middle), slant * 0.72)
                if out > radius:
                    continue
                part = slant / radius
                rings = ((0.92, steel[6]), (0.84, VIOLET[0]), (0.66, VIOLET[1]), (0.5, VIOLET[2]), (0.4, BLUE[1]), (0.22, BLUE[2]), (-1, BLUE[3]))
                color = steel[4] if out > radius - 1 else steel[7] if out > radius - 2 else next(c for least, c in rings if part > least)
                img.putpixel((x, y), color)
        for q in range(2, int(radius * 0.5)):
            img.putpixel((a - q, int(middle) - int(radius * 0.5) + q), steel[0])
        return img

    for name, img in (("nexus_core", core_block()), *((f"nexus_core_{n}", joined_core(n)) for n in (3, 5, 7))):
        t.save(img, f"block/{name}_on")
        t.save(unlit(img), f"block/{name}")

    # ---- cables

    def strip(w, h, ways, line, hull, wide, dashed=False):
        """A piece of cable skin. ways: the sides the coloured line runs to, as in NetworkModels: 1 left, 2 right, 4 up, 8 down."""
        img = Image.new("RGBA", (w, h), hull[1])
        d = ImageDraw.Draw(img)
        left, right, up, down = (ways & bit for bit in (1, 2, 4, 8))
        if not up:
            d.line((0, 0, w - 1, 0), hull[0])
        if not down:
            d.line((0, h - 1, w - 1, h - 1), hull[2])
        if not left:
            d.line((0, 0, 0, h - 1), hull[0])
        if not right:
            d.line((w - 1, 0, w - 1, h - 1), hull[2])
        x0, y0 = (w - wide) // 2, (h - wide) // 2
        x1, y1 = x0 + wide - 1, y0 + wide - 1
        for on, area in ((left, (0, y0, x1, y1)), (right, (x0, y0, w - 1, y1)), (up, (x0, 0, x1, y1)), (down, (x0, y0, x1, h - 1))):
            if on:
                d.rectangle(area, line[1])
        for on, area in ((left, (0, y0, x1, y0)), (right, (x0, y0, w - 1, y0)), (up, (x0, 0, x0, y1)), (down, (x0, y0, x0, h - 1))):
            if on:
                d.line(area, line[2])
        if ways not in (3, 12):
            d.rectangle((x0, y0, x1, y1), line[2])
            d.point((x0, y0), line[3])
        if dashed and ways in (3, 12):
            for k in range(1, max(w, h), 3):
                d.rectangle((k, y0, k, y1) if ways == 3 else (x0, k, x1, k), hull[2])
        return img

    def sheet(size, line, hull=(steel[0], steel[1], steel[3]), wide=2, dashed=False):
        img = Image.new("RGBA", (SHEET, SHEET), hull[1])
        for ways in range(16):
            img.paste(strip(size, size, ways, line, hull, wide), (ways % 4 * size, ways // 4 * size))
        arm = (16 - size) // 2
        img.paste(strip(arm, size, 3, line, hull, wide, dashed), (size * 4, 0))
        img.paste(strip(size, arm, 12, line, hull, wide, dashed), (size * 4, size))
        return img

    t.save(sheet(6, VIOLET), "block/network_cable")
    for dye, code in DYES.items():
        color = rgb(code)
        hull = [mixed(s, color, 0.3) for s in (steel[0], steel[1], steel[3])]
        t.save(sheet(6, shades(color), hull), f"block/{dye}_network_cable")
    t.save(sheet(6, GREEN), "block/smart_cable")
    t.save(sheet(10, VIOLET, (steel[0], steel[2], steel[4]), 4), "block/dense_cable")
    t.save(sheet(6, AMBER, (steel[2], steel[3], steel[5]), 2, True), "block/power_link")
    for name, line in (("switch_cable", ramp("3a3f4a 5a6272 717b90 98a2b4")), ("switch_cable_on", RED)):
        t.save(sheet(6, line, (steel[1], steel[2], steel[4]), 2, True), f"block/{name}")
    # Pipes are made the same way, with a wide light band instead of a line.
    pipe = (steel[1], steel[0], rgb("ffffff"), rgb("ffffff")), (steel[1], steel[2], steel[4]), 4
    t.save(sheet(8, *pipe), "block/fluid_pipe")
    straight = Image.new("RGBA", (16, 16), steel[2])
    straight.paste(strip(8, 16, 12, *pipe), (4, 0))
    t.save(straight, "block/pipe_straight")
    copper = t.RAMPS["copper"][::-1]
    flange = Image.new("RGBA", (16, 16), copper[2])
    d = ImageDraw.Draw(flange)
    for low in (0, 2):
        d.rectangle((low, low, 15 - low, 15 - low), outline=copper[4])
        d.line((low, low, 14 - low, low), copper[1])
        d.line((low, low, low, 14 - low), copper[1])
    t.save(flange, "block/pipe_flange")
    plug = Image.new("RGBA", (16, 16), steel[2])
    d = ImageDraw.Draw(plug)
    for low in (1, 3, 6):
        d.rectangle((low, low, 15 - low, 15 - low), outline=steel[4])
        d.line((low, low, 14 - low, low), steel[0])
        d.line((low, low, low, 14 - low), steel[0])
    t.save(plug, "block/cable_plug")
    lights = Image.new("RGBA", (16, 16), steel[6])
    for load in range(5):
        for k in range(load):
            lights.putpixel((k, load), (GREEN, GREEN, AMBER, RED)[k][2])
    t.save(lights, "block/cable_lights")

    # ---- the drive bay. Two columns of five cells, with a frame that is drawn only on the outside of a rack.

    rack = Image.new("RGBA", (16, 16), steel[3])
    d = ImageDraw.Draw(rack)
    places = [(2 + column * 7, 1 + row * 3) for column in range(2) for row in range(5)]
    for x, y in places:
        d.rectangle((x, y, x + 5, y + 1), steel[5])
        d.line((x, y + 1, x + 5, y + 1), steel[4])
    t.save(rack, "block/drive_bay_front")
    t.save(t.plate(4), "block/drive_bay_frame")
    cells = Image.new("RGBA", (16, 16), steel[3])
    d = ImageDraw.Draw(cells)
    for state, lamp in enumerate((steel[5], GREEN[2], AMBER[2], RED[1])):
        y = state * 2
        d.rectangle((0, y, 5, y + 1), steel[1])
        d.line((0, y, 5, y), steel[0])
        d.point((0, y), VIOLET[1])
        d.point((1, y), VIOLET[2])
        d.point((5, y), lamp)
    t.save(cells, "block/drive_bay_cells")
    shown = t.plate(4)
    shown.paste(rack.crop((1, 1, 15, 15)), (1, 1))
    for i, (x, y) in enumerate(places[:8]):
        state = (1, 1, 2, 1, 3, 1, 1, 2)[i]
        shown.paste(cells.crop((0, state * 2, 6, state * 2 + 2)), (x, y))
    t.save(shown, "block/drive_bay_item")

    # ---- other devices

    def inlet(img):
        d = t.inset(img, 3, 3, 12, 12)
        d.polygon([(9, 4), (5, 8), (7, 8), (6, 11), (10, 7), (8, 7)], AMBER[2])
        d.line((9, 4, 6, 7), AMBER[3])
        for line in ((7, 1, 8, 1), (7, 14, 8, 14), (1, 7, 1, 8), (14, 7, 14, 8)):
            d.line(line, AMBER[1])

    def cell_chest(img):
        d = t.inset(img, 2, 2, 13, 8, 7)
        d.rectangle((3, 3, 12, 7), BLUE[0])
        d.line((4, 4, 8, 4), BLUE[3])
        for k, color in enumerate((GREEN, AMBER, VIOLET, BLUE)):
            d.rectangle((4 + k * 2, 6, 4 + k * 2, 6), color[2])
        d = t.inset(img, 4, 11, 11, 13)
        d.rectangle((5, 12, 10, 12), steel[1])
        d.point((10, 12), GREEN[2])

    def port(img):
        for x, colors, tip in ((2, GREEN, 4), (9, AMBER, 11)):
            d = t.inset(img, x, 2, x + 4, 13)
            d.line((x + 2, 4, x + 2, 11), colors[1])
            y = 4 if x == 2 else 11
            step = 1 if x == 2 else -1
            d.point((x + 2, y), colors[3])
            d.line((x + 1, y + step, x + 3, y + step), colors[2])

    def bench(img):
        d = t.inset(img, 2, 7, 13, 12)
        for k, color in enumerate((BLUE, GREEN, AMBER, VIOLET)):
            d.rectangle((3 + k * 3 - (k > 1), 9, 4 + k * 3 - (k > 1), 10), color[1])
            d.point((3 + k * 3 - (k > 1), 9), color[2])
        d.line((2, 4, 13, 4), steel[3])

    def bench_top():
        img = t.plate(21)
        d = ImageDraw.Draw(img)
        d.rectangle((2, 2, 13, 13), steel[2], steel[4])
        d.rectangle((4, 4, 9, 11), steel[1], steel[5])
        d.rectangle((6, 6, 7, 8), BLUE[1])
        d.point((6, 6), BLUE[3])
        d.line((11, 4, 11, 11), AMBER[1])
        d.point((11, 4), AMBER[3])
        return img

    def screen(colors, draw):
        def paint(img):
            d = t.inset(img, 2, 2, 13, 13, 7)
            d.rectangle((3, 3, 12, 12), colors[0])
            d.line((4, 4, 9, 4), colors[3])
            draw(d)
        return paint

    rng = random.Random(4)
    spots = [(4 + x * 2, 6 + y * 2, rng.choice((BLUE, VIOLET, AMBER, GREEN))[2]) for y in range(3) for x in range(4)]
    front("power_inlet", 12, inlet)
    front("cell_chest", 13, cell_chest)
    front("transfer_port", 14, port)
    front("cell_workbench", 15, bench, True)
    t.save(bench_top(), "block/cell_workbench_top")
    front("nexus_terminal", 9, screen(BLUE, lambda d: [d.point((x, y), c) or d.point((x + 1, y), c) for x, y, c in spots]))
    front("crafting_terminal", 9, screen(GREEN, lambda d: [d.rectangle((4 + k % 3 * 3, 6 + k // 3 * 2, 5 + k % 3 * 3, 6 + k // 3 * 2), GREEN[2]) for k in range(9)]))
    front("stock_display", 9, screen(ramp("16202c 24344a 4f6f95 b8d4f2"), lambda d: d.line((4, 4, 9, 4), rgb("16202c"))))
    front("light_panel", 8, lambda img: ImageDraw.Draw(img).rectangle((2, 2, 13, 13), AMBER[3], AMBER[2]))
    chest = t.plate(16)
    d = ImageDraw.Draw(chest)
    d.line((1, 5, 14, 5), steel[4])
    d.line((1, 6, 14, 6), steel[0])
    t.inset(chest, 6, 4, 9, 8)
    gem(d, BLUE, 7, 5, 2)
    for place in ((2, 2), (13, 2), (2, 13), (13, 13)):
        chest.putpixel(place, steel[4])
    t.save(chest, "block/hull_chest_front")

    # ---- items

    def shell(colors, fluid, filled):
        """A white case with a window. Cells for fluids have a copper foot and a drop."""
        img = t.blank()
        d = ImageDraw.Draw(img)
        d.rectangle((2, 1, 13, 14), steel[1], steel[5])
        d.line((3, 2, 12, 2), steel[0])
        d.line((3, 2, 3, 13), steel[0])
        d.line((4, 13, 12, 13), steel[3])
        d.line((12, 3, 12, 13), steel[3])
        t.inset(img, 4, 4, 11, 9, 7)
        if filled:
            d.rectangle((5, 5, 10, 8), colors[1])
            d.line((5, 5, 10, 5), colors[2])
            d.line((5, 8, 10, 8), colors[0])
            d.point((5, 5), colors[3])
            if fluid:
                for place, shade in (((7, 5), 3), ((7, 6), 3), ((8, 6), 3), ((7, 7), 2), ((8, 7), 2)):
                    d.point(place, colors[shade])
        else:
            d.line((5, 8, 8, 5), steel[5])
        copper = t.RAMPS["copper"]
        d.line((5, 11, 10, 11), copper[3] if fluid else steel[3])
        d.line((5, 12, 10, 12), copper[1] if fluid else steel[4])
        return img

    def storage_core(colors, size):
        img = t.blank()
        d = ImageDraw.Draw(img)
        for k in (4, 7, 8, 11):
            for pin in ((k, 1, k, 2), (k, 13, k, 14), (1, k, 2, k), (13, k, 14, k)):
                d.line(pin, steel[3])
        d.rectangle((3, 3, 12, 12), steel[6], steel[7])
        d.line((4, 4, 11, 4), steel[5])
        cells = list(SIZES).index(size) + 1
        # One crystal more for every size.
        for x, y in {1: [(6, 6)], 2: [(4, 6), (8, 6)], 3: [(6, 4), (4, 8), (8, 8)], 4: [(4, 4), (8, 4), (4, 8), (8, 8)], 5: [(4, 4), (9, 4), (4, 9), (9, 9), (6, 6)]}[cells]:
            gem(d, colors, x, y, 4 if cells < 5 else 3 if (x, y) != (6, 6) else 4)
        return img

    def portable(colors):
        img = t.blank()
        small = shell(colors, False, True).resize((12, 14), Image.Resampling.NEAREST)
        img.alpha_composite(small, (2, 2))
        d = ImageDraw.Draw(img)
        d.line((12, 0, 12, 4), steel[5])
        d.point((12, 0), colors[2])
        d.rectangle((4, 12, 10, 13), steel[7])
        d.line((4, 12, 8, 12), rgb("62b4f4"))
        d.line((4, 13, 8, 13), rgb("2f62b8"))
        return img

    for size, codes in SIZES.items():
        colors = ramp(codes)
        t.save(storage_core(colors, size), f"item/storage_core_{size}k")
        t.save(shell(colors, False, True), f"item/item_cell_{size}k")
        t.save(shell(colors, True, True), f"item/fluid_cell_{size}k")
        t.save(portable(colors), f"item/portable_cell_{size}k")
    t.save(shell(None, False, False), "item/cell_shell")
    t.save(shell(None, True, False), "item/fluid_cell_shell")

    iron = t.RAMPS["iron"]
    anchor = t.blank()
    d = ImageDraw.Draw(anchor)
    d.rectangle((3, 6, 12, 9), iron[3], iron[0])
    d.line((4, 7, 11, 7), iron[5])
    for x in (4, 10):
        d.rectangle((x, 3, x + 1, 12), iron[2], iron[0])
        d.point((x, 4), iron[4])
    t.save(anchor, "item/cable_anchor")
    cover = t.blank()
    d = ImageDraw.Draw(cover)
    d.polygon([(3, 4), (12, 1), (12, 11), (3, 14)], steel[1], steel[5])
    d.polygon([(12, 1), (14, 2), (14, 12), (12, 11)], steel[3], steel[5])
    d.line((4, 5, 10, 3), steel[0])
    d.line((5, 11, 10, 9), steel[2])
    d.line((5, 8, 9, 7), steel[2])
    t.save(cover, "item/cover_panel")

    back = Image.new("RGB", (16, 16), (118, 127, 145))
    d = ImageDraw.Draw(back)
    d.rectangle((0, 0, 15, 15), outline=(104, 112, 130))
    d.line((0, 0, 14, 0), (132, 141, 158))
    d.line((7, 0, 7, 15), (98, 84, 140))
    d.line((0, 8, 15, 8), (98, 84, 140))
    t.save(back, "gui/advancements/backgrounds/network")
    back = Image.new("RGB", (16, 16), (74, 112, 160))
    d = ImageDraw.Draw(back)
    for k in range(0, 16, 4):
        d.line((0, k, 15, k), (84, 123, 172))
        d.line((k, 0, k, 15), (84, 123, 172))
    d.line((0, 0, 15, 0), (106, 146, 194))
    d.line((0, 0, 0, 15), (106, 146, 194))
    t.save(back, "gui/advancements/backgrounds/autocrafting")


def texts():
    gui = {
        "priority": "Priority %s", "priority.hint": "Items go into the drive with the highest priority first", "cell.fill": "%s%%, %s kinds", "cell.fill_one": "%s%%, %s kind", "cell.no_kinds": "No room for new kinds",
        "transfer.fill": "Into cells", "transfer.empty": "Into network",
        "transfer.fill.hint": "Filling cells from the network. Click to empty cells instead", "transfer.empty.hint": "Emptying cells into the network. Click to fill cells instead",
        "cell_workbench.only": "Only these go in", "cell_workbench.except": "These stay out", "cell_workbench.anything": "Anything goes in", "cell_workbench.no_cell": "Put in a cell",
        "cell_workbench.only.hint": "Only the items on the list go into this cell. Click to keep them out instead",
        "cell_workbench.except.hint": "Everything except the items on the list goes into this cell. Click to let only them in",
        "cell_workbench.contents": "Copy the list from what is in the cell", "cell_workbench.clear": "Clear the list",
        "terminal.search": "Search", "terminal.sort.name": "Sorted by name", "terminal.sort.amount": "Sorted by amount", "terminal.sort.mod": "Sorted by mod",
        "terminal.shows.all": "Showing everything", "terminal.shows.items": "Showing only items", "terminal.shows.fluids": "Showing only fluids",
        "terminal.empty_grid": "Put the grid back into the network", "terminal.nothing": "Nothing stored yet", "terminal.not_found": "Nothing found",
        "terminal.stored": "Stored: %s", "terminal.stored.buckets": "Stored: %s buckets", "terminal.charge": "Charge %s%%",
        "network.online": "Online", "network.online.hint": "Everything works",
        "network.no_power": "No power", "network.no_power.hint": "A network needs a power inlet that is connected to a generator or battery",
        "network.needs_core": "Needs a core", "network.needs_core.hint": "Without a Nexus core, a network supports 8 devices. Add a core or remove some devices",
        "network.two_cores": "Two cores", "network.two_cores.hint": "All core blocks of a network have to touch. Remove one of the cores",
        "network.core_too_big": "Core too large", "network.core_too_big.hint": "A core can be 7 blocks long, wide and tall at most",
        "network.no_channel": "No channel free", "network.no_channel.hint": "The cable to this block already serves as many devices as it can. Use dense cable near the core, or a second cable",
        "network.use": "Uses %s NV/t", "network.channels": "Channels: %s", "network.core": "Core blocks: %s", "network.no_core": "No core, up to 8 devices", "network.broken": "× %s, %s off",
    }
    return {
        **{"gui.bigfatmod." + key: text for key, text in gui.items()},
        "message.bigfatmod.cell_not_empty": "Empty the cell first",
        "message.bigfatmod.stock_display.empty": "Use an item on the display to show it",
        "item.bigfatmod.cell.items": "%s of %s items", "item.bigfatmod.cell.buckets": "%s of %s buckets", "item.bigfatmod.cell.kinds": "%s of %s kinds",
        "item.bigfatmod.cell.only": "Only takes the %s on its list", "item.bigfatmod.cell.except": "Keeps out the %s on its list", "item.bigfatmod.cell.entry": "%s × %s",
        "item.bigfatmod.cover_panel.of": "Cover Panel: %s",
        "gamerule.bigfatmod.channels": "Channels of cables", "gamerule.bigfatmod.channels.description": "normal: 8 in a cable, 32 in a dense one. loose: 4 times as many. off: no limit",
    }


SETTINGS = {
    "group.terminals": "Terminals",
    "search_focus": ("Type right away", "Terminals open with the search box ready"),
    "search_keep": ("Remember the search", "A terminal opens with what you searched for last"),
    "grid_size": ("Terminal size", "How many rows of items a terminal shows at most", {"small": "Small", "medium": "Medium", "tall": "As tall as fits"}),
}


def resources(r):
    M, A, D = r.M, r.A, r.D
    crystal, glass, chip = M + "nexite_crystal", "minecraft:glass", {k: f"{M}{k}_chip" for k in ("signal", "memory", "quantum")}
    plating, steel, glowstone = M + "hull_plating", "#c:plates/steel", "minecraft:glowstone_dust"

    def orientable(name, front, top="machine_end", as_model=None):
        r.write(A / f"models/block/{as_model or name}.json", {"parent": "minecraft:block/orientable", "textures": {
            "front": f"{M}block/{front}", "side": M + "block/machine_side", "top": f"{M}block/{top}"}})

    # ---- cables. NetworkModels draws them, so the model only says what their particles look like.
    for name in CABLES:
        size = 10 if name == "dense_cable" else 6
        low = (16 - size) / 2
        r.write(A / f"models/block/{name}.json", {"textures": {"particle": f"{M}block/{name}"}})
        r.blockstate(name, {"": r.variant(name)})
        unit = 16 / SHEET
        side = {"uv": [size * 4 * unit, 0, (size * 4 + low) * unit, size * unit], "texture": "#skin"}
        end = {"uv": [0, 0, size * unit, size * unit], "texture": "#skin"}
        r.write(A / f"models/block/{name}_item.json", {"parent": "minecraft:block/block", "textures": {"skin": f"{M}block/{name}", "particle": "#skin"}, "elements": [
            {"from": [0, low, low], "to": [16, 16 - low, 16 - low], "faces": {**{d: side for d in ("up", "down", "north", "south")}, "east": end, "west": end}}]})
        r.item_from_block(name, name + "_item")
        r.block_data(name, name.replace("_", " ").title())
    r.shapeless("network_cable", [crystal, crystal, glass], crystal, 4)
    cables = [M + name for name in CABLES[:17]]
    r.tag("item/network_cables", *cables, ns="bigfatmod")
    for dye in DYES:
        r.shaped(f"{dye}_network_cable", ["CCC", "CDC", "CCC"], {"C": "#bigfatmod:network_cables", "D": f"minecraft:{dye}_dye"}, M + "network_cable", 8)
    r.shapeless("smart_cable", ["#bigfatmod:network_cables", r.REDSTONE, glowstone], M + "network_cable")
    r.shapeless("dense_cable", [M + "smart_cable"] * 4, M + "smart_cable")
    r.shaped("power_link", ["GNG"], {"G": glass, "N": "#c:dusts/novium"}, "#c:dusts/novium", 3)
    r.flat_item("cable_anchor")
    r.shaped("cable_anchor", ["NNN"], {"N": "minecraft:iron_nugget"}, M + "network_cable", 3)
    r.flat_item("cover_panel")
    r.recipe("cover_panel", {"type": M + "cover_panel"}, M + "cable_anchor")

    # ---- the core
    for name in ("nexus_core", "nexus_core_on"):
        r.write(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}block/{name}"}})
    r.blockstate("nexus_core", {f"complete={done},lit={lit}": r.variant("nexus_core" + "_on" * (lit == "true")) for done in ("false", "true") for lit in ("false", "true")})
    r.item_from_block("nexus_core", "nexus_core_on")
    r.block_data("nexus_core")
    r.shaped("nexus_core", ["PNP", "NQN", "PNP"], {"P": plating, "N": crystal, "Q": chip["quantum"]}, chip["quantum"])

    # ---- full blocks
    for name in ("power_inlet", "cell_chest", "transfer_port"):
        r.device(name)
    orientable("drive_bay", "drive_bay_front")
    orientable("drive_bay", "drive_bay_item", as_model="drive_bay_item")
    r.blockstate("drive_bay", {f"{k},lit={lit}": v for lit in ("false", "true") for k, v in r.horizontal_variants("drive_bay").items()})
    r.item_from_block("drive_bay", "drive_bay_item")
    r.block_data("drive_bay")
    orientable("cell_workbench", "cell_workbench_front", "cell_workbench_top")
    orientable("hull_chest", "hull_chest_front")
    for name in ("cell_workbench", "hull_chest"):
        r.write(A / f"blockstates/{name}.json", {"variants": r.horizontal_variants(name)})
        r.item_from_block(name)
        r.block_data(name)
    r.tank("hull_tank", "machine_side")
    r.shaped("power_inlet", [" N ", "PHP"], {"N": crystal, "P": "#c:plates/copper", "H": r.HULL}, r.HULL)
    r.shaped("drive_bay", ["CHC", "N N"], {"C": chip["signal"], "H": r.HULL, "N": "#bigfatmod:network_cables"}, r.HULL)
    r.shapeless("cell_chest", [M + "hull_chest", M + "nexus_terminal", "#bigfatmod:network_cables"], M + "nexus_terminal")
    r.shaped("cell_workbench", ["C", "T", "H"], {"C": chip["signal"], "T": "minecraft:crafting_table", "H": r.HULL}, r.HULL)
    r.shaped("transfer_port", ["GQG", " D "], {"G": glass, "Q": chip["quantum"], "D": M + "drive_bay"}, M + "drive_bay")
    r.shaped("hull_chest", ["PPP", "P P", "PPP"], {"P": plating}, plating)
    r.shaped("hull_tank", ["PGP", "GGG", "PGP"], {"P": plating, "G": glass}, plating)

    # ---- flat ones, made facing north
    turns = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    for name in ("nexus_terminal", "crafting_terminal", "stock_display", "light_panel"):
        for suffix in ("", "_on"):
            panel = r.box((0, 0, 13), (16, 16, 16), "side", cull=True)
            panel["faces"]["north"]["texture"] = "#front"
            r.model(name + suffix, {"side": "machine_side", "front": f"{name}_front{suffix}"}, [panel])
        r.blockstate(name, {f"facing={d},lit={lit}": r.variant(name + "_on" * (lit == "true"), **turn) for lit in ("false", "true") for d, turn in turns.items()})
        r.item_from_block(name, name + "_on")
        r.block_data(name)
    r.shaped("light_panel", ["IGI", "GLG", "RG "], {"I": r.IRON, "G": glass, "L": glowstone, "R": r.REDSTONE}, glowstone, 3)
    r.shapeless("nexus_terminal", [M + "light_panel", chip["signal"], M + "sender_core", M + "receiver_core"], M + "light_panel")
    r.shapeless("crafting_terminal", [M + "nexus_terminal", "minecraft:crafting_table", chip["memory"]], M + "nexus_terminal")
    r.shapeless("stock_display", [M + "light_panel", chip["signal"]], M + "light_panel")

    # ---- cells
    r.flat_item("cell_shell", "Item Cell Shell")
    r.flat_item("fluid_cell_shell")
    for name, plate in (("cell_shell", steel), ("fluid_cell_shell", "#c:plates/copper")):
        r.shaped(name, ["GRG", "R R", "PPP"], {"G": glass, "R": r.REDSTONE, "P": plate}, plate)
    before = None
    for size in SIZES:
        core = f"storage_core_{size}k"
        r.flat_item(core, f"{size}k Storage Core")
        if before is None:
            r.shaped(core, ["RCR", "CMC", "RCR"], {"R": r.REDSTONE, "C": M + "novium_crystal", "M": chip["memory"]}, chip["memory"])
        else:
            small = size <= 16
            r.shaped(core, ["RCR", "SGS", "RSR"], {"R": r.REDSTONE if size == 4 else glowstone, "C": chip["signal" if small else "quantum"], "S": M + before, "G": glass}, M + before)
        before = core
        for kind, title, shell in (("item", "Item Cell", "cell_shell"), ("fluid", "Fluid Cell", "fluid_cell_shell")):
            r.flat_item(f"{kind}_cell_{size}k", f"{size}k {title}")
            r.shapeless(f"{kind}_cell_{size}k", [M + shell, M + core], M + core)
        r.flat_item(f"portable_cell_{size}k", f"{size}k Portable Cell")
        r.shapeless(f"portable_cell_{size}k", [M + core, M + "cell_shell", M + "small_battery", "#c:chests/wooden"], M + core)

    # ---- tags
    sizes = lambda name: [f"{M}{name}_{size}k" for size in SIZES]
    machines = [M + n for n in ("nexus_core power_inlet drive_bay cell_chest cell_workbench transfer_port nexus_terminal crafting_terminal stock_display light_panel hull_chest hull_tank".split())]
    every_cell = [*sizes("item_cell"), *sizes("fluid_cell")]
    r.tag("item/category/machine", *machines, *(M + c for c in CABLES), ns="bigfatmod")
    r.tag("item/category/material", M + "cell_shell", M + "fluid_cell_shell", M + "cable_anchor", M + "cover_panel", *sizes("storage_core"), ns="bigfatmod")
    r.tag("item/category/tool", *every_cell, *sizes("portable_cell"), ns="bigfatmod")
    r.tag("item/tier/uncommon", *machines, *every_cell, ns="bigfatmod")
    r.tag("item/tier/rare", *sizes("portable_cell"), ns="bigfatmod")

    r.LANG.update(texts())
    r.SETTINGS.update(SETTINGS)
    progression(r)


def progression(r):
    r.tab("network", "The Nexus Network", "One place for everything you own", "nexus_core")
    step = lambda *args, **more: r.step(*args, tab="network", **more)
    cells = lambda kind, *sizes: [f"{kind}_cell_{size}k" for size in sizes]
    step("network_cable", "root", "Plugged In", "Craft 2 nexite crystals with 1 glass", "You get 4. Dye it, and two colours side by side never join", any_of=CABLES[:17])
    step("power_inlet", "network_cable", "Power Trip", "Craft a machine hull with a nexite crystal and 2 copper plates", "It also takes power from other technology mods")
    step("drive_bay", "power_inlet", "Hard Drive", "Craft a machine hull with 2 signal chips and 2 cables", "It holds 10 cells. Green lights mean there is room")
    step("item_cell", "drive_bay", "Cell Out", "Craft an item cell shell with a 1k storage core", "A cell holds 63 kinds of item at most, so keep odd tools in a chest", any_of=cells("item", 1, 4, 16, 64, 256))
    step("fluid_cell", "item_cell", "Liquid Assets", "Craft a fluid cell shell with a storage core", "Hold a bucket and right-click the list in a terminal to empty it", any_of=cells("fluid", 1, 4, 16, 64, 256))
    step("large_cell", "item_cell", "Think Big", "Craft a 64k item cell", "Three storage cores make one of the next size", any_of=cells("item", 64, 256), frame="goal")
    step("cell_workbench", "item_cell", "Cell Division", "Craft a machine hull with a crafting table and a signal chip", "Give cobblestone its own cell, and it can't fill the others")
    step("portable_cell", "item_cell", "Pocket Storage", "Craft a storage core with a shell, a small battery and a chest", "Charge it in a charger", any_of=cells("portable", 1, 4, 16, 64, 256))
    step("transfer_port", "large_cell", "Moving House", "Craft a drive bay with a quantum chip and 2 glass", "Use it to empty old cells when you move up to bigger ones")
    step("nexus_terminal", "drive_bay", "Terminal Velocity", "Craft a light panel with a signal chip and both cores", "Type @ and a mod's name to see only its items", frame="goal")
    step("crafting_terminal", "nexus_terminal", "Hands Free", "Craft a terminal with a crafting table and a memory chip", "The grid refills itself from the network")
    step("stock_display", "nexus_terminal", "On Display", "Craft a light panel with a signal chip", "Use an item on it to show it. Hit it with a stack to store that, and use it to take one")
    step("cell_chest", "nexus_terminal", "Chest of Drawers", "Craft a hull chest with a terminal and a cable", "It works on its own too, without any network")
    step("nexus_core", "drive_bay", "Heart of the Nexus", "Craft 4 hull plating with 4 nexite crystals and a quantum chip", "A network without a core supports 8 devices")
    step("large_core", "nexus_core", "All Seeing", "Build a solid cube of 3 by 3 by 3 Nexus cores", "They join into one reactor, with more room for cables around it", ["nexus_core"], frame="challenge", trigger="done")
    step("smart_cable", "nexus_core", "Smart Move", "Craft a cable with redstone and glowstone", "Its lights show how many of its 8 channels are in use")
    step("dense_cable", "smart_cable", "Dense but Bright", "Craft 4 smart cables together", "It carries 32 channels. Run it from the core, then branch off in normal cable")
    step("power_link", "smart_cable", "Share the Power", "Craft novium dust between 2 glass", "It joins two networks. Power crosses, items don't")
