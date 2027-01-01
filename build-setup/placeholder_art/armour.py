"""Paints the pictures for the armour shapes, and the icons of the Combat mod. Run through make.py.

Every shape is a list of boxes in assets/rhys_combat/armour, and each box has a place in the picture with the same name.
Metal is painted in grey, and the game gives it the colour of the metal. The cape and the lining are also coloured by the game.
"""
import json
import random
import zlib

from PIL import Image

from draw import REPO, Canvas, mix, mul, written

MOD = REPO / 'rhys-combat-mod'
DARK, MIDDLE, LIGHT, SHINE = (107,) * 3, (186,) * 3, (225,) * 3, (255,) * 3
LEATHER_SHELL = ((58, 34, 20), (122, 74, 40), (156, 102, 57), (192, 138, 88))
NOTHING = (0, 0, 0, 0)


def plate(x, y, w, h, colours=(DARK, MIDDLE, LIGHT, SHINE)):
    dark, middle, light, shine = colours
    if w < 2 or h < 2:
        return mix(middle, light, .35)
    if y == 0:
        return light
    if y == h - 1:
        return mix(middle, dark, .25 if h < 4 else .55)
    if h < 4:
        return middle
    if x == 0:
        return mix(middle, light, .5)
    if x == w - 1:
        return mix(middle, dark, .35)
    if w > 6 and h > 6 and x in (1, w - 2) and y in (1, h - 2):
        return dark
    line = (x + y) % 9
    colour = mix(light, shine, .35) if line == 0 and y < h * .7 else light if line == 1 and y < h * .6 else middle
    return mul(colour, 1 - y / h * .08)


def mail(x, y, w, h):
    return mix(MIDDLE, DARK, .75) if (x + y) % 2 else LIGHT if (x + y * 3) % 5 == 0 else mix(MIDDLE, DARK, .15)


def scale(x, y, w, h):
    odd = (x + (y >> 1) % 2) % 2
    return (mix(MIDDLE, DARK, .6) if odd else MIDDLE) if y % 2 else (MIDDLE if odd else LIGHT)


def is_cord(x, y):
    return y % 3 == 2 and x % 2


def lames(x, y, w, h):
    if is_cord(x, y):
        return None
    if y % 3 == 2:
        return mix(MIDDLE, DARK, .7)
    return mul((LIGHT if x % 2 else SHINE) if y % 3 == 0 else (MIDDLE if x % 2 else LIGHT), 1 - y % 3 * .04)


LOOKS = {
    'plate': (plate, .04), 'mail': (mail, .05), 'scale': (scale, .04), 'lames': (lames, .04),
    'cord': (lambda x, y, w, h: (140, 47, 34) if is_cord(x, y) else None, .05),
    'leather': (lambda x, y, w, h: mul((110, 66, 36), 1 - y % 2 * .09), .08),
    'hide': (lambda x, y, w, h: (83, 51, 31), .09),
    'shell': (lambda x, y, w, h: plate(x, y, w, h, LEATHER_SHELL), .05),
    'wood': (lambda x, y, w, h: mul((138, 98, 56), .82 if x % 4 == 3 else 1), .07), 'red': (lambda x, y, w, h: mul((150, 44, 36), .86 if x % 4 == 3 else 1), .06),
    'blue': (lambda x, y, w, h: mul((46, 78, 140), .86 if x % 4 == 3 else 1), .06), 'cream': (lambda x, y, w, h: (226, 218, 198), .05),
    'pelt': (lambda x, y, w, h: mul((176, 138, 94), 1 - y % 3 * .06), .1),
    'shaft': (lambda x, y, w, h: (185, 154, 102), .05), 'feathers': (lambda x, y, w, h: (236, 232, 220), .06),
    'brass': (lambda x, y, w, h: (200, 150, 46) if y else (243, 208, 112), .04),
    'dark': (lambda x, y, w, h: (11, 10, 12), .3),
    'plume': (lambda x, y, w, h: (238, 232, 220), .07),
    'cape_cloth': (lambda x, y, w, h: mul((226, 226, 226), .86 if x % 3 == 0 else 1.06 if x % 3 == 1 else 1), .05),
    'lining': (lambda x, y, w, h: (222, 222, 222), .12),
}


def paint(model, picture):
    shape = json.loads(model.read_text())
    image = Image.new('RGBA', tuple(shape['texture']), NOTHING)
    rnd = random.Random(zlib.crc32(picture.encode()))
    done = set()
    for box in [b for side in ('boxes', 'left', 'right') for b in shape.get(side, [])]:
        u, v = box['uv']
        if (u, v) in done:
            continue
        done.add((u, v))
        w, h, d = (max(1, int(n + .5)) for n in box['size'])
        look, noise = LOOKS[box['look']]
        # The same order as on any Minecraft box: top and bottom, and under them the sides.
        for fu, fv, fw, fh in ((u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)):
            for y in range(fh):
                for x in range(fw):
                    colour = look(x, y, fw, fh)
                    ragged = box['look'] == 'lining' and fh > 1 and y == fh - 1 and rnd.random() < .35
                    if colour and not ragged:
                        image.putpixel((fu + x, fv + y), mul(colour, rnd.uniform(1 - noise, 1 + noise)) + (255,))
    save(image, f'armour/{picture}')


