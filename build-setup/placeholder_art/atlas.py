"""Draws the placeholder art for the atlas: ink drawings on old paper. Everything is made from scratch here."""
import math
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

from draw import REPO, Canvas

OUT = REPO / 'rhys-atlas-mod' / 'placeholder-textures'
INK = (66, 44, 28)
BIG = 8
CELL = 32
# One row each, with three versions. The order has to match Drawing in MapTile.java.
ROWS = ['grass', 'tree', 'pine', 'birch', 'dark_tree', 'jungle', 'acacia', 'cactus', 'dune', 'mountain', 'snowy_peak', 'hill', 'mesa', 'reeds', 'mushroom',
        'cherry', 'flower', 'snowy_pine', 'snow', 'waves', 'ice', 'spike', 'crimson', 'warped', 'soul', 'basalt', 'end', 'lava']
MARKS = ['cross', 'house', 'flag', 'star', 'skull', 'chest', 'pickaxe', 'anchor', 'heart', 'question', 'village', 'ruin', 'inn', 'grand_master', 'player']


class Sketch:
    """Draws big with a shaky hand, and makes it small afterwards."""

    def __init__(self, seed, size=CELL):
        self.r = random.Random(seed)
        self.size = size
        self.im = Image.new('RGBA', (size * BIG, size * BIG), (*INK, 0))
        self.d = ImageDraw.Draw(self.im)

    def shake(self, points, amount=.35):
        out = []
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            steps = max(int(math.hypot(x1 - x0, y1 - y0) / 1.5), 1)
            for i in range(steps):
                t = i / steps
                out.append((x0 + (x1 - x0) * t + self.r.uniform(-amount, amount), y0 + (y1 - y0) * t + self.r.uniform(-amount, amount)))
        return out + [points[-1]]

    def fill(self, points, color, alpha=255):
        self.d.polygon([(x * BIG, y * BIG) for x, y in points], fill=(*color, alpha))

    def ink(self, points, width=1.1, amount=.3, alpha=235, color=INK):
        pts = [(x * BIG, y * BIG) for x, y in self.shake(points, amount)]
        self.d.line(pts, fill=(*color, alpha), width=int(width * BIG), joint='curve')
        w = width * BIG / 2
        for x, y in (pts[0], pts[-1]):
            self.d.ellipse((x - w, y - w, x + w, y + w), fill=(*color, alpha))

    def shape(self, points, color, width=1.1, amount=.3):
        points = self.shake(list(points) + [points[0]], amount)
        self.fill(points, color)
        self.ink(points, width, 0)

    def round(self, x, y, rx, ry, color, width=1.1, bumps=0, bump=.8):
        pts = []
        for i in range(36):
            a = i / 36 * math.tau
            k = 1 + (bump / max(rx, 1) * math.sin(a * bumps) if bumps else 0)
            pts.append((x + math.cos(a) * rx * k, y + math.sin(a) * ry * k))
        self.shape(pts, color, width, .15)

    def done(self):
        return self.im.resize((self.size, self.size), Image.LANCZOS)


def broad(s, x, y, size, color, bumps=7):
    s.ink([(x, y), (x, y - size * .5)], 1.5)
    s.round(x, y - size * .85, size * .5, size * .48, color, 1.1, bumps, .9)
    s.ink([(x + size * .1, y - size * .55), (x + size * .3, y - size * .75)], .7)


def pine(s, x, y, size, color, snow=False):
    s.ink([(x, y), (x, y - size * .25)], 1.4)
    for i in range(3):
        w = size * (.34 - i * .08)
        base = y - size * (.2 + i * .25)
        s.shape([(x - w, base), (x, base - size * .42), (x + w, base)], color, 1)
        if snow:
            s.fill([(x - w * .5, base - size * .2), (x, base - size * .4), (x + w * .5, base - size * .2), (x, base - size * .14)], (244, 246, 248))
            s.ink([(x - w, base), (x, base - size * .42), (x + w, base)], 1)


def peak(s, x, y, w, h, color, snow=0):
    top = (x + s.r.uniform(-1, 1), y - h)
    left, right = (x - w, y), (x + w, y)
    s.shape([left, (x - w * .45, y - h * .5), top, (x + w * .5, y - h * .45), right], color, 1.3, .4)
    s.fill([top, (x + w * .5, y - h * .45), right, (x + w * .1, y)], tuple(int(c * .8) for c in color))
    if snow:
        s.fill([(x - w * .4, y - h * .56), top, (x + w * .42, y - h * .55), (x + w * .18, y - h * .48), (x, y - h * .62), (x - w * .2, y - h * .46)], (250, 250, 248))
    s.ink([left, (x - w * .45, y - h * .5), top, (x + w * .5, y - h * .45), right], 1.3, .3)
    for i in range(3):
        t = .25 + i * .2
        s.ink([(x + w * t * .8, y - h * (.75 - t)), (x + w * (t * .8 - .12), y - h * (.45 - t * .5))], .7, .2, 180)


