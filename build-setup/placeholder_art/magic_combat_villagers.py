from draw import *
from shapes import *

M, COMBAT, V = 'rhys-magic-and-combat-mod', 'rhys-combat-mod', 'rhys-villagers-mod'
SIX = ('copper', 'bronze', 'iron', 'steel', 'mithril', 'netherite')


def shield(mod, name, base, rim, emblem, shape):
    """Uses the layout of the normal shield: a 12x22 front and back, and a small handle."""
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def paint(side, x, y, w, h):
        if side not in ('front', 'back'):
            return mul(rim, .8)
        dx, dy = abs(x - 5.5) / 6, (y - 10.5) / 11
        if shape == 'round' and dx * dx + dy * dy * 3 > 1:
            return None
        if shape == 'kite' and dy > .1 and dx > 1.12 - dy:
            return None
        edge = x in (0, w - 1) or y in (0, h - 1) or (shape == 'round' and dx * dx + dy * dy * 3 > .72) or (shape == 'kite' and dy > .1 and dx > .9 - dy)
        if edge:
            return mul(rim, 1)
        if side == 'back':
            return mul(DARK_WOOD, 1.1 if x % 3 else .8)
        return emblem(x, y) or mul(base, 1.08 if x < 6 else .95)
    box(im, 0, 0, 12, 22, 1, paint)
    box(im, 26, 0, 2, 6, 6, lambda *a: mul(DARK_WOOD, 1))
    save(mod, f'entity/shield/{name}', im)


def flying(mod, path, head, fletching, short=False):
    """The layout of a flying arrow: the side view on top, and the feathers seen from behind below it."""
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    end = 11 if short else 16
    for x in range(0, end):
        im.putpixel((x, 2), rgb('b99a66') + (255,))
    for x, y in ((end - 1, 2), (end - 2, 1), (end - 2, 2), (end - 2, 3), (end - 3, 1), (end - 3, 3)):
        im.putpixel((x, y), rgb(head) + (255,))
    for x in range(0, 4):
        for y in (0, 1, 3, 4):
            im.putpixel((x, y), rgb(fletching) + (255,))
    for i in range(5):
        im.putpixel((i, 5 + i), rgb(fletching) + (255,))
        im.putpixel((4 - i, 5 + i), rgb(fletching) + (255,))
    save(mod, path, im)


def bar(mod, name, c):
    """A long bar like the XP bar, empty and full."""
    for part, k in (('background', .28), ('progress', 1)):
        im = Image.new('RGBA', (182, 5))
        for x in range(182):
            for y in range(5):
                im.putpixel((x, y), mul(c, k * (.55 if y in (0, 4) or x in (0, 181) else 1.25 if y == 1 else 1)) + (255,))
        save(mod, f'gui/sprites/hud/{name}_bar_{part}', im)


def archery():
    """Bows, arrows and quivers, for the Combat mod."""
    bows = dict(crude_bow=('8a6a44', 'c2aa6b', 0, False, None), hunting_bow=('a5682e', 'e6dcc2', 0, False, None), longbow=('9a7038', 'e6dcc2', 1, False, None),
                recurve_bow=('6b3420', 'f4f4f4', 0, True, 'e8dcc0'), warbow=('b8884a', 'f4f4f4', 2, False, '3b2a1c'))
    for n, (w, s, size, rec, tips) in bows.items():
        for pull in range(4):
            save(COMBAT, f'item/{n}' + (f'_pulling_{pull - 1}' if pull else ''), bow(w, s, pull, size, rec, tips).image())
    save(COMBAT, 'item/sinew', C().line([(3, 13), (6, 7), (12, 3)], 'e8c8b0', 2).line([(6, 13), (9, 8), (13, 6)], 'd8a890').image())
    save(COMBAT, 'item/sinew_string', coil('e8cdb4').image())
    save(COMBAT, 'item/silk_string', coil('f4f4f8').image())
    save(COMBAT, 'item/bow_grip', C().rect(5, 3, 10, 12, 'e0a39a').line([(5, 5), (10, 4)], 'a86a5c').line([(5, 8), (10, 7)], 'a86a5c').line([(5, 11), (10, 10)], 'a86a5c').image())
    save(COMBAT, 'item/arrow_shaft', C().line([(3, 13), (13, 3)], 'b99a66').image())
    save(COMBAT, 'item/feather_fletching', C().poly([(3, 12), (5, 6), (11, 2), (12, 4), (9, 9), (5, 12)], 'f2efe6').line([(3, 13), (11, 4)], 'b99a66').image())
    save(COMBAT, 'item/parchment_fletching', C().poly([(3, 11), (6, 5), (12, 3), (10, 9), (5, 12)], 'dcc48e').line([(3, 13), (11, 4)], '9a7c4a').image())
    save(COMBAT, 'item/dried_sinew', C().line([(4, 13), (7, 7), (12, 3)], 'b98a5c').line([(7, 13), (10, 8), (13, 6)], '9c7044').image())
    save(COMBAT, 'item/flint_arrowhead', HEADS['flint']().image())
    for n in ('hunting', 'bodkin', 'fire'):
        save(COMBAT, f'item/{n}_arrowhead', HEADS[n]().image())
        save(COMBAT, f'item/{n}_arrow', arrow(HEAD_COLOURS[n]).image())
        flying(COMBAT, f'entity/projectiles/{n}_arrow', HEAD_COLOURS[n], 'ece8dc')
    for n, c, wide in (('small_quiver', 'b08a5e', 0), ('large_quiver', '8a4f2a', 1)):
        q = C().line([(5, 5), (4, 1)], 'b99a66').line([(8, 5), (9, 1)], 'b99a66').line([(11, 5), (12, 2)], 'b99a66').dots([(4, 1), (9, 1), (12, 2), (5, 2), (8, 2)], 'f2efe6')
        save(COMBAT, f'item/{n}', q.poly([(4 - wide, 5), (11 + wide, 5), (10, 14), (5, 14)], c).line([(4, 7), (11, 7)], mul(c, .65)).image())
    save(COMBAT, 'item/two_handed_sword', C().line([(6, 9), (14, 1)], 'e2e2e2', 3).line([(7, 8), (13, 2)], 'ffffff').image())
    save(COMBAT, 'item/two_handed_sword_hilt', C().line([(1, 14), (6, 9)], DARK_WOOD, 2).line([(3, 6), (9, 12)], 'd9b84a', 1).dots([(1, 14)], 'd9b84a').image())
    save(COMBAT, 'item/spear', C().poly([(10, 3), (14, 1), (12, 5), (11, 6), (9, 4)], 'dcdcdc').image())
    save(COMBAT, 'item/spear_shaft', C().line([(1, 14), (10, 5)], WOOD, 1).image())
    save(COMBAT, 'item/battle_axe', C().poly([(8, 2), (13, 7), (12, 9), (8, 8), (6, 5), (5, 3)], 'dcdcdc').line([(5, 2), (8, 1)], 'ffffff').line([(13, 8), (14, 6)], 'ffffff').image())
    save(COMBAT, 'item/battle_axe_handle', C().line([(1, 14), (13, 2)], DARK_WOOD, 2).image())
    bar(COMBAT, 'stamina', 'e0b030')
    save(COMBAT, 'item/empty_slot_quiver', C().line([(5, 5), (4, 2)], '555555').line([(10, 5), (11, 2)], '555555').line([(4, 5), (11, 5), (10, 13), (5, 13), (4, 5)], '555555').image())


