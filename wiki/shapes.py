"""Turns Minecraft's block models into plain quads, for the 3D layouts and the block icons of the wiki."""
import json, math, re
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OURS = ROOT / 'src/main/resources/assets'
GRID = 16

class Shapes:
    def __init__(self, vanilla):
        self.places = [OURS, Path(vanilla) / 'assets']
        self.tiles = {}
        self.images = []
        self.done = {}

    def file(self, kind, name, end):
        space, path = name.split(':') if ':' in name else ('minecraft', name)
        for place in self.places:
            f = place / space / kind / (path + end)
            if f.exists():
                return f
        raise FileNotFoundError(f'{kind} {name}')

    def tile(self, name, tint=None):
        key = (name, tint)
        if key not in self.tiles:
            im = Image.open(self.file('textures', name, '.png')).convert('RGBA')
            im = im.crop((0, 0, im.width, im.width)).resize((16, 16), 0)
            if tint:
                im = Image.merge('RGBA', [c.point(lambda v, t=t: v * t // 255) for c, t in zip(im.split(), (*tint, 190))])
            self.tiles[key] = len(self.images)
            self.images.append(im)
        return self.tiles[key]

    def part(self, name, x, y):
        """A piece of 16 by 16 pixels of a larger texture, for blocks that join up."""
        key = (name, x, y)
        if key not in self.tiles:
            self.tiles[key] = len(self.images)
            self.images.append(Image.open(self.file('textures', name, '.png')).convert('RGBA').crop((x, y, x + 16, y + 16)))
        return self.tiles[key]

    def atlas(self):
        rows = math.ceil(len(self.images) / GRID)
        im = Image.new('RGBA', (GRID * 16, rows * 16))
        for i, t in enumerate(self.images):
            im.paste(t, (i % GRID * 16, i // GRID * 16))
        return im

    def model(self, name):
        d = json.loads(self.file('models', name, '.json').read_text())
        textures, elements = dict(d.get('textures', {})), d.get('elements')
        if 'parent' in d and not d['parent'].startswith('builtin'):
            above = self.model(d['parent'])
            textures = {**above[0], **textures}
            elements = elements or above[1]
        return textures, elements or []

    def quads(self, model, x=0, y=0):
        textures, elements = self.model(model)
        out = []
        for e in elements:
            a, b = e['from'], e['to']
            for side, face in e['faces'].items():
                name = face['texture']
                while isinstance(name, str) and name.startswith('#'):
                    name = textures[name[1:]]
                if isinstance(name, dict):
                    name = name.get('sprite') or name.get('texture')
                (x1, y1, z1), (x2, y2, z2) = a, b
                corners, uv = {
                    'north': ([(x2, y2, z1), (x2, y1, z1), (x1, y1, z1), (x1, y2, z1)], (16 - x2, 16 - y2, 16 - x1, 16 - y1)),
                    'south': ([(x1, y2, z2), (x1, y1, z2), (x2, y1, z2), (x2, y2, z2)], (x1, 16 - y2, x2, 16 - y1)),
                    'west': ([(x1, y2, z1), (x1, y1, z1), (x1, y1, z2), (x1, y2, z2)], (z1, 16 - y2, z2, 16 - y1)),
                    'east': ([(x2, y2, z2), (x2, y1, z2), (x2, y1, z1), (x2, y2, z1)], (16 - z2, 16 - y2, 16 - z1, 16 - y1)),
                    'up': ([(x1, y2, z1), (x1, y2, z2), (x2, y2, z2), (x2, y2, z1)], (x1, z1, x2, z2)),
                    'down': ([(x1, y1, z2), (x1, y1, z1), (x2, y1, z1), (x2, y1, z2)], (x1, 16 - z2, x2, 16 - z1)),
                }[side]
                u1, v1, u2, v2 = face.get('uv', uv)
                uvs = [(u1, v1), (u1, v2), (u2, v2), (u2, v1)]
                turn = face.get('rotation', 0) // 90
                uvs = uvs[turn:] + uvs[:turn]
                if 'rotation' in e:
                    corners = [self.turn_element(c, e['rotation']) for c in corners]
                corners = [self.turn(c, x, y) for c in corners]
                tile = None
                if 'uv' in face and isinstance(name, str) and name.startswith('bigfatmod:') and 'cable' in name:
                    sheet = Image.open(self.file('textures', name, '.png')).width
                    if sheet > 16:
                        k = sheet / 16
                        left, top = int(min(u1, u2) * k), int(min(v1, v2) * k)
                        tile, uvs = self.part(name, left, top), [(u * k - left, v * k - top) for u, v in uvs]
                out.append(self.quad(self.tile(name) if tile is None else tile, corners, uvs))
        return out

    # The same as in NetworkModels, which draws these blocks in the game.
    SIDES = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
    LEFT = {'north': 'east', 'south': 'west', 'up': 'west', 'down': 'west', 'west': 'north', 'east': 'south'}
    TOP = {'up': 'north', 'down': 'south'}
    OTHER = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west', 'up': 'down', 'down': 'up'}

    def rect(self, tile, face, left, top, right, bottom, depth, u=0, v=0):
        n, l, t = self.SIDES[face], self.SIDES[self.LEFT[face]], self.SIDES[self.TOP.get(face, 'up')]
        at = lambda x, y: tuple(8 + n[i] * (8 - depth) + l[i] * (8 - x) + t[i] * (8 - y) for i in range(3))
        w, h = right - left, bottom - top
        return self.quad(tile, [at(left, top), at(left, bottom), at(right, bottom), at(right, top)], [(u, v), (u, v + h), (u + w, v + h), (u + w, v)])

    def tube(self, name, have):
        """A cable or pipe. Takes plugs=east.west, the sides with a plate, and thin=up-smart_cable, the sides where a thinner cable goes on."""
        pipe = name.endswith('_pipe')
        sheet, low = name.replace(':', ':block/'), 4 if pipe else 3 if 'dense' in name else 5
        high, width, out = 16 - low, 16 - 2 * low, []
        joined = lambda side: have.get(side) == 'true'
        plugs, plug, deep = have.get('plugs', '').split('.'), self.tile('bigfatmod:block/' + ('pipe_flange' if pipe else 'cable_plug')), 2 if pipe else 3
        thin = dict(p.split('-') for p in have.get('thin', '').split('.') if p)
        for face in self.SIDES:
            left, top = self.LEFT[face], self.TOP.get(face, 'up')
            if not joined(face) or face in thin:
                ways = sum(bit for bit, side in ((1, left), (2, self.OTHER[left]), (4, top), (8, self.OTHER[top])) if joined(side))
                out.append(self.rect(self.part(sheet, ways % 4 * width, ways // 4 * width), face, low, low, high, high, low))
                if have.get('load', '0') != '0' and not joined(face):
                    out.append(self.rect(self.tile('bigfatmod:block/cable_lights'), face, 6, high - 2, 10, high - 1, low - .1, 0, int(have['load'])))
            elif face in plugs:
                a, b = low - 2, 18 - low
                out.append(self.rect(plug, self.OTHER[face], a, a, b, b, 16 - deep, a, a))
                for side in self.SIDES:
                    if side not in (face, self.OTHER[face]):
                        l, t = self.LEFT[side], self.TOP.get(side, 'up')
                        across = face in (l, self.OTHER[l])
                        start = 0 if face == (l if across else t) else 16 - deep
                        out.append(self.rect(plug, side, *((start, a, start + deep, b) if across else (a, start, b, start + deep)), a, a, a))
            for side, start, across in ((left, 0, True), (self.OTHER[left], high, True), (top, 0, False), (self.OTHER[top], high, False)):
                if joined(side):
                    a, skin = (5, 'bigfatmod:block/' + thin[side]) if side in thin else (low, sheet)
                    w = 16 - 2 * a
                    box = (start, a, start + low, 16 - a) if across else (a, start, 16 - a, start + low)
                    out.append(self.rect(self.part(skin, w * 4, 0 if across else w), face, *box, a))
        return out

    def core(self, have):
        """Needs its place in the cube, as at=x.y.z, and its size."""
        size, at, out = int(have['size']), [int(v) for v in have['at'].split('.')], []
        for face, n in self.SIDES.items():
            row = lambda side: (lambda d: next(at[i] if d[i] < 0 else size - 1 - at[i] for i in range(3) if d[i]))(self.SIDES[side])
            if row(face):
                continue
            name = f"bigfatmod:block/nexus_core_{size}" + ('_on' if have.get('lit') == 'true' else '')
            out.append(self.rect(self.part(name, row(self.LEFT[face]) * 16, row(self.TOP.get(face, 'up')) * 16), face, 0, 0, 16, 16, 0))
        return out

    def mainframe(self, have):
        """The frame around the whole box."""
        edge, joins, out = self.tile('bigfatmod:block/mainframe_edge'), have.get('joins', '').split('.'), []
        for face in self.SIDES:
            left, top = self.LEFT[face], self.TOP.get(face, 'up')
            for side, box, depth in ((top, (0, 0, 16, 1), -.05), (self.OTHER[top], (0, 15, 16, 16), -.05), (left, (0, 0, 1, 16), -.1), (self.OTHER[left], (15, 0, 16, 16), -.1)):
                if face not in joins and side not in joins:
                    out.append(self.rect(edge, face, *box, depth, box[0], box[1]))
        return out

    def drive(self, have):
        face, out = have['facing'], []
        frame, cells = self.tile('bigfatmod:block/drive_bay_frame'), self.tile('bigfatmod:block/drive_bay_cells')
        for side, box in (('up', (0, 0, 16, 1)), ('down', (0, 15, 16, 16)), (self.LEFT[face], (0, 0, 1, 16)), (self.OTHER[self.LEFT[face]], (15, 0, 16, 16))):
            if side not in have.get('beside', '').split('.'):
                out.append(self.rect(frame, face, *box, -.05, box[0], box[1]))
        for i in range(int(have.get('cells', 0))):
            x, y = 2 + i // 5 * 7, 1 + i % 5 * 3
            out.append(self.rect(cells, face, x, y, x + 6, y + 2, -.05, 0, 2 if have.get('lit') == 'true' else 0))
        return out

    @staticmethod
    def turn_element(c, r):
        if 'angle' not in r:
            return c
        o, t, axis = r['origin'], math.radians(r['angle']), r['axis']
        p = [c[i] - o[i] for i in range(3)]
        i, j = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[axis]
        s = 1 / math.cos(t) if r.get('rescale') else 1
        p[i], p[j] = (p[i] * math.cos(t) - p[j] * math.sin(t)) * s, (p[i] * math.sin(t) + p[j] * math.cos(t)) * s
        return tuple(p[i] + o[i] for i in range(3))

    @staticmethod
    def turn(c, x, y):
        a, b, d = (v - 8 for v in c)
        for _ in range(x // 90):
            b, d = d, -b
        for _ in range(y // 90):
            a, d = -d, a
        return a + 8, b + 8, d + 8

    @staticmethod
    def quad(tile, corners, uvs):
        p, q, r = corners[0], corners[1], corners[2]
        u, v = [q[i] - p[i] for i in range(3)], [r[i] - p[i] for i in range(3)]
        n = [abs(u[1] * v[2] - u[2] * v[1]), abs(u[2] * v[0] - u[0] * v[2]), abs(u[0] * v[1] - u[1] * v[0])]
        down = n[1] > max(n[0], n[2]) and (u[2] * v[0] - u[0] * v[2]) < 0
        shade = (.55 if down else 1) if n[1] > max(n[0], n[2]) else .8 if n[2] > n[0] * 1.01 else .9 if n[2] > n[0] * .99 else .64
        return [tile, shade, [round(v / 16, 4) for c in corners for v in c], [round(v, 2) for c in uvs for v in c]]

    def box(self, tile, a, b):
        """A box with one texture, for fluids."""
        out = []
        (x1, y1, z1), (x2, y2, z2) = a, b
        for c in ([(x2, y2, z1), (x2, y1, z1), (x1, y1, z1), (x1, y2, z1)], [(x1, y2, z2), (x1, y1, z2), (x2, y1, z2), (x2, y2, z2)],
                  [(x1, y2, z1), (x1, y1, z1), (x1, y1, z2), (x1, y2, z2)], [(x2, y2, z2), (x2, y1, z2), (x2, y1, z1), (x2, y2, z1)],
                  [(x1, y2, z1), (x1, y2, z2), (x2, y2, z2), (x2, y2, z1)]):
            out.append(self.quad(tile, c, [(0, 0), (0, 16), (16, 16), (16, 0)]))
        return out

    def state(self, text):
        """The quads of a block such as bigfatmod:crusher[facing=south,lit=true]."""
        if text in self.done:
            return self.done[text]
        name, _, rest = text.partition('[')
        have = dict(p.split('=') for p in rest.rstrip(']').split(',') if p)
        water = (63, 118, 228)
        if name == 'minecraft:water':
            out = self.box(self.tile('minecraft:block/water_still', water), (0, 0, 0), (16, 14, 16))
        elif name.startswith('bigfatmod:') and name.endswith(('_cable', '_pipe')):
            out = self.tube(name, have)
        elif name == 'bigfatmod:nexus_core' and have.get('complete') == 'true':
            out = self.core(have)
        elif name.startswith('item:'):
            out = []
            for i, item in enumerate(name[5:].split(',')):
                t, cx, cz = self.tile(item.replace(':', ':item/')), 4 + 4 * i, 5 + 3 * i
                # Standing across the view, so that it reads from the front.
                for c in ([(cx - 3, 5, cz + 3), (cx - 3, -1, cz + 3), (cx + 3, -1, cz - 3), (cx + 3, 5, cz - 3)],):
                    out.append([t, 1, [round(v / 16, 4) for p in c for v in p], [0, 0, 0, 16, 16, 16, 16, 0]])
        else:
            d = json.loads(self.file('blockstates', name, '.json').read_text())
            parts = []
            if 'variants' in d:
                for key, v in d['variants'].items():
                    want = dict(p.split('=') for p in key.split(',') if p)
                    if all(have.get(k, w if not have else None) == w for k, w in want.items()):
                        parts.append(v)
                        break
            else:
                parts = [p['apply'] for p in d['multipart'] if all(have.get(k) == w for k, w in p.get('when', {}).items())]
            out = []
            for v in parts:
                v = v[0] if isinstance(v, list) else v
                out += self.quads(v['model'], v.get('x', 0), v.get('y', 0))
            if not out:
                raise ValueError(f'no model for {text}')
            if name == 'bigfatmod:drive_bay':
                out += self.drive(have)
            if 'joins' in have or have.get('formed') == 'true':
                out += self.mainframe(have)
            if name == 'bigfatmod:tank':
                out += self.box(self.tile('minecraft:block/water_still', water), (2, 1, 2), (14, 15, 14))
        self.done[text] = out
        return out

    def icon(self, quads, size=64):
        """Draws quads the way the inventory shows a block: from the front right, a little from above."""
        import numpy as np
        big = size * 2
        colour, depth = np.zeros((big, big, 4)), np.full((big, big), -1e9)
        ry, rx = math.radians(-45), math.radians(30)
        order = sorted(quads, key=lambda q: self.images[q[0]].getextrema()[3][0] not in (0, 255))
        for tile, shade, c, uv in order:
            pts = []
            for i in range(4):
                x, y, z = (c[i * 3 + k] - .5 for k in range(3))
                x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
                y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
                pts.append((big / 2 + x * big * .62, big / 2 - y * big * .62, z))
            p, q, r = np.array(pts[0]), np.array(pts[1]), np.array(pts[3])
            m = np.array([[q[0] - p[0], r[0] - p[0]], [q[1] - p[1], r[1] - p[1]]])
            if abs(np.linalg.det(m)) < 1e-6:
                continue
            inv = np.linalg.inv(m)
            gy, gx = np.mgrid[0:big, 0:big] + .5
            a = inv[0, 0] * (gx - p[0]) + inv[0, 1] * (gy - p[1])
            b = inv[1, 0] * (gx - p[0]) + inv[1, 1] * (gy - p[1])
            z = p[2] + a * (q[2] - p[2]) + b * (r[2] - p[2])
            inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z >= depth - 1e-6)
            u = uv[0] + a * (uv[2] - uv[0]) + b * (uv[6] - uv[0])
            v = uv[1] + a * (uv[3] - uv[1]) + b * (uv[7] - uv[1])
            t = np.asarray(self.images[tile]).astype(float)
            s = t[np.clip(v, 0, 15.99).astype(int), np.clip(u, 0, 15.99).astype(int)]
            inside &= s[..., 3] > 8
            al = s[..., 3:] / 255
            new = np.concatenate([s[..., :3] * shade * al + colour[..., :3] * (1 - al), np.maximum(s[..., 3:], colour[..., 3:])], 2)
            colour[inside], depth[inside] = new[inside], z[inside]
        return Image.fromarray(colour.astype('uint8'), 'RGBA').resize((size, size), Image.BOX)