def drawing(kind, version):
    s = Sketch(f'{kind}{version}')
    r = s.r
    j = lambda a: r.uniform(-a, a)
    if kind == 'grass':
        for x, y in [(9, 13), (21, 20), (12, 26)][:2 + version % 2]:
            for dx in (-2, 0, 2):
                s.ink([(x + dx * .4, y), (x + dx, y - 4 - (dx == 0))], .8, .1, 190)
    elif kind == 'tree':
        broad(s, 10 + j(1), 20, 14 + j(1), (150, 166, 100)); broad(s, 21 + j(1), 28, 16 + j(1), (138, 156, 92))
    elif kind == 'birch':
        for x, y in ((10, 19), (21, 28)):
            s.ink([(x, y), (x, y - 9)], 1.6); s.ink([(x - .3, y - 2), (x + .5, y - 2)], .6, 0, 255, (240, 232, 210))
            s.round(x, y - 12, 4.6 + j(.4), 6.4, (176, 186, 116), 1.1, 6, .6)
    elif kind == 'dark_tree':
        broad(s, 9 + j(1), 20, 13, (104, 118, 76), 6); broad(s, 22 + j(1), 22, 13, (96, 110, 70), 6); broad(s, 15 + j(1), 29, 15, (88, 102, 64), 6)
    elif kind == 'pine':
        pine(s, 10 + j(1), 20, 17 + j(1), (116, 138, 104)); pine(s, 21 + j(1), 29, 20 + j(1), (108, 130, 98))
    elif kind == 'snowy_pine':
        pine(s, 10 + j(1), 20, 17, (150, 166, 154), True); pine(s, 21 + j(1), 29, 20, (140, 158, 146), True)
    elif kind == 'jungle':
        for x, y, h in ((11 + j(1), 22, 14), (22 + j(1), 30, 18)):
            s.ink([(x, y), (x + 1.5, y - h * .5), (x + .5, y - h)], 1.7)
            for a in (-150, -110, -60, -20, 20, 160):
                q = math.radians(a + j(8)); e = (x + math.cos(q) * 7, y - h + math.sin(q) * 5 + 2)
                m = (x + math.cos(q) * 4, y - h + math.sin(q) * 5 - 1)
                s.fill([(x, y - h), m, e, (x + math.cos(q) * 3, y - h + math.sin(q) * 3 + 2)], (112, 146, 74)); s.ink([(x + .5, y - h), m, e], 1)
    elif kind == 'acacia':
        for x, y in ((11 + j(1), 19), (20 + j(1), 29)):
            s.ink([(x, y), (x + 1, y - 5), (x - 2, y - 9)], 1.4); s.ink([(x + 1, y - 5), (x + 4, y - 9)], 1.1)
            s.round(x + .5, y - 10.5, 8, 2.8, (170, 162, 88), 1.1, 6, .7)
    elif kind == 'cactus':
        x = 15 + j(3); y = 27
        s.shape([(x - 1.8, y), (x - 1.8, y - 14), (x, y - 16), (x + 1.8, y - 14), (x + 1.8, y)], (142, 156, 96))
        for side in (-1, 1)[:1 + (version != 1)]:
            h = 7 + version
            s.ink([(x + side * 2, y - h), (x + side * 6, y - h), (x + side * 6, y - h - 5)], 2.6); s.ink([(x + side * 2, y - h), (x + side * 6, y - h), (x + side * 6, y - h - 5)], 1.1, 0, 255, (142, 156, 96))
        s.ink([(x - 7, y + .5), (x + 8, y + .5)], .7, .3, 150)
    elif kind == 'dune':
        for x, y, w in ((12, 14, 9), (20, 25, 11)):
            pts = [(x - w + i * w / 8, y - math.sin(i / 16 * math.pi) * (4 + version) + (i / 16) ** 2 * 2) for i in range(17)]
            s.ink(pts, 1, .15, 210); s.ink([(x + 1, y - 2), (x + w * .5, y + 1)], .7, .2, 140)
    elif kind == 'mountain':
        peak(s, 9 + version, 25, 7, 13, (190, 170, 138)); peak(s, 19 - version, 29, 11, 23 + version, (198, 178, 146))
    elif kind == 'snowy_peak':
        peak(s, 9 + version, 25, 7, 14, (202, 192, 176), 1); peak(s, 19 - version, 29, 11, 24 + version, (208, 198, 182), 1)
    elif kind == 'hill':
        for x, y, w in ((11 + version, 19, 9), (20 - version, 27, 11)):
            pts = [(x + math.cos(math.pi - i / 14 * math.pi) * w, y - math.sin(i / 14 * math.pi) * w * .72) for i in range(15)]
            s.fill(pts, (190, 184, 122)); s.ink(pts, 1.1, .2)
            for k in (3, 5): s.ink([(x + k, y - 2 - k * .2), (x + k + 1.5, y - 4.6)], .7, .1, 160)
    elif kind == 'mesa':
        x, y, w, h = 16, 28, 11, 16 + version
        s.shape([(x - w, y), (x - w + 2.5, y - h), (x + w - 4, y - h - 1), (x + w, y)], (206, 136, 90), 1.2)
        for i in range(1, 4):
            k = y - h * i / 4; s.ink([(x - w + i * .7, k), (x + w - i, k - .4)], .7, .3, 190)
    elif kind == 'reeds':
        for x, y in ((9, 17), (20, 22), (13, 29)):
            for dx in (-2.4, 0, 2.2):
                h = 7 + r.uniform(0, 2); s.ink([(x + dx * .5, y), (x + dx, y - h)], .8, .1)
                s.ink([(x + dx, y - h), (x + dx, y - h - 2)], 1.7, 0, 255, (112, 76, 44))
            s.ink([(x - 5, y + 1), (x - 2, y + .4), (x + 1, y + 1.1), (x + 5, y + .5)], .7, .1, 150)
    elif kind == 'mushroom':
        for x, y, k in ((11 + j(1), 19, .8), (20 + j(1), 29, 1.1)):
            s.shape([(x - 1.6 * k, y), (x - 1.3 * k, y - 8 * k), (x + 1.3 * k, y - 8 * k), (x + 1.6 * k, y)], (232, 218, 190))
            cap = [(x + math.cos(math.pi - i / 12 * math.pi) * 7 * k, y - 7 * k - math.sin(i / 12 * math.pi) * 6 * k) for i in range(13)]
            s.shape(cap, (188, 98, 82))
            for dx in (-3, 1, 4): s.round(x + dx * k, y - (9 + (dx == 1)) * k, .9 * k, .8 * k, (240, 228, 204), .4)
    elif kind == 'cherry':
        broad(s, 10 + j(1), 20, 14, (232, 180, 186), 7); broad(s, 21 + j(1), 29, 16, (226, 166, 176), 7)
        for i in range(4): s.ink([(6 + i * 6 + j(1), 30), (6.4 + i * 6, 30.2)], .9, 0, 200, (206, 128, 142))
    elif kind == 'flower':
        for x, y, c in ((8, 17, (206, 104, 92)), (20, 14, (222, 180, 84)), (14, 27, (150, 122, 178)), (25, 26, (206, 104, 92)))[:3 + version % 2]:
            s.ink([(x, y), (x + .6, y - 5)], .8, .1)
            for a in range(5): s.round(x + .6 + math.cos(a * 1.257) * 1.6, y - 6 + math.sin(a * 1.257) * 1.6, 1.1, 1.1, c, .4)
    elif kind == 'snow':
        for x, y in ((10, 12 + version), (22, 20), (11, 27))[:2 + version % 2]:
            for a in range(3):
                q = a * math.pi / 3; s.ink([(x - math.cos(q) * 2.6, y - math.sin(q) * 2.6), (x + math.cos(q) * 2.6, y + math.sin(q) * 2.6)], .6, .1, 130)
    elif kind == 'waves':
        for x, y in ((11, 12), (21, 23))[:1 + version % 2 + (version == 2)]:
            for side in (-3.6, 3.6):
                s.ink([(x + side + math.cos(math.pi - i / 8 * math.pi) * 3.4, y - math.sin(i / 8 * math.pi) * 2.2) for i in range(9)], .9, .1, 150, (62, 84, 92))
    elif kind == 'ice':
        s.ink([(6, 12), (12, 15), (15, 11), (22, 14)], .8, .3, 170, (92, 116, 128)); s.ink([(12, 15), (11, 22), (17, 27)], .8, .3, 170, (92, 116, 128))
        if version: s.ink([(22, 14), (25, 21)], .8, .3, 150, (92, 116, 128))
    elif kind == 'spike':
        for x, y, w, h in ((10 + version, 22, 4, 12), (20, 29, 6, 19)):
            s.shape([(x - w, y), (x - w * .3, y - h * .6), (x + j(1), y - h), (x + w * .5, y - h * .5), (x + w, y)], (148, 74, 62), 1.2)
    elif kind in ('crimson', 'warped'):
        cap = (176, 56, 50) if kind == 'crimson' else (56, 142, 134)
        for x, y, k in ((10 + j(1), 20, .8), (21 + j(1), 29, 1.05)):
            s.ink([(x, y), (x + .5, y - 10 * k)], 2)
            s.shape([(x - 7 * k, y - 8 * k), (x - 5 * k, y - 14 * k), (x, y - 17 * k), (x + 5 * k, y - 14 * k), (x + 7 * k, y - 8 * k), (x, y - 10 * k)], cap)
            s.ink([(x - 4 * k, y - 8.5 * k), (x - 4 * k, y - 5 * k)], .8, .1, 220, cap)
    elif kind == 'soul':
        for x, y in ((11, 14 + version), (21, 26)):
            s.round(x, y, 4.4, 4.8, (166, 146, 124), 1)
            for dx in (-1.6, 1.6): s.round(x + dx, y - .6, .8, 1.1, INK, .3)
            s.ink([(x - 1.3, y + 2.4), (x + 1.3, y + 2.4)], .8, .1)
    elif kind == 'basalt':
        for x, h in ((8, 12), (14, 20), (20, 15), (25, 9 + version * 2)):
            s.shape([(x - 2.6, 29), (x - 2.6, 29 - h), (x + 2.6, 28.4 - h), (x + 2.6, 29)], (128, 122, 122)); s.ink([(x + 1, 28), (x + 1, 31 - h)], .6, .2, 150)
    elif kind == 'end':
        x = 15 + version
        s.ink([(x, 29), (x, 19), (x - 5, 15), (x - 5, 10)], 1.9, .2, 235, (112, 84, 124)); s.ink([(x, 19), (x + 5, 16), (x + 5, 8)], 1.9, .2, 235, (112, 84, 124))
        for p in ((x - 5, 8.6), (x + 5, 6.6)): s.round(*p, 2.4, 2.2, (196, 170, 206), 1)
    elif kind == 'lava':
        for x, y in ((10, 13), (21, 22), (12, 27))[:2 + version % 2]:
            s.round(x, y, 2.2 + version * .3, 1.7, (240, 186, 92), .8); s.ink([(x + 4, y + 1), (x + 7, y + .4)], .8, .2, 160, (150, 62, 30))
    return s.done()


