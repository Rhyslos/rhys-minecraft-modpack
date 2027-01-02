"""Draws the placeholder art for the atlas: a medieval map in brown ink on old parchment, with a little red. Everything is made from scratch here."""
import math
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

from draw import REPO, Canvas

OUT = REPO / 'rhys-atlas-mod' / 'placeholder-textures'
INK = (66, 44, 28)
BIG = 8
CELL = 32
# How many pixels each of those gets in the finished picture. The game makes smaller copies by itself.
DETAIL = 2
# One row each, with three versions. The order has to match Drawing in MapTile.java.
ROWS = ['grass', 'tree', 'pine', 'birch', 'dark_tree', 'jungle', 'acacia', 'cactus', 'dune', 'mountain', 'snowy_peak', 'hill', 'mesa', 'reeds', 'mushroom',
        'cherry', 'flower', 'snowy_pine', 'snow', 'waves', 'ice', 'spike', 'crimson', 'warped', 'soul', 'basalt', 'end', 'lava', 'dots']
MARKS = ['cross', 'house', 'flag', 'star', 'skull', 'chest', 'pickaxe', 'anchor', 'heart', 'question', 'village', 'ruin', 'inn', 'grand_master', 'player']


class Sketch:
    """Draws big with a shaky hand, and makes it small afterwards."""

    def __init__(self, seed, size=CELL, detail=DETAIL):
        self.r = random.Random(seed)
        self.detail = detail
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
        return self.im.resize((self.size * self.detail, self.size * self.detail), Image.LANCZOS)


def broad(s, x, y, size, color, bumps=7):
    s.ink([(x, y), (x, y - size * .5)], 1.5)
    s.round(x, y - size * .85, size * .5, size * .48, color, 1.1, bumps, .9)
    for i in range(3):
        s.ink([(x + size * (.02 + i * .12), y - size * (.52 + i * .03)), (x + size * (.16 + i * .09), y - size * (.72 + i * .06))], .65, .1, 190)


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
    if snow:
        s.fill([(x - w * .4, y - h * .56), top, (x + w * .42, y - h * .55), (x + w * .18, y - h * .48), (x, y - h * .62), (x - w * .2, y - h * .46)], (250, 250, 248))
    s.ink([left, (x - w * .45, y - h * .5), top, (x + w * .5, y - h * .45), right], 1.3, .3)
    # Shaded with a row of strokes, always on the side away from the sun.
    for i in range(4 if snow else 0, 6):
        t = (i + .6) / 6.5
        px, py = top[0] + (right[0] - top[0]) * t, top[1] + (right[1] - top[1]) * t
        s.ink([(px - .5, py + .6), (px - w * .30 * (1 - t * .4), min(py + h * .30, y - .3))], .75, .15, 200)


PAPER = (228, 206, 160)


def old(im):
    """Takes the colour out and leaves ink and parchment. Dark things stay a little darker, and a hint of colour remains."""
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            cr, cg, cb, a = px[x, y]
            if not a:
                continue
            light = (cr * .35 + cg * .5 + cb * .15) / 255
            t = max(0, min(1, (light - .2) / .55)) ** .8
            c = [INK[i] + (PAPER[i] * 1.04 - INK[i]) * t for i in range(3)]
            grey = (cr + cg + cb) / 3
            px[x, y] = (*(max(0, min(255, int(c[i] + ((cr, cg, cb)[i] - grey) * .12))) for i in range(3)), a)
    return im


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
            for _ in range(7): px, py = x + r.uniform(-w, w), y + r.uniform(1, 5); s.ink([(px, py), (px + .3, py)], .8, 0, 140)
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
                s.ink([(x + side + math.cos(math.pi - i / 8 * math.pi) * 3.4, y - math.sin(i / 8 * math.pi) * 2.2) for i in range(9)], .9, .1, 150)
    elif kind == 'ice':
        s.ink([(6, 12), (12, 15), (15, 11), (22, 14)], .8, .3, 170); s.ink([(12, 15), (11, 22), (17, 27)], .8, .3, 170)
        if version: s.ink([(22, 14), (25, 21)], .8, .3, 150)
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
    elif kind == 'dots':
        for _ in range(9 + version * 2):
            x, y = r.uniform(3, 29), r.uniform(3, 29); s.ink([(x, y), (x + .3, y)], .9, 0, 150)
    elif kind == 'lava':
        for x, y in ((10, 13), (21, 22), (12, 27))[:2 + version % 2]:
            s.round(x, y, 2.2 + version * .3, 1.7, (240, 186, 92), .8); s.ink([(x + 4, y + 1), (x + 7, y + .4)], .8, .2, 160, (150, 62, 30))
    return old(s.done())


