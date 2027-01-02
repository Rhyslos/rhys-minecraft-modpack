from draw import *
from shapes import *

S, F, B = 'rhys-survival-mod', 'rhys-farming-and-cooking-mod', 'rhys-blacksmithing-mod'


def bar_icon(kind, c):
    """9x9 icons for the bars on screen: empty, half and full."""
    im = {}
    for level in ('empty', 'half', 'full'):
        v = Canvas(9, 9).poly([(4, 1), (7, 5), (6, 7), (2, 7), (1, 5)], '3a3f45')
        if level != 'empty':
            v.poly([(4, 1), (7, 5), (6, 7), (2, 7), (1, 5)] if level == 'full' else [(4, 1), (4, 7), (2, 7), (1, 5)], c)
        im[level] = v.image()
    return im


def survival():
    save(S, 'item/stone_mallet', handle(C(), (3, 13), (10, 6)).poly([(5, 4), (9, 1), (14, 6), (10, 10)], '85868a').line([(8, 4), (11, 7)], 'c9b27a').image())
    save(S, 'item/loose_stone', C().poly([(4, 7), (7, 5), (11, 6), (13, 9), (11, 12), (5, 12), (3, 10)], '85868a').image())
    save(S, 'block/loose_stone', stone('85868a', 2))
    save(S, 'block/loose_flint', stone('4a4f57', 3))

    crude, proper = '9b7446', 'b58c55'
    save(S, 'block/crude_crate_side', frame(planks('8f6b40', 4, 2), '6b4d2f', 2))
    save(S, 'block/crude_crate_top', frame(planks('9b7446', 2, 5), '6b4d2f', 2))
    top = over(planks(proper, 4, 7), C().line([(3, 3), (11, 3)], '9aa0a6', 2).rect(10, 9, 13, 11, METALS['copper']).line([(3, 12), (7, 9)], DARK_WOOD, 2))
    save(S, 'block/woodworking_bench_top', top)
    save(S, 'block/woodworking_bench_side', over(planks(crude, 4, 8), C().rect(0, 0, 2, 15, '6b4d2f').rect(13, 0, 15, 15, '6b4d2f').rect(0, 0, 15, 2, proper)))
    save(S, 'block/woodworking_bench_front', over(planks(crude, 4, 9), C().rect(0, 0, 15, 2, proper).line([(3, 5), (10, 5)], '9aa0a6', 2).rect(11, 4, 13, 7, DARK_WOOD).line([(5, 13), (11, 9)], WOOD, 2)))
    save(S, 'block/sawmill_top', over(planks(proper, 4, 3), C().rect(7, 1, 8, 14, '3a2a19').line([(7, 2), (7, 13)], 'c9ccd0')))
    save(S, 'block/sawmill_side', over(planks(crude, 4, 4), C().oval(3, 3, 12, 12, 'b7bcc2').oval(6, 6, 9, 9, '5b6066').rect(0, 0, 15, 1, '6b4d2f')))
    save(S, 'block/water_wheel', over(noise('6b4d2f', .08), C().ring(0, 0, 15, 15, WOOD, 2).line([(1, 1), (14, 14)], WOOD, 2).line([(14, 1), (1, 14)], WOOD, 2).rect(6, 6, 9, 9, '7d848e')))
    save(S, 'item/gear', gear(METALS['iron']).image())
    for m in ('copper', 'iron'):
        save(S, f'item/{m}_saw_blade', saw(METALS[m]).image())

    save(S, 'item/grass_fibre', C().line([(3, 13), (7, 3)], '7fa544').line([(6, 13), (8, 2)], '95b856').line([(9, 13), (10, 3)], '7fa544').line([(12, 13), (12, 5)], '95b856').line([(5, 9), (11, 9)], 'c9b27a').image())
    save(S, 'item/twine', coil('c2aa6b').image())
    save(S, 'item/rope', coil('a88752').line([(3, 7), (12, 7)], '8a6d3f').image())
    save(S, 'item/cloth', folded('d9cfb8').image())
    save(S, 'item/resin', C().oval(4, 5, 11, 12, 'd98a1f').oval(9, 3, 12, 7, 'e8a63a').image())
    for lit in (True, False):
        t = C().rect(7, 6, 8, 15, WOOD).rect(6, 4, 9, 7, 'c9b27a' if not lit else 'd98a1f')
        if lit:
            t.poly([(7, 0), (9, 2), (9, 5), (6, 5), (6, 2)], 'ffd54a')
        save(S, 'block/resin_torch' + ('' if lit else '_unlit'), t.image(outline=False))
    save(S, 'item/small_flint_and_steel', C().arc(2, 3, 9, 11, 90, 320, 'aab0b6', 2).poly([(9, 8), (13, 7), (13, 12), (10, 13)], '4a4f57').dots([(9, 5), (11, 4), (12, 5)], 'ffd54a').image())

    for n, c in dict(raw_cow_hide='7a4f33', raw_pig_hide='e0a39a', raw_sheep_hide='ddd6c8', raw_goat_hide='b5a58c', raw_fur='9c8f80', raw_heavy_fur='e9e6df').items():
        save(S, f'item/{n}', hide(c).dots([(7, 5), (8, 9), (5, 8)], 'b3584f').image())
    for n, c in dict(thick_leather='8a4f2a', thin_leather='cf9d78', sheepskin='efe8d8', goat_leather='a5875f', fur='8a7a68', heavy_fur='f2f0ea', cured_rabbit_pelt='b08a5e').items():
        save(S, f'item/{n}', folded(c).image() if 'leather' in n else hide(c).image())
    save(S, 'block/food_drying_rack', over(noise('7a5a36', .1), C().line([(0, 3), (15, 3)], DARK_WOOD, 2).rect(3, 4, 5, 11, 'a8483a').rect(9, 4, 12, 10, 'c06a4a')))
    save(S, 'block/pelt_drying_rack', over(noise('7a5a36', .1), hide('b08a5e').ring(0, 0, 15, 15, 'c2aa6b')))

    save(S, 'item/small_pouch', pouch('b08a5e').image())
    save(S, 'item/failed_woodwork', C().poly([(1, 10), (4, 7), (9, 9), (7, 13), (2, 13)], WOOD).poly([(8, 3), (12, 2), (14, 8), (11, 11), (10, 7)], mul(WOOD, .8)).line([(3, 4), (7, 6)], mul(WOOD, 1.1), 2).line([(3, 10), (7, 11)], mul(WOOD, .7)).line([(11, 4), (12, 8)], mul(WOOD, .6)).image())
    pack = C().rect(3, 4, 12, 13, 'a5875f').rect(5, 8, 10, 12, '8a6d48').rect(3, 3, 12, 6, '8a4f2a').rect(6, 1, 9, 2, 'c9b27a').dots([(7, 7), (8, 7)], 'd9b84a')
    save(S, 'item/backpack', pack.image())
    for n, im in (('pouch', pouch('b08a5e').image()), ('backpack', pack.image())):
        # Like the empty armour slots: only a grey shape.
        grey = Image.new('RGBA', (16, 16))
        for x in range(16):
            for y in range(16):
                around = [(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)]
                if im.getpixel((x, y))[3] and any(not (0 <= a < 16 and 0 <= b < 16) or not im.getpixel((a, b))[3] for a, b in around):
                    grey.putpixel((x, y), (85, 85, 85, 255))
                elif im.getpixel((x, y))[3] and sum(im.getpixel((x, y))[:3]) < 300:
                    grey.putpixel((x, y), (112, 112, 112, 255))
        save(S, f'item/empty_slot_{n}', grey)
    save(S, 'entity/backpack', noise('a5875f', .1, 64, 32))

    for n, c, big in (('small_waterskin', 'b08a5e', 0), ('large_waterskin', '8a4f2a', 1)):
        for full in (False, True):
            w = C().poly([(6, 5), (9, 5), (12 + big, 9), (11 + big, 13), (4 - big, 13), (3 - big, 9)] if full else [(6, 5), (9, 5), (11 + big, 10), (11, 12), (5, 13), (4 - big, 10)], c).rect(6, 2, 9, 4, DARK_WOOD)
            if full:
                w.dots([(7, 9), (6, 10), (7, 10), (8, 10), (7, 11), (7, 8)], '4fa3e0')
            save(S, f'item/{n}' + ('_full' if full else ''), w.image())
    save(S, 'block/clay_pot', over(noise('a9654a', .06), C().rect(0, 2, 15, 3, '8a4f39').rect(0, 11, 15, 11, '8a4f39')))
    save(S, 'block/copper_pot', over(noise(METALS['copper'], .05), C().rect(0, 1, 15, 2, '8f4a2e').dots([(2, 5), (13, 5), (2, 12), (13, 12)], 'f0b090')))
    for level, im in bar_icon('water', '4fa3e0').items():
        save(S, f'gui/sprites/hud/water_{level}', im)

    save(S, 'item/salt', pile('f2f2f2').image())
    save(S, 'block/rock_salt', over(stone('e3cfc9', 4), C().dots([(3, 4), (10, 2), (7, 9), (12, 12), (2, 13)], 'ffffff')))
    save(S, 'block/salted_barrel_side', over(planks(WOOD, 2, 6), C().rect(0, 2, 15, 3, '9aa0a6').rect(0, 12, 15, 13, '9aa0a6')))
    save(S, 'block/salted_barrel_top', over(frame(planks(WOOD, 4, 6), '9aa0a6', 2), C().oval(4, 4, 11, 11, 'f2f2f2')))
    save(S, 'item/overlay_stale', C().dots([(4, 11), (10, 5), (7, 8), (12, 10), (5, 5)], '8a7a4a').image(outline=False))
    save(S, 'item/overlay_rotten', C().dots([(4, 11), (5, 11), (10, 5), (10, 6), (7, 8), (8, 8), (12, 10), (5, 5), (4, 6), (9, 12)], '5d7a2e').image(outline=False))
    for n, c, k in (('freezing', '7fd0ff', 1), ('cold', '4f8fe0', 3), ('normal', '7dc25a', 5), ('hot', 'f0a030', 7), ('burning', 'e04828', 9)):
        t = Canvas(9, 14).rect(3, 1, 5, 9, 'e6e6e6').oval(2, 8, 6, 12, c).rect(4, 10 - k + 1, 4, 10, c)
        save(S, f'gui/sprites/hud/temperature_{n}', t.image())
        if n != 'normal':
            effect = Image.new('RGBA', (18, 18))
            effect.paste(t.image(), (4, 2))
            save(S, f'mob_effect/{n}', effect)
    for n, c in (('heat', (255, 120, 30)),):
        im = Image.new('RGBA', (64, 64))
        for y in range(64):
            for x in range(64):
                d = max(abs(x - 31.5), abs(y - 31.5)) / 32
                im.putpixel((x, y), c + (int(255 * max(0, d - .55) / .45 * .7),))
        save(S, f'misc/{n}_overlay', im)
    save(S, 'item/bedroll', C().rect(3, 6, 12, 11, 'b08a5e').oval(2, 6, 6, 11, '8a6d48').line([(9, 6), (9, 11)], 'c9b27a').image())
    save(S, 'block/bedroll', over(noise('b08a5e', .15), C().rect(0, 0, 15, 1, 'c9b27a').rect(0, 14, 15, 15, 'c9b27a')))
    hook = C().line([(8, 2), (8, 10)], 'aab0b6', 2).arc(2, 5, 13, 14, 0, 180, 'aab0b6', 2).dots([(2, 8), (13, 8)], 'dfe3e6').ring(6, 0, 9, 3, 'c2aa6b')
    save(S, 'item/grappling_hook', hook.image())
    save(S, 'entity/grappling_hook', noise('aab0b6', .06, 32, 32))
    save(S, 'block/rope', C().rect(7, 0, 8, 15, 'a88752').dots([(7, y) for y in range(0, 16, 3)] + [(8, y + 1) for y in range(0, 15, 3)], '7d6138').image(outline=False))


