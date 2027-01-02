"""Writes wiki/site from the mod's own recipes, models, texts and tested layouts.

Run the server tests first (./gradlew runGameTest), and the client ones with CLIENT_TEST=wiki for the pictures of screens. Then:
    python3 wiki/build.py <folder with Minecraft's assets> [folder with the screenshots]
"""
import json, shutil, sys
from collections import Counter
from pathlib import Path
from PIL import Image
import content
from shapes import ROOT, Shapes

HERE = Path(__file__).resolve().parent
SITE = HERE / 'site'
RES = ROOT / 'src/main/resources'
DATA = RES / 'data/bigfatmod'
S = Shapes(sys.argv[1])
SHOTS = Path(sys.argv[2]) if len(sys.argv) > 2 else None
lang = {**json.loads((Path(sys.argv[1]) / 'assets/minecraft/lang/en_us.json').read_text()), **json.loads((RES / 'assets/bigfatmod/lang/en_us.json').read_text())}
short = lambda i: i.removeprefix('bigfatmod:')

def one(i):
    i = i.get('item') or '#' + i['tag'] if isinstance(i, dict) else i
    return content.TAGS[i[1:]] if i.startswith('#') else i

# Half the width of the picture of a panel, its buttons (how far down, and how wide) and the card slots on its right.
NETWORK_SCREENS = {
    'terminal': (194, [(6, 20), (28, 20)]), 'crafting': (194, [(6, 20), (28, 20), (50, 20)]), 'cell_chest': (194, [(4, 20), (30, 20), (52, 20)]),
    'drive': (176, [(6, 26), (28, 20), (50, 20), (72, 26)]), 'port': (176, [(6, 20)]), 'workbench': (176, [(6, 20), (28, 20), (50, 20)]), 'network': (176, []),
    'importer': (176, [(6, 20)], 4), 'storage_link': (176, [(6, 20)], 4), 'interface': (176, [], 1), 'placer': (176, [(6, 20)], 3), 'sensor': (176, [(6, 20)], 1), 'machine_cards': (176, [(6, 20), (28, 20)], 3),
    'blueprints': (194, [(y, 20) for y in (6, 28, 50, 72, 94)], 1), 'dispatcher': (176, [(6, 20), (28, 20)]), 'fabricator': (176, [], 5), 'mainframe': (176, []), 'machine_terminal': (194, []),
    'guide': (378, []), **{n: (176, []) for n in ('wormhole', 'beacon', 'anchor', 'folder', 'gate', 'connector', 'realm', 'dock', 'scanner', 'engraver')},
    'starforge': (176, [(5, 20)]),
    'plan': (248, []), 'amount': (176, []), 'jobs': (210, []),
}

RATE = {'crushing': ('crusher', 20), 'pressing': ('plate_press', 20), 'alloying': ('alloy_smelter', 30), 'charging': ('charger', 50), 'etching': ('etcher', 30), 'water_mixing': (None, 0)}
recipes, blasting = [], set()
for f in sorted(DATA.glob('recipe/**/*.json')):
    d = json.loads(f.read_text())
    kind = d['type'].split(':')[1]
    if kind == 'cover_panel':
        # Made in code, because it takes any full block.
        ring = ['cable_anchor', 1]
        recipes.append(dict(t='craft', i=[0, ring, 0, ring, ['mc-stone', 1], ring, 0, ring, 0], o=['cover_panel', 4]))
        continue
    out = [d['result']['id'], d['result'].get('count', 1)]
    if kind == 'crafting_shaped':
        rows = [r.ljust(3) for r in d['pattern']]
        if max(len(r) for r in d['pattern']) == 1:
            rows = [' ' + r[0] + ' ' for r in rows]
        rows += ['   '] * (3 - len(rows))
        r = dict(t='craft', i=[[short(one(d['key'][c])), 1] if c != ' ' else 0 for row in rows for c in row])
    elif kind == 'crafting_shapeless':
        r = dict(t='shapeless', i=[[short(one(i)), 1] for i in d['ingredients']])
    elif kind == 'smelting':
        r = dict(t='smelt', i=[[short(one(d['ingredient'])), 1]], s=d['cookingtime'] / 20, also='smoker or campfire' if 'bread' in f.name else 'blast furnace')
    elif kind in ('blasting', 'smoking', 'campfire_cooking', 'stonecutting'):
        continue
    else:
        machine, rate = RATE[kind]
        ticks = d.get('time', 100)
        r = dict(t=kind, m=machine, i=[[short(one(i['ingredient'])), i.get('count', 1)] for i in d['ingredients']], s=ticks / 20, p=ticks * rate)
    r['o'] = [short(out[0]), out[1]]
    if r not in recipes:
        recipes.append(r)