def mark(kind):
    s = Sketch('mark' + kind)
    red, wood, stone, gold = (158, 44, 32), (176, 146, 104), (222, 204, 164), (204, 164, 92)
    if kind == 'cross':
        for a, b in (((8, 8), (24, 25)), ((24, 8), (8, 24))): s.ink([a, b], 5, .4); s.ink([a, b], 3, .2, 255, red)
    elif kind == 'house':
        s.shape([(8, 27), (8, 15), (24, 15), (24, 27)], (236, 218, 176), 1.6); s.shape([(5, 16), (16, 5), (27, 16)], red, 1.6); s.shape([(13.5, 27), (13.5, 20), (18.5, 20), (18.5, 27)], wood, 1.3)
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
        paper = (236, 218, 176) if kind == 'village' else (206, 186, 148)
        if kind == 'village':
            # A church in the middle, houses on both sides and a wall in front, like on old maps.
            for x in (7, 25):
                s.shape([(x - 4, 26), (x - 4, 19), (x + 4, 19), (x + 4, 26)], paper, 1.3); s.shape([(x - 5.2, 19.4), (x, 13), (x + 5.2, 19.4)], red, 1.3)
            s.shape([(12.5, 26), (12.5, 13), (19.5, 13), (19.5, 26)], paper, 1.4); s.shape([(11.4, 13.4), (16, 3.5), (20.6, 13.4)], red, 1.4)
            s.ink([(16, 3.6), (16, .8)], 1, 0); s.ink([(14.8, 2), (17.2, 2)], 1, 0); s.ink([(16, 17), (16, 20)], 1.6, 0)
            s.shape([(2, 30), (2, 25), (5, 25), (5, 26.5), (8, 26.5), (8, 25), (11, 25), (11, 26.5), (14, 26.5), (14, 25), (18, 25), (18, 26.5), (21, 26.5), (21, 25), (24, 25), (24, 26.5), (27, 26.5), (27, 25), (30, 25), (30, 30)], paper, 1.2, .1)
            s.shape([(14, 30), (14, 28), (16, 27), (18, 28), (18, 30)], INK, .5, .1)
        else:
            s.shape([(12, 28), (12, 12), (14, 14), (15.5, 9), (18, 13), (20, 11), (20, 28)], paper, 1.4); s.shape([(3, 28), (3, 21), (6, 23), (8, 19), (11, 24), (11, 28)], paper, 1.3); s.shape([(21, 28), (22, 22), (25, 24), (28, 20), (29, 28)], paper, 1.3)
            for x, y in ((6, 26), (16, 18), (17, 24), (25, 27)): s.ink([(x - 1, y), (x + 1.4, y - .3)], .8, .1, 180)
    elif kind == 'inn':
        s.shape([(7, 28), (7, 15), (22, 15), (22, 28)], (232, 212, 172), 1.5); s.shape([(4, 16), (14.5, 6), (25, 16)], (158, 44, 32), 1.5); s.ink([(22, 18), (28, 18)], 1.4); s.shape([(24, 19), (29, 19), (29, 24), (24, 24)], gold, 1.2)
        s.shape([(12, 28), (12, 21), (17, 21), (17, 28)], wood, 1.2)
    elif kind == 'grand_master':
        s.shape([(6, 25), (5, 10), (11, 16), (16, 7), (21, 16), (27, 10), (26, 25)], gold, 1.7); s.ink([(6, 22), (26, 22)], 1.3); s.round(16, 6, 1.8, 1.8, red, 1)
    elif kind == 'player':
        s.shape([(16, 4), (25, 27), (16, 21.5), (7, 27)], (196, 58, 46), 2)
    return s.done()