def mark(kind):
    s = Sketch('mark' + kind)
    red, wood, stone, gold = (176, 52, 42), (166, 120, 74), (206, 196, 178), (222, 174, 72)
    if kind == 'cross':
        for a, b in (((8, 8), (24, 25)), ((24, 8), (8, 24))): s.ink([a, b], 5, .4); s.ink([a, b], 3, .2, 255, red)
    elif kind == 'house':
        s.shape([(8, 27), (8, 15), (24, 15), (24, 27)], (228, 206, 164), 1.6); s.shape([(5, 16), (16, 5), (27, 16)], red, 1.6); s.shape([(13.5, 27), (13.5, 20), (18.5, 20), (18.5, 27)], wood, 1.3)
    elif kind == 'flag':
        s.shape([(10, 6), (26, 10), (10, 17)], red, 1.6); s.ink([(10, 5), (10, 28)], 2.2)
    elif kind == 'star':
        s.shape([(16 + math.sin(i * math.pi / 5) * (12 if i % 2 == 0 else 5), 17 - math.cos(i * math.pi / 5) * (12 if i % 2 == 0 else 5)) for i in range(10)], gold, 1.6)
    elif kind == 'skull':
        s.round(16, 13, 9.5, 8.5, (240, 230, 208), 1.6); s.shape([(11, 20), (11, 26), (21, 26), (21, 20)], (240, 230, 208), 1.4)
        for x in (12, 20): s.round(x, 13.5, 2.3, 2.6, INK, .5)
        for x in (14.4, 17.6): s.ink([(x, 22), (x, 26)], 1, .1)
    elif kind == 'chest':
        s.shape([(6, 26), (6, 15), (8, 9), (24, 9), (26, 15), (26, 26)], wood, 1.6); s.ink([(6, 16), (26, 16)], 1.5); s.shape([(14, 14), (18, 14), (18, 19), (14, 19)], gold, 1.2)
    elif kind == 'pickaxe':
        s.ink([(8, 27), (21, 11)], 4, .1); s.ink([(8, 27), (21, 11)], 2, .1, 255, wood)
        s.shape([(8, 9), (17, 6), (24, 10), (27, 20), (24, 19), (21, 13), (15, 10)], stone, 1.5)
    elif kind == 'anchor':
        s.ink([(16, 9), (16, 26)], 2.6); s.ink([(10, 13), (22, 13)], 2.2); s.ink([(6, 18), (8, 24), (16, 27), (24, 24), (26, 18)], 2.6); s.round(16, 7, 2.6, 2.6, stone, 1.5)
    elif kind == 'heart':
        s.shape([(16, 27), (6, 16), (5, 10), (9, 6), (13, 7), (16, 11), (19, 7), (23, 6), (27, 10), (26, 16)], red, 1.6)
    elif kind == 'question':
        s.ink([(10, 11), (12, 6), (18, 5), (22, 9), (20, 14), (16, 17), (16, 20)], 3.4); s.round(16, 26, 1.8, 1.8, INK, 1)
    elif kind in ('village', 'ruin'):
        roof = (190, 92, 66) if kind == 'village' else (150, 140, 124); wall = (232, 212, 172) if kind == 'village' else (190, 182, 164)
        for x, y, k in ((9, 20, .8), (23, 19, .8), (16, 29, 1.1)):
            s.shape([(x - 5 * k, y), (x - 5 * k, y - 6 * k), (x + 5 * k, y - 6 * k), (x + 5 * k, y)], wall, 1.3)
            s.shape([(x - 6.5 * k, y - 6 * k), (x, y - 13 * k), (x + 6.5 * k, y - 6 * k)] if kind == 'village' else [(x - 6.5 * k, y - 6 * k), (x - 1, y - 11 * k), (x + 1, y - 7 * k), (x + 4 * k, y - 9 * k), (x + 6 * k, y - 6 * k)], roof, 1.3)
    elif kind == 'inn':
        s.shape([(7, 28), (7, 15), (22, 15), (22, 28)], (232, 212, 172), 1.5); s.shape([(4, 16), (14.5, 6), (25, 16)], (166, 116, 66), 1.5); s.ink([(22, 18), (28, 18)], 1.4); s.shape([(24, 19), (29, 19), (29, 24), (24, 24)], gold, 1.2)
        s.shape([(12, 28), (12, 21), (17, 21), (17, 28)], wood, 1.2)
    elif kind == 'grand_master':
        s.shape([(6, 25), (5, 10), (11, 16), (16, 7), (21, 16), (27, 10), (26, 25)], gold, 1.7); s.ink([(6, 22), (26, 22)], 1.3); s.round(16, 6, 1.8, 1.8, red, 1)
    elif kind == 'player':
        s.shape([(16, 4), (25, 27), (16, 21.5), (7, 27)], (196, 58, 46), 2)
    return s.done()