def combat():
    for m in SIX:
        for n, f in dict(dagger=dagger).items():
            save(M, f'item/{m}_{n}', f(METALS[m]).image())
    shield(M, 'round_shield', 'a8402f', '9aa0a6', lambda x, y: mul('d9c48a', 1) if abs(x - 5.5) < 1.6 and abs(y - 10.5) < 2 else (mul('e6dcc2', 1) if (x < 6) == (y < 11) else None), 'round')
    shield(M, 'kite_shield', '2f5aa8', 'd9b84a', lambda x, y: mul('e8e4d8', 1) if x in (5, 6) or y in (7, 8) else None, 'kite')
    shield(M, 'tower_shield', '7a5a36', '6a6e74', lambda x, y: mul('6a6e74', 1.1) if y in (5, 16) else (mul('b03028', 1) if 3 < x < 8 and 8 < y < 13 else None), 'tower')
    for n, w, limb, small in (('light_crossbow', 'a5682e', '8a5a2a', 0), ('hand_crossbow', '8a5a2a', 'b98a3c', 1), ('heavy_crossbow', '5f4124', '7f8a98', 0)):
        for pull, suffix in ((0, ''), (1, '_pulling_0'), (2, '_pulling_1'), (3, '_pulling_2'), (3, '_loaded')):
            save(M, f'item/{n}{suffix}', crossbow(w, limb, pull, suffix == '_loaded', small).image())
    save(M, 'item/bolt_shaft', C().line([(5, 11), (11, 5)], 'a5824e', 2).image())
    save(M, 'item/bolt_fletching', C().poly([(4, 10), (7, 5), (11, 4), (10, 8), (6, 11)], 'a5683a').image())
    for n, f in HEADS.items():
        save(M, f'item/{n}_bolt', arrow(HEAD_COLOURS[n], 'a5683a', short=True).image())
        flying(M, f'entity/projectiles/{n}_bolt', HEAD_COLOURS[n], 'a5683a', short=True)
    for n in ('shield_bash', 'shield_charge', 'heavy_strike'):
        save(M, f'gui/sprites/ability/{n}', badge('8a6a3a', GLYPHS[n]))


# ---- spell icons: one frame per element, with a glyph on top

def poly(*groups):
    """groups: (kind, args...) drawn in the light colour unless a colour name is given last."""
    return groups