recipes.append(dict(t='compacting', m='matter_compactor', i=[['cobblestone!', 256]], o=['dense_matter', 1], s=3.2, p=2560))
recipes.append(dict(t='compacting', m='matter_compactor', i=[['dense_matter', 64]], o=['singularity', 1], s=.8, p=640))
short_vanilla = lambda i: i.replace('minecraft:', 'mc-')
for r in recipes:
    for s in [x for x in r['i'] if x] + [r['o']]:
        s[0] = 'mc-cobblestone' if s[0] == 'cobblestone!' else short_vanilla(s[0])
    if r['t'] == 'compacting' and r['i'][0][1] == 256:
        r['any'] = 1

# Layouts
layouts, used = {}, {}
states = ROOT / 'build/run/gameTest/wiki_states'
for name, d in json.loads((ROOT / 'src/gametest/resources/wiki_layouts.json').read_text()).items():
    real = json.loads((states / f'{name}.json').read_text())
    final = {tuple(b[:3]): b[3] for _, blocks in d['steps'] for b in blocks}
    steps = []
    final_of = lambda at: final.get(tuple(at), '').split('[')[0]
    cells = {}
    for x, y, z, slot, item, count in d['fill']:
        cells[x, y, z] = cells.get((x, y, z), 0) + 1

    def joined(at, state):
        """Adds what the looks of a block take from the blocks around it."""
        near = {side: final_of([a + b for a, b in zip(at, step)]) for side, step in S.SIDES.items()}
        more = {}
        if '_cable[' in state or '_pipe[' in state:
            own = state.split('[')[0]
            sides = [side for side in near if f'{side}=true' in state]
            thin = [x for x in sides if 'dense' in own and near[x].endswith('_cable') and 'dense' not in near[x]]
            more = {'plugs': '.'.join(x for x in sides if not near[x].endswith(own[-5:])), 'thin': '.'.join(f"{x}-{near[x].split(':')[1]}" + '_on' * ('switch' in near[x]) for x in thin)}
        elif state.startswith('bigfatmod:drive_bay['):
            more = {'beside': '.'.join(x for x in near if near[x] == 'bigfatmod:drive_bay'), 'cells': cells.get(tuple(at), 0)}
        elif state.startswith('bigfatmod:mainframe_') and 'formed=true' in state:
            more = {'joins': '.'.join(x for x in near if near[x].startswith('bigfatmod:mainframe_'))}
        elif state.startswith('bigfatmod:nexus_core[') and 'complete=true' in state:
            cores = [k for k, v in final.items() if v == 'bigfatmod:nexus_core']
            low, high = ([f(c[i] for c in cores) for i in range(3)] for f in (min, max))
            more = {'size': high[0] - low[0] + 1, 'at': '.'.join(str(a - b) for a, b in zip(at, low))}
        return state[:-1] + ''.join(f',{k}={v}' for k, v in more.items() if v != '') + ']' if more else state
    for text, blocks in d['steps']:
        out = []
        for *at, b in blocks:
            end = real.get(','.join(map(str, at)))
            lit = end if end and final[tuple(at)] == b else b
            off = lit
            for a, z in (('lit=true', 'lit=false'), *((f'charge={i}', 'charge=0') for i in range(1, 5)), *((f'load={i}', 'load=0') for i in range(1, 5))):
                off = off.replace(a, z)
            off, lit = joined(at, off), joined(at, lit)
            for s in (off, lit):
                used.setdefault(s, len(used))
            out.append([*at, used[off], used[lit], b.split('[')[0].replace('bigfatmod:', '').replace('minecraft:', 'mc-') if not b.startswith('item:') else ''])
        steps.append([text, out])
    layouts[name] = dict(title=d['title'], steps=steps, works=bool(d['check']))
