"""Small pixel-art toolkit for the placeholder textures. Shapes get shading and an outline automatically."""
import random
import zlib
from pathlib import Path

from PIL import Image, ImageDraw

REPO = Path(__file__).resolve().parent.parent.parent
written = []


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) if isinstance(c, str) else tuple(c[:3])


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in rgb(c))


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


class Canvas:
    def __init__(self, w=16, h=16):
        self.w, self.h = w, h
        self.col = {}
        self.part = {}
        self.n = 0

    def _fill(self, draw, color):
        mask = Image.new('1', (self.w, self.h))
        draw(ImageDraw.Draw(mask))
        self.n += 1
        for y in range(self.h):
            for x in range(self.w):
                if mask.getpixel((x, y)):
                    self.col[x, y] = rgb(color)
                    self.part[x, y] = self.n
        return self

    def poly(self, points, color):
        return self._fill(lambda d: d.polygon(points, fill=1), color)

    def rect(self, x0, y0, x1, y1, color):
        return self._fill(lambda d: d.rectangle((x0, y0, x1, y1), fill=1), color)

    def oval(self, x0, y0, x1, y1, color):
        return self._fill(lambda d: d.ellipse((x0, y0, x1, y1), fill=1), color)

    def ring(self, x0, y0, x1, y1, color, width=1):
        return self._fill(lambda d: d.ellipse((x0, y0, x1, y1), outline=1, width=width), color)

    def arc(self, x0, y0, x1, y1, start, end, color, width=1):
        return self._fill(lambda d: d.arc((x0, y0, x1, y1), start, end, fill=1, width=width), color)

    def line(self, points, color, width=1):
        return self._fill(lambda d: d.line(points, fill=1, width=width), color)

    def dots(self, points, color):
        return self._fill(lambda d: d.point(points, fill=1), color)

    def erase(self, x0, y0, x1, y1):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                self.col.pop((x, y), None)
                self.part.pop((x, y), None)
        return self

    def image(self, outline=True, shade=True, background=None):
        im = Image.new('RGBA', (self.w, self.h), (0, 0, 0, 0)) if background is None else background.copy()
        rnd = random.Random(len(self.col))
        for (x, y), c in self.col.items():
            p, k = self.part[x, y], 1.0
            if shade:
                if self.part.get((x, y - 1)) != p or self.part.get((x - 1, y)) != p:
                    k = 1.22
                elif self.part.get((x, y + 1)) != p or self.part.get((x + 1, y)) != p:
                    k = 0.76
                k *= rnd.uniform(.96, 1.04)
            im.putpixel((x, y), mul(c, k) + (255,))
        if outline:
            for y in range(self.h):
                for x in range(self.w):
                    if (x, y) not in self.col:
                        near = [self.col[q] for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)) if q in self.col]
                        if near:
                            im.putpixel((x, y), mul(near[0], .32) + (255,))
        return im


def noise(base, amount=.1, w=16, h=16, seed=0):
    rnd = random.Random(zlib.crc32(repr((rgb(base), seed)).encode()))
    im = Image.new('RGBA', (w, h))
    for y in range(h):
        for x in range(w):
            im.putpixel((x, y), mul(base, rnd.uniform(1 - amount, 1 + amount)) + (255,))
    return im


def planks(base, rows=4, seed=0):
    im, rnd = noise(base, .06, seed=seed), random.Random(seed)
    step = 16 // rows
    for r in range(rows):
        joint = rnd.randrange(2, 14)
        for x in range(16):
            im.putpixel((x, r * step + step - 1), mul(base, .55) + (255,))
            im.putpixel((x, r * step), mul(base, 1.15) + (255,))
        for y in range(r * step, r * step + step):
            im.putpixel((joint, y), mul(base, .55) + (255,))
    return im


def bricks(base, mortar, seed=0):
    im = noise(base, .1, seed=seed)
    for y in range(16):
        for x in range(16):
            if y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7:
                im.putpixel((x, y), mul(mortar, 1) + (255,))
    return im


def stone(base='7d7d80', seed=0):
    im, rnd = noise(base, .07, seed=seed), random.Random(seed + 9)
    for _ in range(7):
        x, y, k = rnd.randrange(16), rnd.randrange(16), rnd.choice((.78, 1.18))
        for d in range(rnd.randrange(2, 5)):
            im.putpixel(((x + d) % 16, y), mul(base, k) + (255,))
    return im


