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


def terrain():
    save(T, 'block/yew_log', bark())
    save(T, 'block/yew_log_top', rings())
    save(T, 'block/yew_planks', planks(WOOD, seed=3))
    save(T, 'block/yew_leaves', needles())
    save(T, 'block/yew_sapling', C().rect(7, 9, 8, 15, BARK).poly([(7, 1), (12, 11), (3, 11)], LEAF).dots([(5, 9), (9, 7), (7, 5)], 'c8282c').image(outline=False))