def gear(c): return C().rect(6, 1, 9, 14, c).rect(1, 6, 14, 9, c).line([(3, 3), (12, 12)], c, 2).line([(12, 3), (3, 12)], c, 2).oval(3, 3, 12, 12, c).oval(6, 6, 9, 9, '3a3f45')
def saw(c): return C().rect(2, 5, 13, 9, c).dots([(x, 10) for x in range(2, 14, 2)], c).dots([(3, 7), (12, 7)], '3a3f45')


def plant(stage, last, c, leaf='5f9a3c', style='bush'):
    """Growth stages. Later stages are taller, and the last one shows the crop."""
    v, h = C(), 3 + int(11 * (stage + 1) / (last + 1))
    for x in (3, 7, 12):
        top = 15 - h + (x % 2)
        v.line([(x, 15), (x, top)], leaf)
        if style != 'grain':
            for y in range(top + 1, 15, 3):
                v.line([(x - 2, y), (x + 1, y + 1)], leaf)
        if stage == last:
            if style == 'grain':
                v.rect(x - 1, top, x, top + 5, c)
            elif style == 'root':
                v.rect(x - 1, 13, x + 1, 15, c)
            elif style == 'head':
                v.oval(x - 2, 10, x + 2, 15, c)
            else:
                v.oval(x - 1, top + 4, x + 1, top + 6, c)
    return v.image(outline=False)