shapes = [S.state(s) for s in used]
atlas = S.atlas()

# Items and their icons
wanted = list(content.P)
for r in recipes:
    wanted += [s[0] for s in [x for x in r['i'] if x] + [r['o']]]
for l in layouts.values():
    wanted += [b[5] for s in l['steps'] for b in s[1] if b[5]]
wanted = [w for w in dict.fromkeys(wanted) if w != 'mc-water' and 'bud' not in w and 'cluster' not in w] + ['mc-water_bucket', 'mc-amethyst_shard', 'mc-comparator', 'mc-crafting_table']
wanted = list(dict.fromkeys(wanted))
items, pics = {}, []
sheet = Image.new('RGBA', (16 * 64, (len(wanted) // 16 + 1) * 64))
def find_model(d):
    """The first plain model in an item definition."""
    if isinstance(d, dict):
        if isinstance(d.get('model'), str):
            return d['model']
        for key in ('fallback', 'on_false', 'model', 'entries', 'cases', 'models'):
            if key in d and (found := find_model(d[key])):
                return found
    if isinstance(d, list):
        for x in d:
            if found := find_model(x):
                return found
def look(full):
    """Blocks that nobody can hold have no model as an item."""
    try:
        return find_model(json.loads(S.file('items', full, '.json').read_text()))
    except FileNotFoundError:
        state = json.loads(S.file('blockstates', full, '.json').read_text())
        return find_model(list(state['variants'].values()))
for n, w in enumerate(wanted):
    full = w.replace('mc-', 'minecraft:') if w.startswith('mc-') else 'bigfatmod:' + w
    model = look(full)
    textures, elements = S.model(model) if model else ({}, [])
    if w == 'mc-chest':
        # The game draws a chest in code. This is its front, from the texture that it uses.
        skin = Image.open(S.file('textures', 'minecraft:entity/chest/normal', '.png')).convert('RGBA')
        flat = Image.new('RGBA', (16, 16))
        flat.paste(skin.crop((42, 33, 56, 43)).transpose(Image.FLIP_TOP_BOTTOM), (1, 5))
        flat.paste(skin.crop((42, 14, 56, 19)).transpose(Image.FLIP_TOP_BOTTOM), (1, 1))
        flat.paste(skin.crop((1, 1, 3, 5)), (7, 4))
        pic = flat.resize((64, 64), 0)
    elif elements:
        pic = S.icon(S.quads(model, y=180))
    else:
        t = textures['layer0']
        t = t if isinstance(t, str) else t.get('sprite') or t.get('texture')
        pic = S.images[S.tile(t)].resize((64, 64), 0)
    sheet.paste(pic, (n % 16 * 64, n // 16 * 64))
    key = full.replace(':', '.')
    items[w] = dict(n=lang.get('block.' + key) or lang.get('item.' + key), i=n)
    if w in content.P:
        g, line, text, facts, lay, guides = content.P[w]
        items[w].update(g=g, line=line, text=text, facts=facts, lay=lay, guides=guides)
        if w in content.FOUND:
            items[w]['found'] = content.FOUND[w]
        if content.SCREENS.get(w):
            items[w]['screen'] = content.SCREENS[w]
missing = [k.split('.')[2] for k in lang if k.startswith(('block.bigfatmod.', 'item.bigfatmod.')) and k.count('.') == 2 and k.split('.')[2] not in content.P and 'bud' not in k and 'cluster' not in k]
assert not missing, f'no page for {missing}'

# Progression
tabs = []
for tab in ('power', 'crystals', 'network', 'autocrafting', 'far_end'):
    found = {f.stem: json.loads(f.read_text()) for f in (DATA / 'advancement' / tab).glob('*.json')}
    order = []
    def walk(name):
        order.append(name)
        for c in sorted(k for k, d in found.items() if d.get('parent') == f'bigfatmod:{tab}/{name}'):
            walk(c)
    walk('root')
    word = lambda n, k: lang.get(f'advancements.bigfatmod.{tab}.{n}.{k}', '')
    tabs.append(dict(n=word('root', 'title'), steps=[dict(id=f'{tab}-{n}', n=word(n, 'title'), how=word(n, 'description'), tip=word(n, 'tip'), i=short(found[n]['display']['icon']['id'])) for n in order[1:]]))

SITE.mkdir(exist_ok=True)
(SITE / 'img').mkdir(exist_ok=True)
sheet.save(SITE / 'img/items.png', optimize=True)
atlas.save(SITE / 'img/blocks.png', optimize=True)
if SHOTS:
    for shot in set(filter(None, [*content.SCREENS.values(), *content.MORE_SCREENS])):
        im = Image.open(next(SHOTS.glob(f'*_screen_{shot}.png'))).convert('RGB')
        if shot in NETWORK_SCREENS:
            width, buttons, *cards = NETWORK_SCREENS[shot]
            left = 427 - width
            rows = [y for y in range(480) if min(im.getpixel((left + 12, y))) > 190]
            top, bottom = min(rows) - 2, max(rows) + 4
            side = 58 if buttons else 0
            right = 52 if cards else 0
            out = Image.new('RGB', (side + width * 2 + right, bottom - top), '#eceff3')
            out.paste(im.crop((left, top, left + width * 2, bottom)), (side, 0))
            if cards:
                x = left + width * 2
                out.paste(im.crop((x, top, x + 48, min(bottom, top + cards[0] * 36 + 18))), (side + width * 2, 0))
            for y, wide in buttons:
                box = (left - 4 - wide * 2, top + y * 2, left - 4, top + y * 2 + 40)
                out.paste(im.crop(box), (side - 4 - wide * 2, y * 2))
            out.save(SITE / f'img/screen-{shot}.png', optimize=True)
            continue

        tall = shot in ('furnace', 'drill')
        top = 56 if tall else 74
        # The world behind the window goes, and only the buttons beside it stay.
        out = Image.new('RGB', (398, 480 - 2 * top + 2), '#eceff3')
        out.paste(im.crop((250, top, 602, 482 - top)), (46, 0))
        for k in range(4):
            y = top + 12 + k * 44
            button = im.crop((206, y, 246, y + 40))
            if min(button.getpixel((20, 2))) > 125:
                out.paste(button, (2, y - top))
        out.save(SITE / f'img/screen-{shot}.png', optimize=True)
for name in ('meteorite', 'wreck'):
    shutil.copy(HERE / 'pictures' / f'{name}.jpg', SITE / f'img/{name}.jpg')
# Writes each quad's texture corners as places in the atlas.
h = atlas.height / 16
flat = []
for quads in shapes:
    q2 = []
    for tile, shade, c, uv in quads:
        u0, v0 = tile % 16, tile // 16
        # A hair inside the edge, so that the next texture never shows.
        m = lambda v: min(max(v, .02), 15.98) / 16
        q2.append([shade, c, [round(x, 5) for k in range(4) for x in ((u0 + m(uv[k * 2])) / 16, 1 - (v0 + m(uv[k * 2 + 1])) / h)], int(S.images[tile].getextrema()[3][0] not in (0, 255) and S.images[tile].getextrema()[3][1] < 255)])
    flat.append(q2)
version = next(l.split('=')[1].strip() for l in (ROOT / 'gradle.properties').read_text().splitlines() if l.startswith('mod_version'))
(SITE / 'data.js').write_text('// Written by wiki/build.py from the mod itself. Change that, not this.\nconst WIKI = ' + json.dumps(dict(version=version, groups=content.GROUPS, items=items, recipes=recipes, tabs=tabs, rows=len(wanted) // 16 + 1), ensure_ascii=False, separators=(',', ':')).replace('},"', '},\n"') + ';\n')
(SITE / 'layouts.json').write_text(json.dumps(dict(shapes=flat, layouts=layouts), separators=(',', ':')))
for f in (HERE / 'src').glob('*'):
    shutil.copy(f, SITE / f.name)
print(len(items), 'items,', len(recipes), 'recipes,', len(layouts), 'layouts,', sum(len(t['steps']) for t in tabs), 'steps;', {f.name: f.stat().st_size for f in SITE.rglob('*') if f.is_file()})