def sheet(cells, columns):
    out = Image.new('RGBA', (columns * CELL, -(-len(cells) // columns) * CELL), (*INK, 0))
    for i, im in enumerate(cells):
        out.paste(im, (i % columns * CELL, i // columns * CELL))
    return out


def coast():
    """Sixteen ways land and water can meet around a point. Bits: 1 top left, 2 top right, 4 bottom left, 8 bottom right are water."""
    big = CELL * 4
    cells = []
    rnd = random.Random(4)
    waves = [(rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(0, 6)) for _ in range(5)]
    for bits in range(16):
        corner = [bits >> i & 1 for i in range(4)]
        im = Image.new('RGBA', (big, big), (0, 0, 0, 0)); px = im.load()

        def water(u, v):
            w = corner[0] * (1 - u) * (1 - v) + corner[1] * u * (1 - v) + corner[2] * (1 - u) * v + corner[3] * u * v
            # A shaky line, but not at the edges, so neighbours always meet.
            still = min(1, 16 * u * (1 - u) * v * (1 - v) * 1.5)
            return w - .5 + still * .035 * sum(math.sin(a * u * 11 + b * v * 11 + c + bits) for a, b, c in waves)

        for j in range(big):
            for i in range(big):
                u, v, e = (i + .5) / big, (j + .5) / big, .01
                d = water(u, v)
                slope = max(math.hypot(water(u + e, v) - water(u - e, v), water(u, v + e) - water(u, v - e)) / (2 * e), .55)
                far = 9 if bits in (0, 15) else abs(d) / slope
                if d > 0:
                    c, alpha = (126, 156, 158), 118 + int(60 * max(0, 1 - far * 3.5))
                    if .15 < far < .18:
                        c, alpha = (92, 118, 124), 180
                    px[i, j] = (*c, alpha)
                if far < .024:
                    px[i, j] = (*INK, 235)
        cells.append(im.resize((CELL, CELL), Image.LANCZOS))
    return sheet(cells, 4)


def wash():
    """A soft spot of water colour. The game gives it the colour of the land."""
    n = 64; im = Image.new('RGBA', (n, n)); r = random.Random(2); px = im.load()
    for y in range(n):
        for x in range(n):
            dx, dy = (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1
            q = max(abs(dx), abs(dy)) * .55 + math.hypot(dx, dy) * .45
            k = max(0, min(1, (1 - q) / .55)); k = k * k * (3 - 2 * k)
            px[x, y] = (255, 255, 255, int(255 * k * r.uniform(.93, 1)))
    return im


def book():
    """Two open pages, 320x212, in a 512x256 picture."""
    w, h = 320, 212
    r = random.Random(9)
    im = Image.new('RGBA', (512, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 2, w - 1, h - 1), 6, fill=(74, 42, 26, 255), outline=(40, 22, 14, 255), width=2)
    d.rounded_rectangle((3, 5, w - 4, h - 4), 5, outline=(120, 76, 44, 255))
    for x, y in ((3, 5), (w - 15, 5), (3, h - 16), (w - 15, h - 16)):
        d.rectangle((x, y, x + 11, y + 11), fill=(178, 134, 62, 255), outline=(96, 66, 28, 255))
    noise = Image.effect_noise((w, h), 26).filter(ImageFilter.GaussianBlur(1.2)); blot = Image.effect_noise((w // 16, h // 16), 90).resize((w, h), Image.BICUBIC)
    for side in (0, 1):
        x0, x1 = (8, w // 2 - 1) if side == 0 else (w // 2, w - 9)
        for k in (2, 1, 0):
            d.rectangle((x0 - (k if side == 0 else 0), 8 + k, x1 + (k if side else 0), h - 10 + k), fill=(206 - k * 12, 182 - k * 12, 138 - k * 12, 255))
        for y in range(8, h - 9):
            for x in range(x0, x1 + 1):
                edge = min(x - 8, w - 9 - x, y - 8, h - 10 - y)
                fold = abs(x - (w / 2 - .5))
                k = 1 + (noise.getpixel((x, y)) - 128) / 900 + (blot.getpixel((x, y)) - 128) / 1500
                k *= 1 - .22 * max(0, 1 - edge / 12) ** 2 - .30 * max(0, 1 - fold / 14) ** 2
                im.putpixel((x, y), tuple(min(255, int(c * k)) for c in (226, 205, 162)) + (255,))
    return im


def item():
    c = Canvas()
    c.poly([(3, 2), (12, 2), (12, 13), (3, 13)], '7a4a2a').rect(4, 13, 12, 13, 'e2cda2').rect(3, 2, 4, 13, '5a341c')
    c.oval(6, 4, 11, 9, 'd8b04c').oval(7, 5, 10, 8, 'e8d8ac').line([(9, 5), (8, 8)], 'b0342a').rect(6, 11, 11, 11, 'd8b04c')
    return c.image()


def button(kind):
    s = Sketch('button' + kind, 16)
    if kind == 'center':
        s.round(8, 8, 5, 5, (226, 205, 162), 1.3)
        for a, b in (((8, 1), (8, 5)), ((8, 11), (8, 15)), ((1, 8), (5, 8)), ((11, 8), (15, 8))): s.ink([a, b], 1.3, .1)
    return s.done()


def draw_all():
    def save(name, im):
        path = OUT / f'{name}.png'; path.parent.mkdir(parents=True, exist_ok=True); im.save(path)
    save('gui/map/drawings', sheet([drawing(k, v) for k in ROWS for v in range(3)], 9))
    save('gui/map/marks', sheet([mark(k) for k in MARKS], 4))
    save('gui/map/coast', coast())
    save('gui/map/wash', wash())
    save('gui/book', book())
    save('gui/center', button('center'))
    save('item/atlas', item())


if __name__ == '__main__':
    draw_all()