def thin_ice():
    im = over(noise('a9cdf0', .04), C().line([(1, 11), (6, 7), (9, 8), (14, 3)], 'dceefc').line([(6, 7), (5, 2)], 'dceefc').line([(9, 8), (12, 13)], 'cde4f8')).convert('RGBA')
    im.putalpha(165)
    return im


def farming():
    item = dict(
        onion=(C().oval(3, 5, 12, 13, 'c98a3a').line([(7, 5), (6, 2)], '8fae4a').line([(8, 5), (9, 2)], '8fae4a').line([(7, 6), (7, 12)], 'a86c28'), 'root', 'c98a3a'),
        garlic=(C().poly([(7, 3), (8, 3), (10, 7), (12, 10), (10, 13), (5, 13), (3, 10), (5, 7)], 'efe9dc').line([(7, 5), (7, 12)], 'cfc4b0'), 'root', 'efe9dc'),
        leek=(C().line([(3, 13), (8, 8)], 'eef0dc', 3).line([(8, 8), (11, 4)], '8fbf4f', 3).line([(11, 5), (14, 4)], '4e8a34').line([(10, 4), (11, 1)], '4e8a34'), 'root', 'eef0dc'),
        tomato=(fruit('d8352a').dots([(7, 4), (9, 4), (8, 5), (6, 5)], '4e8a34'), 'bush', 'd8352a'),
        bell_pepper=(C().poly([(4, 5), (7, 4), (12, 5), (12, 10), (10, 13), (8, 12), (5, 13), (3, 9)], 'e0a020').line([(8, 4), (9, 1)], '4e8a34', 2), 'bush', 'e0a020'),
        cabbage=(C().oval(2, 3, 13, 13, '8fc06a').arc(4, 5, 11, 13, 180, 330, '6a9c48').line([(7, 6), (8, 12)], 'cfe6b0'), 'head', '8fc06a'),
        broccoli=(C().rect(6, 8, 9, 13, 'a5c878').oval(2, 4, 7, 9, '3f7d34').oval(8, 4, 13, 9, '3f7d34').oval(5, 2, 10, 7, '4c8f3e'), 'head', '3f7d34'),
        lettuce=(C().poly([(3, 4), (6, 2), (10, 2), (13, 5), (12, 10), (8, 13), (4, 11), (2, 7)], 'a6d65c').line([(8, 4), (8, 12)], 'dff0b8').line([(5, 6), (8, 9)], '86b844'), 'head', 'a6d65c'),
        beans=(C().line([(3, 11), (7, 6), (12, 3)], '6fae3f', 2).line([(5, 13), (9, 9), (13, 7)], '8a4a35', 2), 'bush', '6fae3f'),
        peas=(C().poly([(2, 9), (6, 5), (13, 3), (11, 8), (6, 12)], '5f9f3a').dots([(5, 9), (7, 8), (9, 6), (6, 9), (8, 7)], 'b4e070'), 'bush', '5f9f3a'),
        rice=(C().line([(4, 14), (8, 3)], 'b9a75a').line([(8, 14), (11, 4)], 'b9a75a').dots([(7, 3), (9, 4), (8, 6), (10, 4), (12, 5), (11, 7), (6, 6)], 'f2ecd6'), 'grain', 'e8dfb0'),
        barley=(C().line([(4, 14), (9, 3)], 'c9a545', 2).line([(9, 14), (12, 4)], 'c9a545', 2).line([(9, 3), (8, 0)], 'e0c46a').line([(12, 4), (14, 1)], 'e0c46a'), 'grain', 'd9b24a'),
        oats=(C().line([(5, 14), (8, 2)], 'cdb877').oval(4, 4, 6, 7, 'e6d49a').oval(9, 5, 11, 8, 'e6d49a').oval(5, 9, 7, 11, 'e6d49a'), 'grain', 'e0cc90'),
        thyme=(C().line([(3, 13), (12, 3)], '6b7d4a').dots([(5, 9), (6, 11), (8, 6), (9, 8), (10, 3), (12, 6), (4, 11)], '8fae6a').dots([(11, 2), (12, 4)], 'c9a0d8'), 'bush', 'c9a0d8'),
        basil=(C().poly([(7, 2), (11, 5), (8, 9), (4, 6)], '4e9a3a').poly([(3, 7), (7, 9), (6, 13), (2, 11)], '5fae48').poly([(9, 8), (13, 9), (12, 13), (8, 12)], '5fae48'), 'bush', '5fae48'),
        parsley=(C().line([(7, 14), (7, 7)], '7fae5a').oval(2, 4, 6, 8, '4fa040').oval(9, 4, 13, 8, '4fa040').oval(5, 1, 10, 6, '5cb04a'), 'bush', '4fa040'),
        hops=(C().poly([(7, 3), (11, 6), (11, 10), (8, 14), (4, 10), (4, 6)], 'a8c85a').line([(5, 7), (10, 7)], '7f9e3e').line([(5, 10), (10, 10)], '7f9e3e').line([(7, 3), (9, 0)], '4e7d32'), 'bush', 'a8c85a'),
    )
    for n, (im, style, c) in item.items():
        save(F, f'item/{n}', im.image())
        save(F, f'item/{n}_seeds', seeds(mix(c, '8a6a3a', .5)).image())
        last = 1 if n in ('thyme', 'basil', 'parsley') else 3
        for s in range(last + 1):
            save(F, f'block/{n}_stage{s}', plant(s, last, c, style=style))
    for n, c in dict(blueberry='4a5fc0', raspberry='d83a5a', strawberry='e02c34', blackberry='3a2348').items():
        b = berry(c, 1 if n == 'strawberry' else 3)
        save(F, f'item/{n}', b.dots([(6, 8), (8, 10), (10, 8)], mul(c, 1.6)).image())
        for s in range(3):
            v = C().oval(1, 9 - s * 3, 14, 15, '4b7d34').oval(3, 7 - s * 2, 10, 13, '5b9040')
            if s == 2:
                for x, y in ((4, 6), (10, 7), (7, 10), (3, 11), (12, 12)):
                    v.rect(x, y, x + 1, y + 1, c)
            save(F, f'block/{n}_bush_stage{s}', v.image(outline=False))
    for n, c in dict(pear='c5c84a', plum='7a3a78', cherry='c81e34').items():
        im = fruit(c, 'pear' if n == 'pear' else 'round') if n != 'cherry' else C().oval(2, 8, 7, 13, c).oval(8, 7, 13, 12, c).line([(5, 8), (9, 2)], '4e7d32').line([(10, 7), (9, 2)], '4e7d32')
        save(F, f'item/{n}', im.image())
        save(F, f'block/{n}_sapling', C().rect(7, 8, 8, 15, DARK_WOOD).oval(3, 2, 12, 10, '5b9438').dots([(5, 5), (10, 6)], c).image(outline=False))
        leaves = noise(mix('4f8a34', c, .12), .22, seed=n)
        for x, y in ((3, 2), (9, 5), (13, 10), (5, 12), (1, 8)):
            leaves.putpixel((x, y), (0, 0, 0, 0))
        save(F, f'block/{n}_leaves', leaves)
        save(F, f'block/{n}_leaves_fruiting', over(leaves, C().rect(3, 5, 4, 6, c).rect(10, 2, 11, 3, c).rect(8, 10, 9, 11, c).rect(13, 13, 14, 14, c)))
    for n, a in dict(chanterelle=('e8a02c', 'f0bc5a', 0), porcini=('8a5530', 'eadfc4', 1), button_mushroom=('efe8da', 'e0d8c6', -1), oyster_mushroom=('a9a39a', 'dcd6c8', 1)).items():
        save(F, f'block/{n}', mushroom(*a).image(outline=False))
    save(F, 'item/flour', pouch('e9e2d0', 'a88752').oval(5, 4, 10, 6, 'ffffff').image())
    save(F, 'item/yeast', flask('d9c48a').dots([(6, 10), (8, 11), (9, 9)], 'f5ecc8').image())
    save(F, 'item/cheese', C().poly([(2, 9), (11, 4), (14, 8), (14, 12), (2, 13)], 'f0c04a').dots([(6, 11), (10, 9), (12, 11), (7, 9)], 'c8922a').image())

    brick = bricks('a0584a', 'cfc4b4', 1)
    for lit in (False, True):
        c = C().oval(3, 5, 12, 15, '2a2220').rect(3, 11, 12, 15, '2a2220')
        if lit:
            c.poly([(4, 15), (6, 10), (8, 13), (10, 9), (12, 15)], 'f08a24').poly([(6, 15), (8, 12), (10, 15)], 'ffe070')
        save(F, 'block/cooking_oven_front' + ('_lit' if lit else ''), over(brick, c))
    save(F, 'block/cooking_oven_side', brick)
    save(F, 'block/pan', over(noise('3d4046', .06), C().oval(1, 1, 14, 14, '2c2e33')))
    broth, bread = 'b5602e', 'c98f45'
    dishes = dict(
        baked_potato=plate().oval(3, 5, 12, 11, 'b98a4a').poly([(5, 7), (10, 6), (9, 9), (6, 9)], 'ffd75a'),
        beef_and_potatoes=plate().oval(2, 6, 8, 11, '7a3e28').oval(8, 6, 11, 9, 'e0bf6a').oval(10, 8, 13, 11, 'e0bf6a'),
        vegetable_soup=bowl('d98a34', [(5, 6), (9, 6), (7, 8), (11, 7)], '5b9438'), mushroom_soup=bowl('b09a78', [(5, 6), (8, 7), (10, 6)], '8a5530'),
        tomato_soup=bowl('d04028', [(7, 6), (8, 6), (9, 7)], 'f4e8c8'), fish_stew=bowl('d9b070', [(5, 6), (6, 6), (9, 7), (10, 6)], 'e8866a'),
        hearty_stew=bowl('8a4a28', [(5, 6), (8, 5), (10, 7), (7, 7)], 'e8a040'), porridge=bowl('e0d2a8', [(7, 6), (9, 7)], '4a5fc0'),
        rice_bowl=bowl('f4f0e4', [(6, 6), (9, 6), (8, 7)], '6fae3f'), garden_salad=bowl('8fc850', [(5, 6), (9, 5), (7, 7), (11, 7)], 'd8352a'),
        flatbread=C().oval(2, 5, 13, 12, 'd8b070').dots([(5, 8), (9, 7), (7, 10), (11, 9)], '9a6a30'),
        fresh_bread=C().oval(2, 4, 13, 12, bread).line([(5, 5), (6, 9)], 'eac888').line([(8, 4), (9, 9)], 'eac888'),
        cheese_sandwich=C().poly([(2, 11), (13, 11), (13, 13), (2, 13)], bread).poly([(1, 9), (14, 9), (12, 11), (3, 11)], 'f0c04a').poly([(3, 5), (12, 5), (14, 8), (1, 8)], bread),
        berry_pie=C().oval(1, 5, 14, 13, bread).oval(3, 6, 12, 11, '5a2a6a').line([(3, 8), (12, 8)], 'e0b468').line([(7, 6), (7, 11)], 'e0b468'),
        fruit_pie=C().oval(1, 5, 14, 13, bread).oval(3, 6, 12, 11, 'e09a34').line([(3, 8), (12, 8)], 'f0cc88').line([(7, 6), (7, 11)], 'f0cc88'),
        meat_pie=C().oval(1, 5, 14, 13, bread).oval(3, 5, 12, 10, 'dba958').line([(6, 7), (9, 7)], '7a3e28'),
        smoked_fish=C().poly([(2, 8), (6, 5), (11, 7), (14, 5), (14, 11), (11, 9), (6, 11)], 'a5683a').dots([(4, 7)], '20160e'),
        dried_meat=C().poly([(3, 3), (7, 2), (12, 8), (13, 12), (10, 13), (5, 9)], '7a2f22').line([(5, 4), (11, 11)], 'a8503c'),
        roast_dinner=plate().oval(3, 4, 10, 10, 'a5622e').rect(10, 6, 12, 7, 'f2ead2').dots([(4, 11), (6, 11), (9, 11)], 'e8862a').dots([(11, 10), (12, 9)], '5b9438'),
        plain_mash=bowl('b8a478', [(6, 6), (9, 7)], '9a865c'),
    )
    dishes.update(crab_soup=bowl('e8a05a', [(5, 6), (9, 6), (7, 7)], 'd9492c'), lobster_dinner=plate().oval(3, 5, 10, 10, 'c9341f').oval(9, 4, 12, 7, 'e85a3a').dots([(5, 11), (7, 11)], 'e0bf6a').dots([(10, 10), (11, 9)], '5b9438'),
                  tuna_steak=plate().poly([(3, 8), (6, 5), (12, 5), (13, 8), (9, 11), (4, 11)], 'a5623e').line([(5, 9), (11, 6)], '6b3a22').line([(7, 10), (12, 7)], '6b3a22'))
    assert len(dishes) == 23
    for n, im in dishes.items():
        save(F, f'item/{n}', im.image())
    shelf = over(planks('8a6236', 4, 11), C().rect(1, 1, 14, 6, '3b2816').rect(1, 9, 14, 14, '3b2816').rect(2, 3, 4, 6, 'a9654a').rect(6, 4, 9, 6, 'e9e2d0').rect(11, 3, 13, 6, '5f9a3c').oval(3, 10, 7, 14, 'c98f45').rect(10, 11, 12, 14, 'd8352a'))
    save(F, 'block/pantry_front', shelf)
    save(F, 'block/pantry_side', planks('8a6236', 4, 12))
    save(F, 'block/brewing_barrel_front', over(frame(planks(WOOD, 4, 13), '6a6e74', 2), C().rect(6, 9, 9, 11, 'd9b84a').rect(7, 11, 8, 13, '9a7a2a')))
    save(F, 'block/brewing_barrel_side', over(planks(WOOD, 4, 14), C().rect(2, 0, 3, 15, '6a6e74').rect(12, 0, 13, 15, '6a6e74')))
    for n, c in dict(beer='d99a24', mead='f0b83a', berry_cider='a8305a', apple_cider='d8a040', pear_cider='c8cc6a').items():
        save(F, f'item/{n}', mug(c, 'f6f0de' if n == 'beer' else mul(c, 1.3)).image())
    save(F, 'block/winter_ice', thin_ice())
    save(F, 'particle/snowflake', C().rect(6, 4, 9, 11, 'ffffff').rect(4, 6, 11, 9, 'ffffff').rect(5, 5, 10, 10, 'ffffff').image(outline=False))
    save(F, 'item/copper_watering_can', C().rect(4, 6, 10, 13, METALS['copper']).line([(10, 11), (14, 6)], METALS['copper'], 2).arc(1, 5, 7, 12, 90, 270, METALS['copper']).line([(4, 5), (10, 5)], mul(METALS['copper'], .7)).image())
    save(F, 'block/watered_soil', over(noise('4a3020', .12), C().line([(0, 3), (15, 3)], '38241a').line([(0, 8), (15, 8)], '38241a').line([(0, 13), (15, 13)], '38241a')))
    save(F, 'block/small_weeds', C().line([(4, 15), (3, 11)], '6f8f3a').line([(5, 15), (6, 10)], '86a84a').line([(11, 15), (12, 11)], '6f8f3a').line([(10, 15), (9, 12)], '86a84a').image(outline=False))
    save(F, 'block/tall_weeds', C().line([(3, 15), (2, 6)], '6f8f3a').line([(6, 15), (7, 3)], '86a84a').line([(10, 15), (9, 5)], '6f8f3a').line([(12, 15), (14, 7)], '86a84a').oval(6, 1, 8, 4, 'e8d24a').image(outline=False))