def frame(im, color, width=1):
    im = im.copy()
    w, h = im.size
    for i in range(width):
        for x in range(i, w - i):
            im.putpixel((x, i), mul(color, 1.2) + (255,))
            im.putpixel((x, h - 1 - i), mul(color, .7) + (255,))
        for y in range(i, h - i):
            im.putpixel((i, y), mul(color, 1.1) + (255,))
            im.putpixel((w - 1 - i, y), mul(color, .75) + (255,))
    return im


def over(back, canvas, outline=False):
    return canvas.image(outline=outline, background=back)


def fade(im, alpha):
    im = im.copy()
    im.putalpha(im.getchannel('A').point(lambda a: int(a * alpha)))
    return im


def save(mod, path, im):
    """Every placeholder gets the same pink corner, except where it gets in the way: beside torches, and on the tiny drops and the overlays."""
    im = im.copy()
    w, _ = im.size
    if 'farming' in str(mod) and path.startswith('block/') and not path.startswith(('block/brewing_barrel', 'block/cooking_oven', 'block/pantry', 'block/watered_soil', 'block/pan')):
        # Plants would show the mark floating in the air.
        path_has_mark = False
    else:
        path_has_mark = True
    for x, y in () if not path_has_mark or path.startswith(('block/yew_leaves', 'block/yew_sapling', 'block/maple_leaves', 'block/orange_maple_leaves', 'block/golden_maple_leaves', 'block/fallen_maple_leaves', 'block/maple_sapling', 'block/resin_torch', 'gui/sprites/hud/water', 'item/overlay_', 'particle/')) else ((w - 1, 0), (w - 2, 0), (w - 1, 1)):
        im.putpixel((x, y), (255, 0, 200, 255))
    file = REPO / mod / 'placeholder-textures' / (path + '.png')
    file.parent.mkdir(parents=True, exist_ok=True)
    im.save(file)
    written.append(file)


# Texture layout helpers for things worn or shown as a body.

def box(im, u, v, w, h, d, paint):
    """Paints the six sides of a Minecraft model box. paint(side, x, y, width, height) gives a colour."""
    for side, x0, y0, bw, bh in (('top', u + d, v, w, d), ('bottom', u + d + w, v, w, d), ('right', u, v + d, d, h),
                                 ('front', u + d, v + d, w, h), ('left', u + d + w, v + d, d, h), ('back', u + 2 * d + w, v + d, w, h)):
        for y in range(bh):
            for x in range(bw):
                c = paint(side, x, y, bw, bh)
                if c is not None and x0 + x < im.width and y0 + y < im.height:
                    im.putpixel((x0 + x, y0 + y), tuple(c) + (255,) if len(c) == 3 else tuple(c))


def cloth(base, trim=None, amount=.08, seed=1):
    rnd = random.Random(seed)

    def paint(side, x, y, w, h):
        if trim and side not in ('top', 'bottom') and y == h - 1:
            return mul(trim, rnd.uniform(.95, 1.05))
        k = {'top': 1.12, 'bottom': .7, 'back': .9}.get(side, 1) * (.85 if x in (0, w - 1) else 1)
        return mul(base, k * rnd.uniform(1 - amount, 1 + amount))
    return paint


def armour_layers(mod, name, base, trim, amount=.08, hood=False):
    p = cloth(base, trim, amount)
    one, two = Image.new('RGBA', (64, 32), (0, 0, 0, 0)), Image.new('RGBA', (64, 32), (0, 0, 0, 0))

    def helmet(side, x, y, w, h):
        # Leaves the face open.
        if side == 'front' and y > (2 if hood else 3) and 0 < x < w - 1:
            return None
        return None if side != 'top' and not hood and y > 5 else p(side, x, y, w, h)
    box(one, 0, 0, 8, 8, 8, helmet)
    box(one, 16, 16, 8, 12, 4, p)
    box(one, 40, 16, 4, 12, 4, lambda s, x, y, w, h: p(s, x, y, w, h) if hood or y < 7 else None)
    box(one, 0, 16, 4, 12, 4, lambda s, x, y, w, h: p(s, x, y, w, h) if s != 'top' and y > 6 else None)
    box(two, 0, 16, 4, 12, 4, lambda s, x, y, w, h: p(s, x, y, w, h) if y < 10 else None)
    box(two, 16, 16, 8, 12, 4, lambda s, x, y, w, h: p(s, x, y, w, h) if s not in ('top',) and y > 7 else None)
    save(mod, f'models/armor/{name}_layer_1', one)
    save(mod, f'models/armor/{name}_layer_2', two)
