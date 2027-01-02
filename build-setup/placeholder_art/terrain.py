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


WILLOW_BARK, WILLOW_WOOD, WILLOW_LEAF = '756b55', 'b9a878', '8fae5a'


def willow_bark():
    """Deep cracks that cross each other."""
    im, rnd = noise(WILLOW_BARK, .07, seed=15), random.Random(18)
    for x in range(0, 16, 4):
        for y in range(16):
            bend = (y // 4 % 2) * 2
            for at in ((x + bend) % 16, (x - bend + 3) % 16):
                im.putpixel((at, y), mul(WILLOW_BARK, rnd.choice((.55, .64, .72))) + (255,))
    return im


def curtain():
    """Long thin leaves that hang straight down."""
    im, rnd = Image.new('RGBA', (16, 16)), random.Random(19)
    for x in range(16):
        shade, y = rnd.choice((.72, .88, 1, 1.12)), rnd.randrange(3)
        while y < 16:
            for d in range(rnd.randrange(4, 8)):
                if y + d < 16:
                    im.putpixel((x, y + d), mul(WILLOW_LEAF, shade * (1.1 - d * .05)) + (255,))
            y += rnd.randrange(6, 10)
    return im


def clam():
    """White ridges outside, and a soft green and blue part around the pearl."""
    rnd = random.Random(27)
    shell, rim, inside, mantle, pearl = (Image.new('RGBA', (16, 16)) for _ in range(5))
    for y in range(16):
        for x in range(16):
            soft = rnd.uniform(.97, 1.03)
            groove = x % 4 == 3
            shell.putpixel((x, y), mul('cfc8be' if groove else 'efebe3', soft * (.97 if y % 5 == 4 else 1)) + (255,))
            rim.putpixel((x, y), mul('d8d1c6' if (x + y // 2) % 4 == 3 else 'faf8f3', soft) + (255,))
            inside.putpixel((x, y), mul('f3dcdc', soft) + (255,))
            edge = min(x - 2, 13 - x, y - 3, 13 - y)
            mantle.putpixel((x, y), mul('1f6f86' if edge < 2 else '2f9a94' if edge < 4 else '8a5a98', soft * (1.25 if rnd.random() < .12 else 1)) + (255,))
            far = ((x % 4 - 1) ** 2 + (y % 4 - 1) ** 2) ** .5
            pearl.putpixel((x, y), mul('bff5e2', 1.06 - .1 * far) + (255,))
    return {'giant_clam': shell, 'giant_clam_rim': rim, 'giant_clam_inside': inside, 'giant_clam_mantle': mantle, 'giant_clam_pearl': pearl}


def anemone():
    rnd = random.Random(31)
    base, arms = noise('c07ea0', .08, seed=31), Image.new('RGBA', (16, 16))
    for x in range(1, 16, 2):
        high, lean = rnd.randrange(8, 15), rnd.choice((-1, 0, 1))
        for d in range(high):
            at = x + (lean if d > high * .5 else 0)
            colour = 'fbe3ee' if d > high - 3 else 'e6a8c4' if d > high * .5 else 'c07ea0'
            for wide in range(2 if d < high * .4 else 1):
                if 0 <= at + wide < 16:
                    arms.putpixel((at + wide, 15 - d), mul(colour, rnd.uniform(.94, 1.05)) + (255,))
    return base, arms


def seafood():
    """Raw and cooked, in the same shape."""
    def fish(back, belly, mark, long=0):
        return C().poly([(1 - long, 8), (5, 4), (10, 6), (14, 3), (14, 12), (10, 10), (5, 12)], belly).poly([(1 - long, 8), (5, 4), (10, 6), (14, 3), (12, 7), (5, 8)], back).line([(6, 5), (7, 8)], mark).line([(8, 5), (9, 8)], mark).dots([(3, 7)], '14161b')
    def crab(shell, claw):
        return C().line([(2, 13), (4, 9)], claw).line([(13, 13), (11, 9)], claw).line([(1, 10), (4, 8)], claw).line([(14, 10), (11, 8)], claw).oval(3, 5, 12, 12, shell).oval(0, 1, 5, 5, claw).oval(10, 1, 15, 5, claw).dots([(6, 5), (9, 5)], '17141a')
    def lobster(shell, claw):
        return C().line([(9, 9), (14, 14)], shell, 3).poly([(12, 15), (15, 12), (15, 15)], claw).oval(4, 4, 11, 11, shell).oval(0, 3, 4, 9, claw).oval(3, 0, 9, 4, claw).dots([(5, 6), (6, 5)], '12141f')
    cuts = lambda a, b: C().poly([(1, 9), (5, 4), (13, 3), (15, 7), (11, 12), (4, 13)], a).line([(4, 10), (12, 5)], b).line([(6, 12), (13, 7)], b)
    steak = lambda a, b: C().poly([(2, 7), (6, 3), (12, 4), (14, 8), (10, 13), (4, 12)], a).line([(5, 10), (11, 6)], b).oval(9, 8, 11, 10, 'efe3cf')
    return dict(venison=steak('8e2c34', 'b9555a'), cooked_venison=steak('7a4528', '4f2a17'), crab=crab('d9492c', 'ee6b46'), cooked_crab=crab('e8632a', 'ffa35e'), lobster=lobster('34539c', '4d74c4'), cooked_lobster=lobster('c9341f', 'e85a3a'),
                mackerel=fish('2f8f9e', 'c4dbe0', '174a58'), cooked_mackerel=fish('a8743a', 'd9b072', '6b4522'), sea_bass=fish('7d8f92', 'eceee6', '55666b'), cooked_sea_bass=fish('b98a4a', 'e6cb92', '7d5526'),
                tuna=cuts('b8323e', 'e07a80'), cooked_tuna=cuts('b07a52', '8a5636'))


def golden_grass():
    im, rnd = Image.new('RGBA', (16, 16)), random.Random(23)
    for _ in range(15):
        x, high, lean = rnd.randrange(2, 14), rnd.randrange(6, 15), rnd.choice((-1, 0, 0, 1))
        colour = rnd.choice(('d9b455', 'c79d3f', 'e6c977', 'b58c3a'))
        for d in range(high):
            at = x + (lean if d > high * .55 else 0) + (lean if d > high * .85 else 0)
            if 0 <= at < 16:
                im.putpixel((at, 15 - d), mul(colour, .7 + .35 * d / high) + (255,))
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
    for name, bark_picture, colour, seed in (('yew', bark(), WOOD, 3), ('maple', maple_bark(), MAPLE_WOOD, 12), ('willow', willow_bark(), WILLOW_WOOD, 14)):
        save(T, f'block/{name}_log', bark_picture)
        save(T, f'block/{name}_log_top', rings() if name == 'yew' else end(bark_picture, 'dcb07a' if name == 'maple' else 'd3c596'))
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
    save(T, 'block/willow_leaves', curtain())
    save(T, 'block/golden_grass', golden_grass())
    save(T, 'block/willow_sapling', C().rect(7, 8, 8, 15, WILLOW_BARK).oval(4, 1, 11, 7, WILLOW_LEAF).rect(3, 4, 4, 11, WILLOW_LEAF).rect(11, 4, 12, 12, WILLOW_LEAF).rect(6, 6, 6, 10, WILLOW_LEAF).image(outline=False))
    for name, picture in zip(('sea_anemone', 'sea_anemone_tentacles'), anemone()):
        save(T, f'block/{name}', picture)
    for name, picture in seafood().items():
        save(T, f'item/{name}', picture.image())
    for name, picture in clam().items():
        save(T, f'block/{name}', picture)
    save(T, 'block/fallen_maple_leaves', fallen())
    save(T, 'block/maple_sapling', C().rect(7, 9, 8, 15, MAPLE_BARK).oval(3, 1, 12, 10, 'c0392b').dots([(5, 4), (9, 3), (7, 7), (10, 7)], 'e0aa2e').image(outline=False))
    save(T, 'block/yew_sapling', C().rect(7, 9, 8, 15, BARK).poly([(7, 1), (12, 11), (3, 11)], LEAF).dots([(5, 9), (9, 7), (7, 5)], 'c8282c').image(outline=False))