def blacksmithing():
    from magic_combat_villagers import flying
    M = METALS
    for m in ('iron', 'copper', 'gold', 'tin', 'mithril', 'sinanite', 'silver'):
        save(B, f'item/raw_{m}_nugget', raw_nugget(M[m]).image())
    for m in ('tin', 'bronze', 'steel', 'mithril', 'sinanite', 'silver', 'dark_silver', 'black_steel'):
        save(B, f'block/{m}_block', over(frame(noise(M[m], .03), M[m], 1), C().line([(2, 5), (13, 5)], mul(M[m], .85)).line([(2, 10), (13, 10)], mul(M[m], .85))))
    ore = lambda back, c: over(back, C().poly([(2, 3), (5, 2), (6, 5), (3, 6)], c).poly([(9, 6), (13, 5), (12, 9), (9, 9)], c).poly([(4, 10), (7, 10), (7, 13), (3, 13)], c).dots([(12, 13), (11, 2)], c))
    save(B, 'block/tin_ore', ore(stone('7d7d80', 1), M['tin']))
    save(B, 'block/deepslate_tin_ore', ore(stone('4a4a50', 2), M['tin']))
    save(B, 'block/deepslate_mithril_ore', ore(stone('4a4a50', 3), M['mithril']))
    save(B, 'block/deepslate_sinanite_ore', ore(stone('4a4a50', 8), M['sinanite']))
    ember = lambda back: over(back, C().poly([(3, 6), (5, 2), (7, 6), (5, 7)], 'ff7a1e').poly([(9, 9), (12, 5), (13, 10), (11, 11)], 'ff7a1e').poly([(4, 13), (6, 9), (8, 13)], 'ff7a1e').dots([(5, 4), (12, 7), (6, 11)], 'ffe080'))
    # Sharp crystals, so it isn't mixed up with tin.
    crystals = lambda back: over(back, C().poly([(3, 6), (5, 2), (7, 6), (5, 7)], 'b4bfcc').poly([(9, 9), (12, 5), (13, 10), (11, 11)], 'b4bfcc').poly([(4, 13), (6, 9), (8, 13)], 'b4bfcc').line([(5, 3), (5, 5)], 'ffffff').line([(12, 6), (12, 8)], 'ffffff').line([(6, 10), (6, 12)], 'ffffff'))
    save(B, 'block/silver_ore', crystals(stone('7d7d80', 11)))
    save(B, 'block/deepslate_silver_ore', crystals(stone('4a4a50', 12)))
    save(B, 'item/silver_arrowhead', C().poly([(8, 1), (12, 8), (9, 9), (9, 14), (6, 14), (6, 9), (3, 8)], 'ccd4dd').rect(6, 10, 9, 12, '7c838c').line([(8, 3), (8, 7)], 'ffffff').image())
    save(B, 'item/silver_arrow', arrow('ccd4dd', '5a4a44').image())
    flying(B, 'entity/projectiles/silver_arrow', 'ccd4dd', '5a4a44')
    save(B, 'block/rhycorium_ore', ember(stone('7d7d80', 9)))
    save(B, 'block/deepslate_rhycorium_ore', ember(stone('4a4a50', 10)))
    save(B, 'block/rhycorium_block', over(noise('d8541a', .08), C().poly([(1, 7), (5, 1), (8, 7), (5, 10)], 'ff7a1e').poly([(8, 14), (12, 5), (14, 12)], 'ff8f30').poly([(1, 14), (4, 11), (6, 15)], 'ff8f30').dots([(5, 4), (12, 9), (4, 13)], 'ffe080')))
    save(B, 'item/rhycorium', C().poly([(3, 11), (5, 4), (8, 10), (7, 13), (4, 13)], 'e85c18').poly([(7, 11), (10, 2), (13, 10), (11, 13), (8, 13)], 'ff7a1e').line([(10, 4), (10, 9)], 'ffe080').line([(5, 7), (5, 10)], 'ffb050').image())
    save(B, 'item/rhycorium_briquette', C().poly([(2, 8), (5, 5), (13, 5), (13, 9), (10, 12), (2, 12)], '4a3a36').line([(2, 8), (10, 8)], '6b5650').line([(10, 8), (13, 5)], '6b5650').dots([(4, 10), (7, 10), (6, 6), (9, 6), (12, 8)], 'ff7a1e').line([(8, 11), (9, 9)], 'ff7a1e').image())
    save(B, 'item/blazing_rhycorium', C().poly([(4, 13), (2, 9), (5, 3), (7, 7), (9, 1), (13, 8), (12, 13)], 'ffb020').poly([(6, 13), (5, 10), (8, 6), (11, 10), (10, 13)], 'fff0a0').rect(5, 12, 10, 14, '3a3030').image())
    save(B, 'item/explosive_arrowhead', C().poly([(8, 1), (12, 8), (9, 9), (9, 14), (6, 14), (6, 9), (3, 8)], 'ff7a1e').rect(6, 10, 9, 12, '4a4a4a').line([(8, 3), (8, 7)], 'ffe080').image())
    save(B, 'item/explosive_arrow', arrow('ff7a1e', '5a4a44').image())
    flying(B, 'entity/projectiles/explosive_arrow', 'ff7a1e', '5a4a44')
    fire = lambda c: c.poly([(4, 13), (6, 8), (8, 11), (10, 7), (12, 13)], 'f08a24').poly([(6, 13), (8, 11), (10, 13)], 'ffe070')
    save(B, 'block/crude_furnace_front', over(stone('9a7a66', 5), fire(C().rect(3, 6, 12, 13, '221c1a'))))
    save(B, 'block/crude_furnace_side', stone('9a7a66', 6))
    save(B, 'block/flat_stone_anvil', over(stone('8a8b90', 7), C().line([(4, 5), (7, 8)], '5c5d62').line([(10, 4), (9, 6)], '5c5d62').dots([(6, 11), (11, 10)], 'c8704a')))
    save(B, 'item/smithing_hammer', hammer(M['iron']).image())
    # Tongs, and the same tongs with something glowing in them.
    tongs = lambda: C().line([(2, 13), (8, 7)], M['iron'], 2).line([(3, 14), (9, 8)], mul(M['iron'], .7), 1).line([(8, 7), (9, 3)], M['iron'], 2).line([(9, 7), (13, 6)], M['iron'], 2).dots([(8, 7), (9, 7)], '5b6066')
    save(B, 'item/tongs', tongs().image())
    save(B, 'item/tongs_carrying', tongs().poly([(10, 2), (13, 1), (14, 4), (11, 5)], 'ff9a24').dots([(12, 3), (13, 3)], 'ffe070').image())
    save(B, 'item/failed_metalwork', C().poly([(2, 9), (4, 5), (7, 7), (9, 3), (12, 5), (11, 8), (14, 10), (11, 13), (7, 11), (4, 13)], 'd0d0d0').line([(5, 8), (8, 9)], '8a8a8a').line([(10, 5), (9, 8)], '8a8a8a').dots([(11, 11), (5, 11), (10, 4)], '707070').image())
    save(B, 'item/unfinished_piece', C().poly([(2, 8), (5, 5), (12, 4), (14, 7), (11, 11), (4, 12)], '8b8f96').line([(5, 7), (10, 6)], 'b9bec4').dots([(6, 10), (9, 9)], '5b6066').image())
    save(B, 'particle/spark', C().rect(5, 5, 10, 10, 'ffffff').rect(6, 4, 9, 11, 'ffffff').rect(4, 6, 11, 9, 'ffffff').image(outline=False))
    fb = bricks('8a4a3e', '4a4644', 2)
    save(B, 'block/brick_forge_front', over(fb, fire(C().rect(2, 5, 13, 13, '1e1816'))))
    save(B, 'block/brick_forge_side', fb)
    save(B, 'block/brick_forge_top', over(fb, C().rect(3, 3, 12, 12, '2a1c16').dots([(5, 5), (8, 7), (10, 5), (6, 10), (10, 10)], 'f06a1a')))
    save(B, 'block/bellows', over(noise('8a4f2a', .08), C().rect(0, 0, 15, 2, WOOD).rect(0, 13, 15, 15, WOOD).line([(0, 6), (15, 6)], '5e3218').line([(0, 9), (15, 9)], '5e3218')))
    embers = [(1, 2), (4, 1), (9, 3), (13, 1), (6, 5), (2, 7), (11, 7), (14, 9), (5, 10), (8, 12), (1, 13), (12, 14), (10, 10), (3, 4), (7, 8), (14, 5)]
    save(B, 'block/hearth_coals', over(noise('2c2422', .2), C().dots(embers, '4a3a34')))
    save(B, 'block/hearth_coals_lit', over(noise('5a2414', .25), C().dots(embers, 'ff8a24').dots([(x + 1 & 15, y) for x, y in embers], 'e8581a').dots([(x, y + 1 & 15) for x, y in embers[::2]], 'ffc050')))
    save(B, 'block/quenching_tub', over(noise('7a5230', .07), C().line([(3, 0), (3, 15)], '553820').line([(7, 0), (7, 15)], '553820').line([(11, 0), (11, 15)], '553820').line([(15, 0), (15, 15)], '553820')))
    save(B, 'item/unfinished_armour', C().poly([(3, 3), (6, 3), (8, 5), (10, 3), (13, 3), (13, 7), (11, 7), (11, 13), (5, 13), (5, 7), (3, 7)], 'a0a4aa').line([(5, 9), (11, 9)], '8a4f2a').line([(8, 6), (8, 12)], '6b7076').image())
    dark = bricks('55565e', '35363b', 3)
    save(B, 'block/foundry_front', over(dark, C().rect(3, 4, 12, 12, '1a1614').rect(3, 9, 12, 12, 'ff9a24').rect(3, 8, 12, 8, 'ffe070')))
    save(B, 'block/foundry_side', dark)
    save(B, 'block/foundry_top', over(dark, C().rect(2, 2, 13, 13, 'd8641a').dots([(4, 5), (9, 4), (11, 9), (6, 11)], 'ffe070')))
    save(B, 'block/foundry_tap', over(dark, C().rect(6, 3, 9, 8, 'aab0b6').rect(7, 9, 8, 15, 'ff9a24')))
    for n in ('arrowhead', 'ingot'):
        v = C().rect(1, 2, 14, 13, 'c4a884')
        {'arrowhead': lambda: v.poly([(7, 4), (10, 11), (5, 11)], '7d6446'), 'ingot': lambda: v.rect(4, 6, 11, 10, '7d6446'),}[n]()
        save(B, f'item/{n}_mould', v.image())
    save(B, 'block/molten_metal', over(noise('f07a1a', .1), C().line([(0, 4), (6, 5), (15, 3)], 'ffd54a').line([(0, 11), (9, 10), (15, 12)], 'ffd54a')))
    save(B, 'block/crucible', over(noise('5a5550', .07), C().rect(0, 0, 15, 2, '7d766e').rect(0, 13, 15, 15, '3f3b37')))
    save(B, 'item/cooling_inlay', C().poly([(3, 3), (12, 3), (12, 9), (8, 13), (7, 13), (3, 9)], '5fc4c0').line([(5, 5), (10, 9)], 'c8f4f0').line([(10, 5), (5, 9)], 'c8f4f0').image())
    for n, c in (('fur_lining', 'efe8d8'), ('cooling_inlay', '5fc4c0')):
        im = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        edge = lambda s, x, y, w, h: mul(c, 1) if s not in ('top', 'bottom') and y in (0, h - 1) else None
        for a in ((16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4)):
            box(im, *a, edge)
        save(B, f'models/armor/{n}_overlay', im)
    save(B, 'item/iron_trigger', C().line([(3, 4), (12, 4)], M['iron'], 2).line([(8, 5), (6, 9), (8, 12)], M['iron'], 2).dots([(4, 4), (11, 4)], '5b6066').image())
    save(B, 'item/nails', C().line([(4, 12), (7, 4)], M['iron']).line([(8, 13), (9, 5)], M['iron']).line([(12, 12), (11, 4)], M['iron']).line([(6, 4), (8, 4)], M['iron']).line([(10, 3), (12, 3)], M['iron']).image())
    save(B, 'item/leather_straps', C().line([(3, 4), (12, 7)], '8a4f2a', 2).line([(3, 9), (12, 12)], '8a4f2a', 2).rect(10, 5, 12, 7, 'd9b84a').image())