GLYPHS = {
    'shield_bash': [('poly', [(4, 3), (9, 3), (9, 9), (6, 12), (4, 9)]), ('line', [(11, 5), (13, 3)]), ('line', [(11, 8), (13, 8)]), ('line', [(11, 11), (13, 13)])],
    'shield_charge': [('poly', [(8, 3), (13, 3), (13, 9), (10, 12), (8, 9)]), ('line', [(2, 5), (6, 5)]), ('line', [(3, 8), (6, 8)]), ('line', [(2, 11), (6, 11)])],
    'heavy_strike': [('line', [(4, 11), (11, 4)], 2), ('arc', 2, 2, 13, 13, 0, 100), ('dots', [(12, 12), (13, 9), (9, 13)])],
    'bolt': [('oval', 8, 3, 12, 7), ('line', [(3, 12), (8, 7)], 2), ('dots', [(3, 8), (7, 12)])],
    'flame': [('poly', [(8, 2), (12, 8), (10, 13), (5, 13), (3, 9), (6, 7)]), ('poly', [(8, 8), (9, 12), (6, 12)], 'dark')],
    'burst': [('oval', 5, 5, 10, 10), ('line', [(7, 1), (7, 3)]), ('line', [(7, 12), (7, 14)]), ('line', [(1, 7), (3, 7)]), ('line', [(12, 7), (14, 7)]), ('dots', [(3, 3), (12, 3), (3, 12), (12, 12)])],
    'ring': [('ring', 2, 2, 13, 13), ('ring', 5, 5, 10, 10)],
    'cone': [('poly', [(3, 7), (12, 2), (12, 13), (3, 8)]), ('line', [(6, 7), (12, 5)], 1, 'dark'), ('line', [(6, 8), (12, 10)], 1, 'dark')],
    'spray': [('ring', 2, 5, 6, 10), ('line', [(7, 7), (13, 3)]), ('line', [(7, 7), (13, 7)]), ('line', [(7, 8), (13, 12)])],
    'ground': [('line', [(2, 12), (13, 12)], 2), ('line', [(4, 11), (4, 7)]), ('line', [(7, 11), (7, 5)]), ('line', [(10, 11), (10, 7)]), ('dots', [(4, 5), (7, 3), (10, 5)])],
    'wall': [('rect', 2, 4, 13, 12), ('line', [(2, 8), (13, 8)], 1, 'dark'), ('line', [(6, 4), (6, 8)], 1, 'dark'), ('line', [(9, 8), (9, 12)], 1, 'dark')],
    'spark': [('line', [(7, 2), (7, 13)]), ('line', [(2, 7), (13, 7)]), ('rect', 6, 6, 8, 8)],
    'sun': [('oval', 4, 4, 11, 11), ('dots', [(7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (14, 7), (2, 2), (13, 2), (2, 13), (13, 13)])],
    'shield': [('poly', [(3, 3), (12, 3), (12, 8), (8, 13), (7, 13), (3, 8)]), ('line', [(7, 4), (7, 11)], 1, 'dark')],
    'boot': [('poly', [(4, 2), (8, 2), (8, 8), (13, 10), (13, 12), (4, 12)])],
    'bird': [('poly', [(7, 4), (13, 2), (10, 8), (8, 13), (6, 8), (2, 2)]), ('dots', [(7, 3)])],
    'heart': [('poly', [(2, 5), (4, 3), (6, 3), (7, 5), (9, 3), (11, 3), (13, 5), (13, 7), (8, 13), (7, 13), (2, 7)])],
    'swirl': [('arc', 2, 2, 13, 13, 0, 270), ('arc', 5, 5, 10, 10, 90, 360)],
    'swirl_in': [('arc', 2, 2, 13, 13, 90, 360), ('oval', 6, 6, 9, 9), ('dots', [(4, 10), (11, 5)])],
    'meteor': [('oval', 2, 7, 8, 13), ('line', [(8, 7), (13, 2)], 2), ('line', [(5, 5), (8, 2)]), ('line', [(10, 10), (13, 7)])],
    'cloud': [('oval', 2, 5, 8, 11), ('oval', 6, 3, 12, 11), ('rect', 4, 9, 12, 11)],
    'spikes': [('ring', 4, 4, 11, 11), ('line', [(7, 1), (7, 4)]), ('line', [(7, 11), (7, 14)]), ('line', [(1, 7), (4, 7)]), ('line', [(11, 7), (14, 7)]), ('dots', [(3, 3), (12, 12), (12, 3), (3, 12)])],
    'dash': [('poly', [(8, 3), (13, 7), (8, 12)]), ('line', [(2, 5), (7, 5)]), ('line', [(1, 8), (8, 8)]), ('line', [(2, 11), (7, 11)])],
    'sword': [('line', [(5, 10), (12, 3)], 2), ('line', [(3, 8), (7, 12)]), ('line', [(2, 13), (4, 11)])],
    'swords': [('line', [(3, 12), (12, 3)]), ('line', [(3, 3), (12, 12)]), ('line', [(2, 10), (5, 13)]), ('line', [(10, 13), (13, 10)])],
    'hand': [('rect', 4, 7, 11, 13), ('line', [(4, 7), (4, 4)]), ('line', [(6, 7), (6, 2)]), ('line', [(8, 7), (8, 2)]), ('line', [(10, 7), (10, 3)]), ('line', [(12, 9), (13, 7)])],
    'drop': [('poly', [(7, 2), (8, 2), (12, 8), (11, 12), (8, 13), (4, 12), (3, 8)])],
    'drops': [('poly', [(4, 2), (6, 6), (4, 8), (2, 6)]), ('poly', [(10, 3), (12, 7), (10, 9), (8, 7)]), ('poly', [(6, 8), (8, 12), (6, 14), (4, 12)])],
    'wave': [('arc', 1, 4, 8, 11, 180, 360, 2), ('arc', 7, 4, 14, 11, 180, 360, 2), ('line', [(1, 12), (14, 12)], 2)],
    'orb': [('oval', 2, 2, 13, 13), ('arc', 4, 4, 11, 11, 180, 300, 1, 'dark'), ('dots', [(8, 8)], 'dark')],
    'trident': [('line', [(7, 3), (7, 14)]), ('line', [(3, 3), (3, 7)]), ('line', [(11, 3), (11, 7)]), ('line', [(3, 7), (11, 7)])],
    'rain': [('oval', 3, 2, 12, 7), ('line', [(4, 9), (3, 12)]), ('line', [(8, 9), (7, 13)]), ('line', [(12, 9), (11, 12)])],
    'storm': [('oval', 2, 1, 13, 6), ('poly', [(8, 6), (5, 10), (8, 10), (6, 14), (11, 8), (8, 8), (10, 6)])],
    'fish': [('oval', 3, 4, 11, 11), ('poly', [(10, 7), (14, 4), (14, 11)]), ('dots', [(5, 6)], 'dark')],
    'bubble': [('ring', 2, 5, 9, 12), ('ring', 9, 2, 13, 6), ('dots', [(11, 10), (12, 12)])],
    'steps': [('line', [(1, 12), (14, 12)]), ('line', [(3, 10), (6, 10)], 2), ('line', [(9, 7), (12, 7)], 2)],
    'cup': [('poly', [(3, 4), (12, 4), (10, 13), (5, 13)]), ('line', [(5, 7), (10, 7)], 1, 'dark')],
    'crops': [('line', [(3, 13), (3, 5)]), ('line', [(7, 13), (7, 3)]), ('line', [(11, 13), (11, 5)]), ('dots', [(2, 6), (4, 7), (6, 4), (8, 5), (10, 6), (12, 7), (2, 9), (8, 8), (12, 10)])],
    'shards': [('poly', [(7, 8), (12, 1), (9, 9)]), ('poly', [(6, 9), (2, 3), (5, 10)]), ('poly', [(8, 10), (14, 9), (8, 12)])],
    'snow': [('line', [(7, 1), (7, 13)]), ('line', [(1, 7), (13, 7)]), ('line', [(3, 3), (11, 11)]), ('line', [(11, 3), (3, 11)])],
    'cube': [('poly', [(7, 2), (13, 5), (13, 10), (7, 13), (2, 10), (2, 5)]), ('line', [(2, 5), (7, 7), (13, 5)], 1, 'dark'), ('line', [(7, 7), (7, 13)], 1, 'dark')],
    'bridge': [('arc', 2, 5, 13, 16, 180, 360, 2), ('line', [(1, 6), (14, 6)], 2)],
    'chest': [('rect', 2, 4, 13, 12), ('line', [(2, 7), (13, 7)], 1, 'dark'), ('rect', 7, 6, 8, 9, 'dark')],
    'tsunami': [('poly', [(1, 13), (1, 8), (5, 3), (10, 2), (13, 5), (12, 8), (10, 6), (8, 8), (10, 13)]), ('line', [(1, 14), (14, 14)])],
    'gust': [('line', [(2, 5), (10, 5)]), ('arc', 8, 1, 13, 6, 270, 90), ('line', [(1, 8), (12, 8)]), ('line', [(3, 11), (9, 11)]), ('arc', 7, 10, 11, 14, 270, 90)],
    'arrows_in': [('line', [(1, 7), (5, 7)]), ('dots', [(4, 6), (4, 8)]), ('line', [(10, 7), (14, 7)]), ('dots', [(11, 6), (11, 8)]), ('line', [(7, 1), (7, 4)]), ('line', [(7, 11), (7, 14)]), ('oval', 6, 6, 9, 9)],
    'deflect': [('line', [(2, 2), (7, 7)]), ('line', [(7, 7), (3, 13)]), ('line', [(10, 2), (10, 13)], 2), ('dots', [(3, 11), (5, 13)])],
    'lightning': [('poly', [(9, 1), (4, 8), (7, 8), (5, 14), (12, 6), (8, 6), (11, 1)])],
    'up': [('poly', [(7, 2), (12, 7), (9, 7), (9, 13), (6, 13), (6, 7), (3, 7)])],
    'feather': [('poly', [(12, 2), (12, 6), (7, 11), (4, 11), (4, 8), (8, 3)]), ('line', [(2, 13), (10, 5)], 1, 'dark')],
    'wings': [('poly', [(7, 5), (2, 2), (1, 8), (6, 11)]), ('poly', [(8, 5), (13, 2), (14, 8), (9, 11)])],
    'windmill': [('poly', [(7, 7), (4, 1), (8, 2)]), ('poly', [(8, 7), (14, 4), (13, 8)]), ('poly', [(8, 8), (11, 14), (7, 13)]), ('poly', [(7, 8), (1, 11), (2, 7)])],
    'slash': [('arc', 1, 1, 13, 13, 270, 60, 2), ('arc', -2, 4, 9, 14, 270, 50, 1)],
    'chain_bolt': [('line', [(2, 3), (6, 6), (5, 9), (10, 11), (13, 13)]), ('oval', 1, 2, 3, 4), ('oval', 4, 7, 6, 9), ('oval', 12, 12, 14, 14), ('line', [(6, 6), (12, 3)]), ('oval', 11, 2, 13, 4)],
    'no_air': [('ring', 2, 2, 13, 13), ('line', [(4, 11), (11, 4)], 2)],
    'tornado': [('line', [(2, 3), (13, 3)], 2), ('line', [(4, 6), (12, 6)]), ('line', [(5, 8), (11, 8)]), ('line', [(6, 10), (9, 10)]), ('line', [(7, 12), (8, 13)])],
    'bow': [('arc', 1, 2, 11, 13, 270, 90), ('line', [(6, 2), (6, 13)]), ('line', [(3, 7), (13, 7)]), ('dots', [(12, 6), (12, 8)])],
    'ear': [('arc', 3, 2, 10, 9, 160, 20, 2), ('line', [(10, 6), (8, 10), (7, 13)], 2), ('dots', [(12, 4), (13, 7), (12, 10)])],
    'down_soft': [('line', [(3, 13), (12, 13)], 2), ('poly', [(7, 10), (3, 6), (6, 6), (6, 2), (9, 2), (9, 6), (11, 6)])],
    'thorn': [('poly', [(2, 13), (6, 6), (13, 2), (9, 9)]), ('dots', [(3, 7), (8, 12)])],
    'leaf': [('poly', [(3, 12), (3, 6), (7, 2), (13, 2), (13, 7), (9, 12)]), ('line', [(2, 13), (11, 4)], 1, 'dark')],
    'paw': [('oval', 4, 7, 11, 13), ('oval', 2, 4, 4, 7), ('oval', 5, 1, 7, 5), ('oval', 9, 1, 11, 5), ('oval', 12, 4, 14, 7)],
    'food': [('oval', 3, 5, 12, 13), ('line', [(8, 5), (9, 2)]), ('dots', [(6, 8), (6, 9), (7, 7)], 'dark')],
    'bugs': [('dots', [(3, 4), (4, 4), (9, 2), (10, 2), (12, 7), (13, 7), (5, 9), (6, 9), (10, 12), (11, 12), (2, 12), (3, 12), (7, 6), (8, 6)])],
    'roots': [('line', [(7, 1), (7, 6)], 2), ('line', [(7, 6), (2, 13)]), ('line', [(7, 6), (6, 14)]), ('line', [(8, 6), (10, 13)]), ('line', [(8, 6), (13, 11)])],
    'bee': [('oval', 3, 5, 12, 11), ('line', [(6, 5), (6, 11)], 1, 'dark'), ('line', [(9, 5), (9, 11)], 1, 'dark'), ('oval', 5, 1, 7, 4), ('oval', 8, 1, 10, 4)],
    'mushroom': [('poly', [(2, 8), (4, 4), (7, 2), (10, 3), (13, 8)]), ('rect', 6, 9, 9, 13), ('dots', [(5, 6), (9, 5)], 'dark')],
    'whip': [('line', [(2, 13), (5, 8), (9, 9), (12, 5), (10, 2)], 2), ('dots', [(4, 7), (11, 9)])],
    'seed': [('oval', 5, 6, 10, 13), ('line', [(7, 6), (7, 3)]), ('poly', [(7, 3), (11, 1), (10, 4)])],
    'tree': [('oval', 2, 1, 13, 9), ('rect', 7, 9, 8, 14)],
    'eye_shut': [('arc', 1, 1, 14, 10, 10, 170, 2), ('line', [(3, 10), (2, 12)]), ('line', [(7, 11), (7, 13)]), ('line', [(11, 10), (12, 12)])],
    'flower': [('oval', 5, 1, 9, 5), ('oval', 1, 4, 5, 8), ('oval', 9, 4, 13, 8), ('oval', 3, 7, 7, 11), ('oval', 7, 7, 11, 11), ('rect', 6, 5, 8, 7, 'dark'), ('line', [(7, 11), (7, 14)])],
    'cleanse': [('poly', [(7, 1), (9, 5), (13, 7), (9, 9), (7, 13), (5, 9), (1, 7), (5, 5)])],
    'forest_heart': [('ring', 1, 1, 14, 14), ('poly', [(4, 6), (6, 4), (7, 6), (9, 4), (11, 6), (11, 7), (8, 11), (7, 11), (4, 7)])],
    'mark': [('ring', 3, 3, 12, 12), ('line', [(7, 1), (7, 5)]), ('line', [(7, 10), (7, 14)]), ('line', [(1, 7), (5, 7)]), ('line', [(10, 7), (14, 7)])],
    'snail': [('ring', 5, 3, 12, 10), ('oval', 7, 5, 10, 8), ('line', [(1, 11), (13, 11)], 2), ('line', [(2, 10), (2, 7)])],
    'spread': [('oval', 6, 6, 9, 9), ('oval', 2, 2, 4, 4), ('oval', 11, 2, 13, 4), ('oval', 2, 11, 4, 13), ('oval', 11, 11, 13, 13), ('line', [(4, 4), (6, 6)]), ('line', [(11, 4), (9, 6)]), ('line', [(4, 11), (6, 9)]), ('line', [(11, 11), (9, 9)])],
    'skull': [('oval', 2, 1, 13, 10), ('rect', 5, 10, 10, 13), ('rect', 4, 5, 6, 7, 'dark'), ('rect', 9, 5, 11, 7, 'dark'), ('line', [(7, 11), (7, 13)], 1, 'dark')],
    'scream': [('oval', 2, 1, 13, 14), ('dots', [(5, 5), (10, 5), (5, 6), (10, 6)], 'dark'), ('oval', 6, 8, 9, 12, 'dark')],
    'down': [('poly', [(7, 13), (12, 8), (9, 8), (9, 2), (6, 2), (6, 8), (3, 8)])],
    'eye_cross': [('oval', 1, 4, 14, 11), ('oval', 6, 6, 9, 9, 'dark'), ('line', [(2, 13), (13, 2)], 2, 'dark')],
    'mirror': [('ring', 3, 1, 12, 10, 2), ('line', [(7, 10), (7, 14)], 2), ('line', [(6, 6), (9, 3)])],
    'links': [('ring', 1, 4, 7, 10), ('ring', 7, 4, 13, 10), ('line', [(5, 7), (9, 7)])],
    'heart_cross': [('poly', [(2, 5), (4, 3), (6, 3), (7, 5), (9, 3), (11, 3), (13, 5), (13, 7), (8, 13), (7, 13), (2, 7)]), ('line', [(3, 3), (12, 12)], 2, 'dark')],
    'drain': [('oval', 1, 1, 6, 6), ('line', [(6, 6), (9, 9)]), ('poly', [(13, 13), (7, 12), (12, 7)])],
    'doom': [('ring', 1, 1, 14, 14), ('line', [(7, 7), (7, 3)]), ('line', [(7, 7), (10, 9)]), ('dots', [(7, 12), (3, 7), (12, 7)])],
    'needles': [('ring', 2, 1, 13, 5), ('line', [(4, 7), (4, 11)]), ('line', [(7, 8), (7, 13)]), ('line', [(10, 7), (10, 11)])],
    'hole': [('oval', 4, 4, 11, 11, 'dark'), ('arc', 1, 3, 14, 12, 0, 360), ('dots', [(2, 2), (13, 13), (12, 2)])],
    'portal': [('ring', 4, 1, 11, 14, 2), ('oval', 6, 4, 9, 11, 'dark')],
    'swap': [('line', [(2, 5), (12, 5)]), ('dots', [(11, 4), (11, 6), (10, 3), (10, 7)]), ('line', [(3, 10), (13, 10)]), ('dots', [(4, 9), (4, 11), (5, 8), (5, 12)])],
    'ghost': [('poly', [(3, 13), (3, 5), (6, 2), (9, 2), (12, 5), (12, 13), (10, 11), (8, 13), (6, 11)]), ('dots', [(6, 6), (9, 6)], 'dark')],
    'field': [('poly', [(7, 1), (13, 7), (7, 13), (1, 7)]), ('oval', 5, 5, 10, 10, 'dark'), ('dots', [(7, 7), (8, 8)])],
    'fang': [('line', [(2, 3), (13, 3)], 2), ('poly', [(3, 4), (6, 4), (5, 12)]), ('poly', [(9, 4), (12, 4), (10, 12)])],
    'cage': [('line', [(2, 2), (13, 2)], 2), ('line', [(2, 13), (13, 13)], 2), ('line', [(3, 3), (3, 12)]), ('line', [(7, 3), (7, 12)]), ('line', [(11, 3), (11, 12)])],
    'puppet': [('line', [(3, 1), (12, 1)]), ('line', [(4, 1), (5, 6)]), ('line', [(11, 1), (10, 6)]), ('oval', 6, 4, 9, 7), ('rect', 6, 8, 9, 11), ('line', [(6, 12), (5, 14)]), ('line', [(9, 12), (10, 14)])],
    'bat': [('poly', [(7, 5), (10, 3), (14, 5), (13, 9), (10, 8), (8, 11), (7, 11), (5, 8), (2, 9), (1, 5), (5, 3)]), ('dots', [(6, 6), (9, 6)], 'dark')],
    'sink': [('line', [(1, 9), (14, 9)], 2), ('poly', [(7, 7), (4, 3), (11, 3)]), ('arc', 3, 9, 12, 14, 0, 180)],
    'nose': [('oval', 1, 4, 14, 11), ('oval', 5, 5, 10, 10, 'dark'), ('dots', [(7, 7), (8, 7)])],
    'give': [('poly', [(4, 3), (6, 3), (7, 4), (9, 3), (11, 3), (12, 5), (8, 9), (7, 9), (3, 5)]), ('line', [(2, 12), (13, 12)], 2)],
    'pact': [('oval', 1, 3, 6, 8), ('oval', 9, 3, 14, 8), ('line', [(3, 8), (7, 13), (12, 8)])],
    'rise': [('oval', 5, 1, 10, 6), ('rect', 5, 7, 10, 10), ('line', [(1, 12), (14, 12)], 2), ('dots', [(2, 8), (13, 8), (3, 5), (12, 5)])],
    'nugget': [('poly', [(4, 5), (9, 3), (12, 6), (11, 10), (6, 12), (3, 9)]), ('line', [(5, 6), (9, 5)], 1, 'dark')],
}
GLYPH_USED = set()


def badge(c, glyph):
    v = Canvas()
    back = frame(noise(mul(c, .45), .06), mul(c, .8))
    light, dark = mix(c, 'ffffff', .55), mul(c, .3)
    for g in glyph:
        g = list(g)
        color = light
        if g[-1] == 'dark':
            color = dark
            g.pop()
        kind, args = g[0], g[1:]
        if kind == 'line':
            v.line(args[0], color, *args[1:])
        elif kind in ('poly', 'dots'):
            getattr(v, kind)(args[0], color)
        elif kind == 'arc':
            v.arc(*args[:6], color, *args[6:])
        elif kind == 'ring':
            v.ring(*args[:4], color, *args[4:])
        else:
            getattr(v, kind)(*args, color)
    return v.image(outline=False, background=back)


ELEMENT = dict(fire='e8622a', water='3f8fe0', air='a8c8d8', nature='5fae3a', curses='8a4ac8', blood='c0283a')
SPELLS = dict(
    fire='firebolt:bolt fireball:burst fire_spray:spray combustion:flame flame_wave:cone ring_of_fire:ring burning_ground:ground ignite:spark warmth:sun fireproof:shield lava_walker:steps phoenix:bird '
         'healing_flames:heart extinguish:swirl_in backdraft:arrows_in heat_burst:spikes meteor:meteor fire_wall:wall smoke_screen:cloud molten_skin:hand flame_dash:dash flaming_weapons:swords smelting_touch:nugget',
    water='waterbolt:bolt submerge:drop whirling_water:orb wave:wave trident_strike:trident rainstorm:rain water_mobs:fish water_breathing:bubble water_walking:steps summon_water:cup water_the_fields:crops tsunami:tsunami '
          'ice_shards:shards deep_freeze:cube blizzard:snow ice_wall:wall frost_ground:ground frost_armour:shield ice_bridge:bridge cold_storage:chest',
    air='gust:gust pull:arrows_in deflect:deflect lightning:lightning storm:storm high_jump:up slow_falling:feather dash:dash glide:wings clear_weather:sun wind_power:windmill '
        'air_slash:slash chain_lightning:chain_bolt thunderclap:burst vacuum:no_air updraft:swirl wind_wall:wall tornado:tornado tailwind:boot swift_shot:bow safe_landing:down_soft listening_wind:ear',
    nature='thorn_shot:thorn nurture:crops animal_friend:paw eating_restores_mana:food firefly_swarm:bugs root:roots thorny_ground:ground targeted_heal:heart magic_seeds:seed heart_of_the_forest:forest_heart '
           'bee_swarm:bee spore_cloud:mushroom vine_whip:whip leech_seed:drain bark_skin:shield thorn_armour:spikes camouflage:eye_shut healing_blossom:flower cleanse:cleanse call_of_the_wild:fang tree_walk:tree',
    curses='hex:mark slow:snail plague:spread dread:scream wither_field:skull heavy_air:down blindness:eye_cross turn_on_each_other:swords mirror:mirror shared_pain:links unhealing:heart_cross mana_drain:drain doom:doom '
           'mana_rain:needles black_hole_trap:hole void_step:portal swap:swap phase:ghost disintegrate:sword self_curse:spikes void_pocket:chest bounded_field:field',
    blood='blood_clot:drop drain:drain paralysis:hand blood_strike:dash blood_wave:wave blood_blade:sword boil:bubble leeches:drops blood_cage:cage thrall:puppet bat_form:bat invisibility:ghost sink:sink frenzy:boot '
          'blood_scent:nose transfusion:give healing_bite:fang blood_pact:pact necromancy:rise',
)
EFFECTS = dict(
    fire=('fire_projectile', 'flame_ring', 'ember', 'smoke', 'heat_glow'), water=('water_projectile', 'splash', 'foam', 'snowflake', 'frost', 'soaked'),
    air=('wind', 'spark', 'wind_blade', 'lightning'), nature=('thorn', 'firefly', 'bee', 'spore', 'vine', 'healing_leaf'),
    curses=('curse_projectile', 'curse_mark', 'void', 'mana_needle', 'doom_ring'), blood=('blood_projectile', 'blood_drop', 'blood_mist', 'leech'),
)
EFFECT_GLYPH = dict(
    fire_projectile='orb', flame_ring='ring', ember='spark', smoke='cloud', heat_glow='sun', water_projectile='orb', splash='burst', foam='bubble', snowflake='snow', frost='shards', soaked='drops',
    wind='gust', spark='cleanse', wind_blade='slash', lightning='lightning', thorn='thorn', firefly='bugs', bee='bee', spore='spread', vine='whip', healing_leaf='leaf',
    curse_projectile='orb', curse_mark='mark', void='hole', mana_needle='needles', doom_ring='doom', blood_projectile='orb', blood_drop='drop', blood_mist='cloud', leech='whip')


def effect(c, glyph):
    """The same glyph without a frame, half see-through, for things that fly through the air."""
    im, back = badge(c, glyph), frame(noise(mul(c, .45), .06), mul(c, .8))
    out = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y)) != back.getpixel((x, y)):
                out.putpixel((x, y), im.getpixel((x, y))[:3] + (225,))
    return out


