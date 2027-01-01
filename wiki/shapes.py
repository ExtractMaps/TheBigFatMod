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
                out.append(self.quad(self.tile(name), corners, uvs))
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