def save(image, name):
    path = MOD / 'placeholder-textures' / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    # The same pink corner as on every other placeholder, but not on what's worn.
    for x, y in ((15, 0), (14, 0), (15, 1)) if name.startswith('item/') and not name.endswith(('_metal', '_clasp')) else ():
        image.putpixel((x, y), (255, 0, 200, 255))
    image.save(path)
    written.append(str(path))


M, L, D, H, S = 'c4c4c4', 'e6e6e6', '8c8c8c', '6e4224', '53331f'
TAN = '9c6639'


def chequered(canvas):
    """Makes everything drawn so far look like chainmail."""
    for x, y in list(canvas.col):
        if (x + y) % 2:
            canvas.col[x, y] = mul(canvas.col[x, y], .55)
    return canvas


def icon(name, canvas, **how):
    save(canvas.image(**how), f'item/{name}')


def two(name, leather, metal):
    """Leather in its own colour, and metal that the game colours."""
    icon(name, leather)
    icon(f'{name}_metal', metal)


def icons():
    c = Canvas()
    for x, y in ((3, 4), (9, 3), (6, 8), (11, 9), (3, 11), (8, 12)):
        c.rect(x, y, x + 2, y + 1, L).rect(x + 1, y + 2, x + 1, y + 3, M)
    icon('rivets', c)
    icon('mail', chequered(Canvas().poly([(3, 3), (12, 2), (13, 12), (9, 13), (4, 12)], M)))
    icon('mail_coif', chequered(Canvas().poly([(5, 2), (10, 2), (13, 6), (13, 13), (2, 13), (2, 6)], M)).erase(5, 6, 10, 10))
    icon('mail_shirt', chequered(Canvas().poly([(4, 2), (11, 2), (12, 5), (12, 14), (3, 14), (3, 5)], M)).erase(7, 2, 8, 3))
    icon('mail_sleeves', chequered(Canvas().poly([(2, 3), (6, 3), (6, 12), (2, 12)], M).poly([(9, 3), (13, 3), (13, 12), (9, 12)], M)))
    icon('mail_gloves', chequered(Canvas().poly([(2, 5), (6, 5), (6, 12), (2, 12)], M).rect(7, 7, 7, 9, M).poly([(10, 5), (14, 5), (14, 12), (10, 12)], M).rect(9, 7, 9, 9, M)))
    icon('mail_leggings', chequered(Canvas().poly([(3, 2), (12, 2), (12, 13), (9, 13), (9, 6), (6, 6), (6, 13), (3, 13)], M)))
    icon('mail_stockings', chequered(Canvas().poly([(3, 3), (6, 3), (6, 13), (1, 13), (1, 11), (3, 11)], M).poly([(9, 3), (12, 3), (12, 11), (14, 11), (14, 13), (9, 13)], M)))

    c = Canvas()
    for x, y in ((2, 2), (8, 3), (4, 9), (10, 10)):
        c.rect(x, y, x + 3, y + 3, M).dots([(x + 1, y + 1)], D)
    icon('plates', c)
    two('rangers_hood', Canvas().poly([(7, 1), (11, 3), (13, 8), (13, 13), (2, 13), (2, 8), (4, 3)], '3f5238').poly([(7, 5), (10, 7), (10, 11), (5, 11), (5, 7)], '141a12'), Canvas().rect(6, 12, 9, 13, L))
    two('brigandine', Canvas().poly([(3, 2), (12, 2), (13, 5), (12, 14), (3, 14), (2, 5)], H).rect(3, 11, 12, 12, S), dots_at([(4, 4), (7, 4), (10, 4), (4, 7), (7, 7), (10, 7), (4, 9), (7, 9), (10, 9)]))
    two('archers_caps', Canvas().oval(1, 4, 7, 11, H).oval(8, 4, 14, 11, H), Canvas().rect(2, 5, 5, 6, L).rect(10, 5, 13, 6, L))
    two('bracers', Canvas().rect(2, 3, 6, 12, H).rect(9, 3, 13, 12, H).rect(2, 4, 6, 4, S).rect(9, 4, 13, 4, S).rect(2, 11, 6, 11, S).rect(9, 11, 13, 11, S), Canvas().rect(3, 6, 5, 9, L).rect(10, 6, 12, 9, L))
    two('plated_trousers', Canvas().poly([(3, 2), (12, 2), (13, 14), (9, 14), (8, 6), (7, 6), (6, 14), (2, 14)], H), Canvas().rect(3, 5, 5, 8, L).rect(10, 5, 12, 8, L).rect(3, 10, 4, 11, M).rect(11, 10, 12, 11, M))
    two('leg_wraps', Canvas().rect(2, 2, 6, 13, H).rect(9, 2, 13, 13, H).rect(2, 4, 6, 4, S).rect(2, 7, 6, 7, S).rect(2, 10, 6, 10, S).rect(9, 4, 13, 4, S).rect(9, 7, 13, 7, S).rect(9, 10, 13, 10, S), Canvas().rect(4, 3, 4, 12, L).rect(11, 3, 11, 12, L))
    two('soft_boots', Canvas().poly([(3, 3), (6, 3), (6, 13), (1, 13), (1, 10), (3, 9)], H).poly([(9, 3), (12, 3), (12, 9), (14, 10), (14, 13), (9, 13)], H).rect(3, 5, 6, 5, S).rect(9, 5, 12, 5, S), Canvas().rect(1, 11, 2, 12, L).rect(13, 11, 14, 12, L))
    two('leather_chestplate', Canvas().poly([(1, 3), (5, 2), (10, 2), (14, 3), (14, 8), (12, 8), (12, 14), (3, 14), (3, 8), (1, 8)], H).erase(7, 2, 8, 3).rect(3, 11, 12, 11, S), Canvas().rect(5, 5, 10, 9, L).rect(1, 3, 3, 4, M).rect(12, 3, 14, 4, M))
    two('leather_leggings', Canvas().poly([(3, 1), (12, 1), (13, 14), (9, 14), (8, 5), (7, 5), (6, 14), (2, 14)], H).rect(3, 2, 12, 2, S), Canvas().rect(3, 4, 5, 7, L).rect(10, 4, 12, 7, L).rect(3, 10, 4, 13, M).rect(11, 10, 12, 13, M))

    icon('cape', Canvas().poly([(5, 2), (10, 2), (13, 14), (2, 14)], 'd8d8d8').line([(6, 5), (5, 13)], 'a8a8a8').line([(9, 5), (10, 13)], 'a8a8a8'))
    icon('cape_clasp', Canvas().rect(7, 2, 8, 3, 'e0b040'))

    # A drawing on a piece of paper for each pattern.
    patterns = {
        'soldiers': lambda c: c.oval(3, 7, 12, 9, '5a4a3a').poly([(5, 7), (6, 4), (9, 4), (10, 7)], '5a4a3a'),
        'northern': lambda c: c.poly([(4, 8), (5, 4), (10, 4), (11, 8)], '4a5a6a').ring(4, 7, 7, 10, '4a5a6a').ring(8, 7, 11, 10, '4a5a6a'),
        'knights': lambda c: c.rect(5, 4, 10, 11, '6a3a3a').rect(6, 6, 9, 6, 'e6d8b0').rect(7, 5, 8, 10, 'c89a30'),
        'heavy_knights': lambda c: c.oval(4, 4, 11, 11, '3a3438').poly([(3, 3), (5, 5), (3, 6)], '3a3438').poly([(12, 3), (10, 5), (12, 6)], '3a3438'),
        'one_shouldered': lambda c: c.rect(5, 4, 10, 11, '7a4a28').line([(5, 4), (10, 11)], '3a2214', 2).oval(9, 3, 12, 6, '5a5a62'),
        'lamellar': lambda c: c.rect(5, 4, 10, 5, '5a5a62').rect(5, 7, 10, 8, '5a5a62').rect(5, 10, 10, 11, '5a5a62').rect(5, 6, 10, 6, '8c2f22').rect(5, 9, 10, 9, '8c2f22'),
        'hardened_leather': lambda c: c.poly([(4, 4), (11, 4), (10, 11), (5, 11)], '9c6639').rect(5, 8, 10, 8, '5a5a62'),
        'grand_masters': lambda c: c.ring(5, 5, 10, 10, 'c8962e').rect(7, 3, 8, 12, 'c8962e').rect(3, 7, 12, 8, 'c8962e'),
    }
    for name, drawing in patterns.items():
        canvas = Canvas().rect(2, 1, 13, 14, 'e6d8b0')
        icon(f'{name}_pattern', drawing(canvas))


def dots_at(points):
    c = Canvas()
    for x, y in points:
        c.rect(x, y, x + 1, y, L)
    return c


def combat_armour():
    models = MOD / 'src/main/resources/assets/rhys_combat/armour'
    for model in sorted(models.glob('*/*.json')):
        paint(model, model.relative_to(models).as_posix()[:-5])
    icons()