def panel(w=256, h=256, c='3a3148', trim='c9a84a'):
    im = frame(noise(c, .05, w, h), trim, 3)
    return im


def magic():
    top = lambda c: planks(c, 4, 21)
    save(M, 'block/research_desk_top', over(top('4a3350'), C().rect(2, 3, 8, 11, 'e6d9b0').line([(3, 5), (7, 5)], '6b5535').line([(3, 7), (6, 7)], '6b5535').line([(10, 10), (13, 4)], 'f4f4f4').rect(11, 11, 13, 13, '2a2030')))
    save(M, 'block/research_desk_side', over(top('4a3350'), C().rect(0, 0, 15, 1, 'c9a84a').rect(3, 5, 12, 9, '5d4266').rect(7, 6, 8, 8, 'c9a84a')))
    save(M, 'block/research_desk_front', over(top('4a3350'), C().rect(0, 0, 15, 1, 'c9a84a').rect(2, 4, 4, 12, 'a83a3a').rect(5, 4, 6, 12, '3a6aa8').rect(7, 5, 9, 12, '4a8a3a').rect(10, 4, 13, 12, 'c9a84a')))
    save(M, 'block/alchemy_station_top', over(stone('55565e', 22), C().oval(3, 3, 12, 12, '3fae8a').dots([(6, 6), (9, 8), (7, 10)], 'b8f4d8').ring(2, 2, 13, 13, 'c9a84a')))
    save(M, 'block/alchemy_station_side', over(stone('55565e', 23), C().rect(0, 0, 15, 1, 'c9a84a').poly([(6, 4), (9, 4), (9, 7), (12, 12), (3, 12), (6, 7)], 'c5dbe0').poly([(5, 9), (10, 9), (12, 12), (3, 12)], '3fae8a')))
    save(M, 'block/alchemy_station_bottom', stone('55565e', 24))
    save(M, 'block/jewellery_station_top', over(noise('6b4a6e', .06), C().rect(2, 2, 13, 13, '3a2a40').poly([(5, 4), (10, 4), (12, 7), (8, 12), (7, 12), (3, 7)], 'b070e0').line([(3, 7), (12, 7)], 'e4c0ff')))
    save(M, 'block/jewellery_station_side', over(planks('6b4a6e', 4, 25), C().rect(0, 0, 15, 1, 'c9a84a').rect(4, 5, 6, 7, '4fd0c0').rect(9, 5, 11, 7, 'e04a5a').rect(4, 10, 6, 12, '5fc85a').rect(9, 10, 11, 12, 'f0c840')))
    save(M, 'block/jewellery_station_bottom', planks('6b4a6e', 4, 26))

    def shrine(c=None):
        back = frame(stone('8a8890', 27), '6a6872', 1)
        g = c or '5a5862'
        return over(back, C().ring(3, 3, 12, 12, g).line([(7, 4), (7, 11)], g).line([(4, 7), (11, 7)], g).rect(6, 6, 9, 9, mul(g, 1.3)))
    save(M, 'block/shrine', shrine())
    save(M, 'block/shrine_top', over(frame(stone('8a8890', 28), '6a6872', 2), C().rect(5, 5, 10, 10, '3a3842')))
    for e, c in ELEMENT.items():
        save(M, f'block/shrine_{e}', shrine(c))
    save(M, 'item/ritual_knife', knife('aab0b6', '3a2a40').image())
    save(M, 'item/ritual_knife_charged', knife('e04a5a', '3a2a40').dots([(9, 5), (12, 3), (7, 9)], 'ffb0b8').image())
    save(M, 'item/blood', flask('b01828').image())
    save(M, 'block/ritual_blood', over(Image.new('RGBA', (16, 16), (0, 0, 0, 0)), C().oval(3, 4, 11, 11, '8a1420').oval(9, 9, 13, 13, '8a1420').dots([(2, 12), (13, 4)], '8a1420')))
    save(M, 'block/brazier', over(noise('4a4a50', .06), C().rect(0, 0, 15, 2, 'c9a84a').rect(2, 5, 13, 9, '2c2c30').dots([(4, 7), (7, 6), (10, 7), (12, 6)], 'f08a24')))
    save(M, 'block/bone_totem', over(noise('e0d8c4', .05), C().rect(3, 4, 6, 7, '3a342a').rect(9, 4, 12, 7, '3a342a').rect(7, 8, 8, 10, '3a342a').line([(3, 13), (12, 13)], '8a8070').dots([(4, 12), (7, 12), (10, 12)], '3a342a')))
    save(M, 'item/research_book', book('4a3a78', 'c9a84a').image())
    save(M, 'gui/research_tree', panel(c='2a2440'))
    save(M, 'gui/workshop_menu', panel(c='3a3148'))
    spell = panel(c='4a3a30')
    for x0, y0 in ((60, 60), (120, 40), (180, 60)):
        spell.paste(frame(noise('241c18', .05, 24, 24), 'c9a84a', 1), (x0, y0))
    save(M, 'gui/spell_crafting', spell)
    bar(M, 'mana', '4f7ae8')
    save(M, 'gui/sprites/spell/mana_bolt', badge('5f7af0', GLYPHS['bolt']))
    save(M, 'item/empty_tome', book('8a8478').image())
    gems = dict(shield=('5fd8e8', 'shield'), negate=('8a8a98', 'no_air'), freeze=('9fe0ff', 'snow'), blink=('b060e8', 'portal'), shockwave=('e8d060', 'ring'), decoy=('d0a878', 'ghost'), snare=('7a9a3a', 'roots'),
                silence=('6a5a88', 'eye_shut'), ember=('f07028', 'flame'), heal=('f06a8a', 'heart'), temperature=('f0b050', 'sun'), featherfall=('f0f0f4', 'feather'), air_bubble=('5fb0f0', 'bubble'), light=('fff0a0', 'cleanse'))
    for n, (c, _) in gems.items():
        g = gem(c).dots({'shield': [(6, 8), (7, 9), (8, 8)], 'heal': [(7, 7), (7, 9), (6, 8), (8, 8), (7, 8)], 'negate': [(5, 7), (7, 9), (9, 7)], 'blink': [(7, 8), (8, 8)], 'freeze': [(6, 7), (8, 9), (8, 7), (6, 9)],
                         'ember': [(7, 7), (7, 8), (8, 9)], 'light': [(7, 8)]}.get(n, [(6, 8), (9, 8)]), 'ffffff')
        save(M, f'item/{n}_gem', g.image())
    save(M, 'item/mana_shard', shard('8a7af0').image())
    save(M, 'block/snare_trap', effect('7a9a3a', GLYPHS['roots']))
    save(M, 'block/light_gem', over(noise('fff0a0', .04), C().ring(2, 2, 13, 13, 'ffffff')))
    save(M, 'entity/shield_bubble', fade(frame(noise('5fd8e8', .08), 'c8f8ff', 1), .45))
    for i, c in enumerate(('e6d9b0', 'c8d8e8', 'e8c8e8'), 1):
        save(M, f'item/magical_note_tier_{i}', page(c, '5a4a88').dots([(10, 11), (11, 12), (11, 10)], 'c9a84a').image())
    save(M, 'item/blank_page', C().rect(3, 2, 12, 13, 'f0e8d0').image())
    save(M, 'item/spell_page', page('f0e8d0', '6a4ac8').ring(6, 9, 10, 13, 'c9a84a').image())
    save(M, 'item/murky_brew', flask('6a6a48').image())
    save(M, 'item/magic_fuel', C().poly([(4, 6), (8, 3), (12, 6), (12, 11), (8, 13), (4, 11)], '3a2420').dots([(6, 7), (9, 6), (8, 10), (10, 9), (6, 10)], 'ff8a2a').image())
    save(M, 'block/frozen_chest', over(frame(noise('9fd4f0', .06), '5f9ac8', 1), C().line([(1, 5), (14, 5)], '4a80b0').rect(6, 4, 9, 8, 'e8f8ff')))
    for e, c in ELEMENT.items():
        for entry in SPELLS[e].split():
            n, g = entry.split(':')
            GLYPH_USED.add(g)
            save(M, f'gui/sprites/spell/{e}/{n}', badge(c, GLYPHS[g]))
        for n in EFFECTS[e]:
            save(M, f'particle/{n}', effect(c, GLYPHS[EFFECT_GLYPH[n]]))
        save(M, f'item/{e}_tome', book(mul(c, .7), mix(c, 'ffffff', .4)).image())
        save(M, f'item/{e}_staff', staff(c).image())
        dye = mul(c, .62)
        for n, im in dict(hood=hood(dye), robe=robe(dye, 'd9b84a'), leggings=leggings(dye), boots=boots(dye)).items():
            save(M, f'item/{e}_{n}', im.image())
        armour_layers(M, f'{e}_robe', dye, 'd9b84a', .05, hood=True)


