"""Placeholder textures for the terrain mod."""
import random

from PIL import Image

from draw import Canvas as C, mul, noise, planks, save

T = 'rhys-terrain-mod'
BARK, WOOD, LEAF = '7d4a36', 'c97f4c', '27472f'


def bark():
    """Thin strips that peel off, red and brown."""
    im, rnd = noise(BARK, .07), random.Random(4)
    for x in range(16):
        y = rnd.randrange(8)
        while y < 16:
            long, k = rnd.randrange(3, 8), rnd.choice((.7, .82, 1.22))
            for d in range(min(long, 16 - y)):
                im.putpixel((x, y + d), mul(BARK, k) + (255,))
            y += long + rnd.randrange(1, 5)
    return im


def rings():
    """Red heart and pale edge, like the wood of a real bow."""
    im = bark()
    for y in range(1, 15):
        for x in range(1, 15):
            far = max(abs(x - 7.5), abs(y - 7.5))
            pale = far > 4.6
            im.putpixel((x, y), mul('ecd7a4' if pale else WOOD, .86 if int(far) % 2 else 1.06) + (255,))
    return im


def needles():
    im, rnd = Image.new('RGBA', (16, 16)), random.Random(11)
    for y in range(16):
        for x in range(16):
            if rnd.random() < .84:
                im.putpixel((x, y), mul(LEAF, rnd.choice((.62, .8, 1, 1, 1.25))) + (255,))
    for x, y in ((3, 4), (11, 2), (7, 9), (13, 12), (2, 13)):
        im.putpixel((x, y), (200, 40, 44, 255))
    return im


MAPLE_BARK, MAPLE_WOOD = '6f6257', 'd08b52'
LEAVES = {'maple_leaves': ('c0392b', '96231d', 'dd6a3c'), 'orange_maple_leaves': ('dd7a24', 'b75a17', 'f0a63c'), 'golden_maple_leaves': ('e0aa2e', 'b98420', 'f4cf5a')}


def maple_bark():
    """Long grey-brown ridges with dark cracks between them."""
    im, rnd = noise(MAPLE_BARK, .07, seed=5), random.Random(8)
    for x in (1, 4, 5, 8, 11, 14):
        wander = x
        for y in range(16):
            if rnd.random() < .22:
                wander = max(0, min(15, wander + rnd.choice((-1, 1))))
            im.putpixel((wander, y), mul(MAPLE_BARK, rnd.choice((.55, .62, .7))) + (255,))
    return im


def end(bark_picture, wood):
    """Year rings with bark around."""
    im = bark_picture.copy()
    for y in range(1, 15):
        for x in range(1, 15):
            far = max(abs(x - 7.5), abs(y - 7.5))
            im.putpixel((x, y), mul(wood, .84 if int(far) % 2 else 1.08) + (255,))
    return im


def stripped(wood, seed):
    im, rnd = noise(wood, .04, seed=seed), random.Random(seed)
    for x in range(16):
        k = rnd.choice((.86, .94, 1, 1.06))
        for y in range(16):
            im.putpixel((x, y), mul(wood, k * rnd.uniform(.97, 1.03)) + (255,))
    return im


def leaves(colours, seed):
    """Bunches of pointed leaves in three shades."""
    im, rnd = Image.new('RGBA', (16, 16)), random.Random(seed)
    for y in range(16):
        for x in range(16):
            if rnd.random() < .8:
                im.putpixel((x, y), mul(colours[rnd.choice((0, 0, 1))], rnd.choice((.8, .92, 1, 1.08))) + (255,))
    for _ in range(9):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, -1)):
            im.putpixel(((x + dx) % 16, (y + dy) % 16), mul(colours[2], 1 if dx == dy == 0 else .9) + (255,))
    return im


def fallen():
    im, rnd = Image.new('RGBA', (16, 16)), random.Random(21)
    for _ in range(19):
        x, y, colour = rnd.randrange(16), rnd.randrange(16), rnd.choice([c[0] for c in LEAVES.values()])
        for dx, dy in rnd.choice((((0, 0), (1, 0), (0, 1)), ((0, 0), (1, 0), (1, 1)), ((0, 0), (0, 1)))):
            im.putpixel(((x + dx) % 16, (y + dy) % 16), mul(colour, rnd.uniform(.8, 1.1)) + (255,))
    return im


def door(wood, top, windows):
    im = noise(wood, .05, seed=6)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y == (0 if top else 15)
            panel = x in (7, 8) or y in (5, 10)
            im.putpixel((x, y), mul(wood, .62 if edge else .8 if panel else 1.05) + (255,))
    if top and windows:
        for x0 in (3, 10):
            for y in range(2, 5):
                for x in range(x0, x0 + 3):
                    im.putpixel((x, y), (0, 0, 0, 0))
    if not top:
        for y in (1, 2):
            im.putpixel((13, y), (60, 58, 56, 255))
    return im


def trapdoor(wood):
    im = planks(wood, seed=9)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                im.putpixel((x, y), mul(wood, .62) + (255,))
            elif x in (4, 5, 10, 11) and y in (4, 5, 10, 11):
                im.putpixel((x, y), (0, 0, 0, 0))
    return im


def door_item(wood):
    canvas = C().rect(4, 1, 11, 14, wood)
    for x, y in ((5, 2), (9, 2), (5, 6), (9, 6), (5, 10), (9, 10)):
        canvas.rect(x, y, x + 1, y + 2, '%02x%02x%02x' % mul(wood, .72))
    return canvas.dots([(10, 9)], '3c3a38').image()


def terrain():
    for name, bark_picture, colour, seed in (('yew', bark(), WOOD, 3), ('maple', maple_bark(), MAPLE_WOOD, 12)):
        save(T, f'block/{name}_log', bark_picture)
        save(T, f'block/{name}_log_top', rings() if name == 'yew' else end(bark_picture, 'dcb07a'))
        save(T, f'block/stripped_{name}_log', stripped(colour, seed))
        save(T, f'block/stripped_{name}_log_top', end(stripped(colour, seed), colour))
        save(T, f'block/{name}_planks', planks(colour, seed=seed))
        save(T, f'block/{name}_door_top', door(colour, True, True))
        save(T, f'block/{name}_door_bottom', door(colour, False, True))
        save(T, f'block/{name}_trapdoor', trapdoor(colour))
        save(T, f'item/{name}_door', door_item(colour))
    save(T, 'block/yew_leaves', needles())
    for i, (name, colours) in enumerate(LEAVES.items()):
        save(T, f'block/{name}', leaves(colours, 30 + i))
    save(T, 'block/fallen_maple_leaves', fallen())
    save(T, 'block/maple_sapling', C().rect(7, 9, 8, 15, MAPLE_BARK).oval(3, 1, 12, 10, 'c0392b').dots([(5, 4), (9, 3), (7, 7), (10, 7)], 'e0aa2e').image(outline=False))
    save(T, 'block/yew_sapling', C().rect(7, 9, 8, 15, BARK).poly([(7, 1), (12, 11), (3, 11)], LEAF).dots([(5, 9), (9, 7), (7, 5)], 'c8282c').image(outline=False))