def sheet(cells, columns):
    size = CELL * DETAIL
    out = Image.new('RGBA', (columns * size, -(-len(cells) // columns) * size), (*INK, 0))
    for i, im in enumerate(cells):
        out.paste(im, (i % columns * size, i // columns * size))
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
                    c, alpha = (106, 110, 98), 96 + int(56 * max(0, 1 - far * 3))
                    # Lines out from the shore, long and short, that fade away.
                    row = int(v * 7)
                    reach = (.20, .33, .24, .38, .22, .30, .26)[row]
                    if abs(v * 7 - row - .5) < .11 and far < reach and bits != 15:
                        c, alpha = INK, int(200 * (1 - far / reach) ** .5)
                    px[i, j] = (*c, alpha)
                if far < .03:
                    px[i, j] = (*INK, 235)
        cells.append(im.resize((CELL * DETAIL, CELL * DETAIL), Image.LANCZOS))
    return sheet(cells, 4)


def cloud(version):
    """One of the clouds along the edge of the land nobody has seen. They lie on top of each other, so only the outline is strong."""
    s = Sketch(f'cloud{version}')
    r = s.r
    puffs = [(7.5 + r.uniform(-1, 1), 19 + r.uniform(-1, 1), 5.5), (24.5 + r.uniform(-1, 1), 19 + r.uniform(-1, 1), 5.5), (12 + r.uniform(-1.5, 1), 12.5 + r.uniform(-1, 1), 6.3 + r.uniform(-.6, .6)),
             (20 + r.uniform(-1, 1.5), 12 + r.uniform(-1.5, 1), 6 + r.uniform(-.8, .8)), (16 + r.uniform(-2, 2), 21 + r.uniform(-.5, 1), 6.5)]
    for grow, color in ((.55, INK), (-.55, (176, 150, 110))):
        for x, y, size in puffs:
            s.round(x, y, size + grow, size + grow, color, .01)
    # A few curls inside, and shade along the bottom.
    for x, y, size in puffs[2:]:
        start = r.uniform(3.4, 4)
        s.ink([(x + math.cos(start + i * .22) * size * .55, y + math.sin(start + i * .22) * size * .55) for i in range(7)], .7, .1, 150)
    for x, y, size in (puffs[0], puffs[4], puffs[1]):
        for i in range(3):
            q = .7 + i * .45
            s.ink([(x + math.cos(q) * size * .9, y + math.sin(q) * size * .86), (x + math.cos(q) * size * .9 - 1.3, y + math.sin(q) * size * .5)], .6, .1, 120)
    return s.done()


def rose(d, x, y, size, k):
    """A compass rose: eight points, half of each dark."""
    for a in range(8):
        q = a * math.pi / 4; long = size if a % 2 == 0 else size * .62
        tip = (x + math.sin(q) * long, y - math.cos(q) * long)
        for side in (-1, 1):
            e = q + side * math.pi / 8; near = (x + math.sin(e) * size * .24, y - math.cos(e) * size * .24)
            fill = (158, 44, 32, 230) if a == 0 and side > 0 else (*INK, 230) if side > 0 else (236, 218, 176, 240)
            d.polygon([(x * k, y * k), (tip[0] * k, tip[1] * k), (near[0] * k, near[1] * k)], fill=fill, outline=(*INK, 230))
    for radius in (size * .5, size * .56):
        d.ellipse([(x - radius) * k, (y - radius) * k, (x + radius) * k, (y + radius) * k], outline=(*INK, 150), width=max(k // 3, 1))


def book():
    """Two open pages, 320x212, in a 512x256 picture. The faint lines are the winds, like on old sea charts."""
    w, h = 320, 212
    im = Image.new('RGBA', (512, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 2, w - 1, h - 1), 6, fill=(62, 38, 24, 255), outline=(34, 20, 12, 255), width=2)
    d.rounded_rectangle((3, 5, w - 4, h - 4), 5, outline=(98, 62, 38, 255))
    for x, y in ((3, 5), (w - 15, 5), (3, h - 16), (w - 15, h - 16)):
        d.rectangle((x, y, x + 11, y + 11), fill=(140, 108, 58, 255), outline=(74, 52, 24, 255))
    noise = Image.effect_noise((w, h), 30).filter(ImageFilter.GaussianBlur(1)); blot = Image.effect_noise((w // 20, h // 20), 110).resize((w, h), Image.BICUBIC)
    r = random.Random(5)
    stains = [(r.uniform(20, w - 20), r.uniform(20, h - 20), r.uniform(14, 26)) for _ in range(3)]
    k = 4
    lines = Image.new('L', (w * k, h * k), 0); ld = ImageDraw.Draw(lines)
    for cx, cy in ((ROSE[0], ROSE[1]), (w - 44, 40)):
        for a in range(16):
            q = a * math.pi / 8 + .02
            ld.line([cx * k, cy * k, (cx + math.cos(q) * 500) * k, (cy + math.sin(q) * 500) * k], fill=255, width=2)
    lines = lines.resize((w, h), Image.LANCZOS)
    for y in range(8, h - 9):
        for x in range(8, w - 8):
            edge = min(x - 8, w - 9 - x, y - 8, h - 10 - y); fold = abs(x - (w / 2 - .5))
            q = 1 + (noise.getpixel((x, y)) - 128) / 700 + (blot.getpixel((x, y)) - 128) / 1100
            q *= 1 - .34 * max(0, 1 - edge / 16) ** 2 - .32 * max(0, 1 - fold / 15) ** 2
            for sx, sy, size in stains:
                far = math.hypot(x - sx, (y - sy) * 1.15) / size + (blot.getpixel((x, y)) - 128) / 420 + math.sin(math.atan2(y - sy, x - sx) * 3 + sx) * .07
                q *= 1 - (.03 if far < 1 else 0) - (.045 if .92 < far < 1 else 0)
            q *= 1 - lines.getpixel((x, y)) / 255 * .16
            im.putpixel((x, y), tuple(max(0, min(255, int(c * q))) for c in (220, 194, 146)) + (255,))
    return im


ROSE = (44, 170)


def frame():
    """Lies on top of the map: a border like a ruler, and the compass rose."""
    w, h, k = 320, 212, 8
    im = Image.new('RGBA', (w * k, h * k), (*INK, 0)); d = ImageDraw.Draw(im)
    x0, y0, x1, y1 = 12, 12, w - 12, h - 13
    d.rectangle([x0 * k, y0 * k, x1 * k, y1 * k], outline=(*INK, 230), width=k // 2 + 2)
    d.rectangle([(x0 + 4) * k, (y0 + 4) * k, (x1 - 4) * k, (y1 - 4) * k], outline=(*INK, 230), width=k // 2)
    def scale(a, b, box):
        n = round((b - a) / 12)
        for i in range(n):
            u, v = a + (b - a) * i / n, a + (b - a) * (i + 1) / n
            d.rectangle(box(u, v), fill=(*INK, 215) if i % 2 else (228, 206, 160, 215))
    m = 1.1
    scale(x0 + 4, x1 - 4, lambda u, v: [u * k, (y0 + m) * k, v * k, (y0 + 4 - m + .4) * k]); scale(x0 + 4, x1 - 4, lambda u, v: [u * k, (y1 - 4 + m) * k, v * k, (y1 - m) * k])
    scale(y0 + 4, y1 - 4, lambda u, v: [(x0 + m) * k, u * k, (x0 + 4 - m + .4) * k, v * k]); scale(y0 + 4, y1 - 4, lambda u, v: [(x1 - 4 + m) * k, u * k, (x1 - m) * k, v * k])
    x, y = ROSE
    glow = Image.new('RGBA', im.size, (222, 197, 150, 0)); gd = ImageDraw.Draw(glow)
    gd.ellipse([(x - 21) * k, (y - 21) * k, (x + 21) * k, (y + 21) * k], fill=(222, 197, 150, 205))
    im.alpha_composite(glow.filter(ImageFilter.GaussianBlur(3 * k)))
    rose(ImageDraw.Draw(im), x, y, 18, k)
    big = Image.new('RGBA', (512 * 2, 256 * 2), (*INK, 0)); big.paste(im.resize((w * 2, h * 2), Image.LANCZOS), (0, 0))
    return big


def sea(kind):
    """The things sailors swear they've seen. 64x64 each."""
    s = Sketch('sea' + kind, 64)
    paper = (232, 212, 168)
    def water(y, x0=8, x1=56):
        for i in range(int((x1 - x0) / 8)):
            x = x0 + i * 8; s.ink([(x, y), (x + 2, y - 1.6), (x + 5, y - 1.6), (x + 7, y)], 1.1, .2, 200)
    if kind == 'ship':
        s.ink([(32, 44), (32, 8)], 1.8, .1); s.ink([(20, 44), (19, 18)], 1.5, .1); s.ink([(45, 43), (46, 20)], 1.5, .1)
        for x, y, a, b in ((32, 12, 9, 13), (32, 27, 11, 12), (19.5, 21, 7, 13), (45.5, 23, 6, 12)):
            s.shape([(x - a, y), (x + a, y), (x + a + 2, y + b * .5), (x + a - 1, y + b), (x - a + 1, y + b), (x - a + 2.5, y + b * .5)], paper, 1.2, .2)
        s.ink([(26, 27 + 6), (38, 27 + 6)], 2.6, .1, 235, (158, 44, 32)); s.ink([(32, 28.5), (32, 38)], 2.6, .1, 235, (158, 44, 32))
        s.shape([(32, 8), (41, 5.5), (32, 4)], (158, 44, 32), .9, .1)
        s.shape([(9, 40), (15, 43), (47, 43), (52, 36), (57, 37), (51, 53), (17, 53)], (196, 170, 124), 1.5, .2)
        for y in (46.5, 49.8): s.ink([(14, y), (52, y - .6)], .8, .2, 190)
        water(56, 6, 60); water(60, 14, 50)
    elif kind == 'serpent':
        for x, r_ in ((20, 8), (35, 7), (48, 5)):
            pts = [(x + math.cos(math.pi - i / 14 * math.pi) * r_, 46 - math.sin(i / 14 * math.pi) * r_ * 1.7) for i in range(15)]
            inner = [(x + math.cos(i / 14 * math.pi) * r_ * .45, 46 - math.sin(i / 14 * math.pi) * r_ * .95) for i in range(15)]
            s.shape(pts + inner, paper, 1.4, .15)
            for i in range(3, 12, 2): a = math.pi - i / 14 * math.pi; s.ink([(x + math.cos(a) * r_, 46 - math.sin(a) * r_ * 1.7), (x + math.cos(a) * r_ * 1.25, 46 - math.sin(a) * r_ * 1.7 - 2)], 1, .1)
        s.shape([(6, 46), (5, 30), (8, 20), (3, 19), (2, 15), (8, 12), (14, 14), (15, 20), (12, 30), (12, 46)], paper, 1.5, .2)
        s.round(9, 16, .9, .9, INK, .4); s.ink([(2.5, 17.5), (0.5, 19.5)], 1, .1, 235, (158, 44, 32)); s.ink([(12, 14), (16, 9)], 1.2, .1)
        s.ink([(53, 45), (58, 38), (62, 40)], 1.6, .1); water(48, 2, 62); water(53, 10, 54)
    elif kind == 'whale':
        s.shape([(6, 42), (7, 32), (15, 25), (30, 24), (42, 30), (50, 38), (54, 30), (50, 24), (56, 27), (62, 23), (60, 31), (57, 36), (55, 44), (48, 48), (10, 48)], paper, 1.5, .3)
        s.round(14, 34, 1.3, 1.3, INK, .5); s.ink([(6.5, 40), (13, 41), (18, 39)], 1.2, .2)
        for i in range(6): s.ink([(18 + i * 4.5, 46), (20 + i * 4.6, 42 - i * .3)], .9, .1, 180)
        for a in (-1, 1): s.ink([(19, 24), (19 + a * 2, 15), (19 + a * 7, 13), (19 + a * 9, 17)], 1.2, .2)
        water(50, 2, 62); water(55, 12, 52)
    else:
        for x, lean, h in ((12, -3, 26), (24, 2, 34), (38, -2, 31), (51, 4, 24)):
            left = [(x - 3.4 + math.sin(t / 8 * math.pi * 1.5) * lean, 48 - h * t / 8) for t in range(9)]
            right = [(x + 3.4 * (1 - t / 9) + math.sin(t / 8 * math.pi * 1.5) * lean, 48 - h * t / 8) for t in range(8, -1, -1)]
            s.shape([(px + (3.4 * t / 9), py) for t, (px, py) in enumerate(left)] + right, paper, 1.4, .15)
            for t in range(1, 7): s.round(x + 1 + math.sin(t / 8 * math.pi * 1.5) * lean, 48 - h * t / 8, .9, .8, (196, 170, 124), .6)
        water(49, 2, 62); water(54, 8, 56)
    return s.done()


def item():
    c = Canvas()
    c.poly([(3, 2), (12, 2), (12, 13), (3, 13)], '7a4a2a').rect(4, 13, 12, 13, 'e2cda2').rect(3, 2, 4, 13, '5a341c')
    c.oval(6, 4, 11, 9, 'd8b04c').oval(7, 5, 10, 8, 'e8d8ac').line([(9, 5), (8, 8)], 'b0342a').rect(6, 11, 11, 11, 'd8b04c')
    return c.image()


def button(kind):
    s = Sketch('button' + kind, 16, 1)
    if kind == 'center':
        s.round(8, 8, 5, 5, (228, 206, 160), 1.3)
        for a, b in (((8, 1), (8, 5)), ((8, 11), (8, 15)), ((1, 8), (5, 8)), ((11, 8), (15, 8))): s.ink([a, b], 1.3, .1)
    return s.done()


def draw_all():
    def save(name, im):
        path = OUT / f'{name}.png'; path.parent.mkdir(parents=True, exist_ok=True)
        # Empty spots are see-through ink instead of black, so small copies don't get dark edges.
        clean = Image.new('RGBA', im.size, (*INK, 0)); clean.paste(im, mask=im.getchannel('A').point(lambda a: 255 if a else 0)); clean.save(path)
    save('gui/map/drawings', sheet([drawing(k, v) for k in ROWS for v in range(3)], 9))
    save('gui/map/marks', sheet([mark(k) for k in MARKS], 4))
    save('gui/map/coast', coast())
    save('gui/map/clouds', sheet([cloud(v) for v in range(4)], 4))
    save('gui/book', book())
    save('gui/frame', frame())
    out = Image.new('RGBA', (256 * DETAIL, 64 * DETAIL), (*INK, 0))
    for i, k in enumerate(('ship', 'serpent', 'whale', 'kraken')): out.paste(sea(k), (i * 64 * DETAIL, 0))
    save('gui/map/sea', out)
    save('gui/center', button('center'))
    save('item/atlas', item())


if __name__ == '__main__':
    draw_all()