def villagers():
    skin, jobs = 'c48f6e', dict(farmer=('7a8a3a', 'c9a84a'), guard=('8a3030', '8a9098'), archer=('3f6a34', '7a5a36'), priest=('e8e0d0', 'c9a84a'), blacksmith=('4a4a50', '7a4a2a'),
                                cartographer=('4a78a0', 'e6d9b0'), merchant=('8a4a98', 'd9b84a'), banker=('26364a', 'f0c840'), mage=('3f3a88', '9fd8e6'), hunter=('6a5236', '9c8f80'),
                                innkeeper=('8a5a3a', 'e6dcc0'), jobless=('8c8478', '6a6258'))
    for job, (main, trim) in jobs.items():
        im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

        def head(s, x, y, w, h):
            if s == 'top' or y < 2:
                return mul(trim if job in ('guard', 'banker', 'mage', 'merchant') else '5a3a24', 1)
            if s == 'front' and y == 4 and x in (1, 2, 5, 6):
                return rgb('f4f4f4') if x in (1, 6) else rgb('3f7a3a')
            if s == 'front' and y == 3 and 0 < x < 7:
                return rgb('4a2f1c')
            return mul(skin, 1.0 if s == 'front' else .92)
        box(im, 0, 0, 8, 10, 8, head)
        box(im, 24, 0, 2, 4, 2, lambda *a: mul(skin, .85))
        p = cloth(main, trim, .06)
        box(im, 16, 20, 8, 12, 6, p)
        box(im, 0, 38, 8, 20, 6, lambda s, x, y, w, h: mul(trim, 1) if s == 'front' and (x in (3, 4) or y == 9) else p(s, x, y, w, h))
        box(im, 0, 22, 4, 12, 4, cloth('5a4632', '3a2a1c'))
        arm = lambda s, x, y, w, h: mul(skin, 1) if y > 9 or s == 'bottom' else p(s, x, y, w, h)
        box(im, 40, 46, 4, 12, 4, arm)
        box(im, 44, 22, 4, 8, 4, p)
        box(im, 40, 38, 8, 4, 4, p)
        save(V, f'entity/villager/{job}', im)
    gm = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    box(gm, 0, 0, 8, 10, 8, lambda s, x, y, w, h: rgb('e8e4dc') if y < 2 or s == 'top' or (s == 'front' and y > 7) else None)
    box(gm, 0, 38, 8, 20, 6, lambda s, x, y, w, h: rgb('f0c840') if s not in ('top', 'bottom') and (y in (0, h - 1) or (s == 'front' and x == 0)) else None)
    save(V, 'entity/villager/grand_master_overlay', gm)
    for i, c in enumerate(('c8704a', 'c9ccd0', 'f0c840', '9fd8e6'), 1):
        v = C().poly([(3, 2), (12, 2), (12, 9), (8, 13), (7, 13), (3, 9)], c)
        for k in range(i):
            v.dots([(5 + k * 2 - (i == 4), 6), (5 + k * 2 - (i == 4), 7)], '2a2430')
        save(V, f'gui/sprites/tier_{i}', v.image())
    save(V, 'item/gold_coin', C().oval(3, 3, 12, 12, 'f0c840').ring(5, 5, 10, 10, 'b8861e').rect(7, 6, 8, 9, 'b8861e').image())
    save(V, 'item/quest_book', book('7a3a2a', 'f0e0b0').image())
    save(V, 'gui/quest_screen', panel(c='d8c8a0', trim='7a5a36'))
    save(V, 'gui/sprites/quest_marker', C().rect(6, 1, 9, 9, 'f0c840').rect(6, 11, 9, 14, 'f0c840').image())
    save(V, 'gui/trade_screen', panel(c='c9b48a', trim='6b4d2f'))
    save(V, 'gui/dialogue_screen', panel(c='cbb890', trim='5a3e26'))
    save(V, 'gui/sprites/reputation', C().poly([(7, 1), (9, 5), (14, 6), (10, 9), (11, 14), (7, 11), (3, 14), (4, 9), (1, 6), (5, 5)], 'f0c840').image())
    save(V, 'block/signpost', over(planks('a5824e', 4, 31), C().line([(3, 5), (10, 5)], '3b2816').dots([(11, 4), (11, 6), (12, 5)], '3b2816').line([(5, 10), (12, 10)], '3b2816').dots([(4, 9), (4, 11), (3, 10)], '3b2816')))
