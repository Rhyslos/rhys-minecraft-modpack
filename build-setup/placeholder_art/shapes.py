"""Reusable item shapes. Each returns a Canvas, so they can be combined and recoloured."""
from draw import Canvas, mul

WOOD, DARK_WOOD = '8a6236', '5f4124'
METALS = dict(copper='c8704a', bronze='b98a3c', iron='c9ccd0', steel='7f8a98', mithril='abbfdf', sinanite='4f9a6e', netherite='4b4148', tin='d5dbd8', gold='f0c840', silver='ccd4dd', dark_silver='74747a', black_steel='2e3038')


def C():
    return Canvas()


# Tools and weapons, held from the bottom left
def handle(c, a=(2, 13), b=(11, 4), color=WOOD):
    return c.line([a, b], color, 2)


def pickaxe_head(c, m): return c.poly([(4, 3), (8, 2), (12, 3), (13, 7), (13, 11), (12, 11), (11, 7), (9, 5), (4, 4)], m)
def axe_head(c, m): return c.poly([(6, 2), (9, 2), (12, 5), (11, 7), (9, 9), (5, 8), (4, 5)], m)
def shovel_head(c, m): return c.poly([(9, 3), (12, 2), (13, 3), (12, 6), (10, 7), (8, 5)], m)
def hoe_head(c, m): return c.poly([(5, 2), (11, 2), (13, 4), (12, 5), (10, 4), (5, 4)], m)
def pickaxe(m): return pickaxe_head(handle(C()), m)
def axe(m): return axe_head(handle(C()), m)
def shovel(m): return shovel_head(handle(C()), m)
def hoe(m): return hoe_head(handle(C()), m)


def sword(m, grip=DARK_WOOD, guard=None):
    return C().line([(5, 10), (13, 2)], m, 3).line([(2, 13), (5, 10)], grip, 2).line([(3, 8), (7, 12)], guard or mul(m, .7), 2)


def two_handed_sword(m):
    return C().line([(6, 9), (14, 1)], m, 3).line([(1, 14), (6, 9)], DARK_WOOD, 2).line([(3, 6), (9, 12)], mul(m, .7), 1).dots([(1, 14)], 'd9b84a')


def dagger(m): return C().line([(7, 8), (12, 3)], m, 2).line([(4, 11), (7, 8)], DARK_WOOD, 2).line([(5, 7), (8, 10)], mul(m, .7), 1)
def battle_axe(m): return handle(C(), (2, 13), (12, 3)).poly([(5, 2), (8, 5), (7, 8), (3, 7), (3, 4)], m).poly([(8, 8), (10, 8), (13, 11), (11, 13), (8, 12)], m)
def spear(m): return C().line([(1, 14), (11, 4)], WOOD, 1).poly([(10, 3), (14, 1), (12, 5), (11, 6), (9, 4)], m)
def hammer(m): return handle(C(), (3, 13), (10, 6)).poly([(6, 4), (9, 1), (14, 6), (11, 9)], m)
def knife(m, grip=DARK_WOOD): return C().poly([(6, 8), (12, 2), (13, 4), (12, 7), (8, 10)], m).line([(3, 12), (6, 9)], grip, 2)


# Metal parts
PARTS = dict(
    pickaxe_head=lambda m: C().poly([(2, 8), (5, 5), (8, 4), (11, 5), (14, 8), (13, 9), (8, 7), (3, 9)], m),
    axe_head=lambda m: C().poly([(4, 4), (9, 3), (12, 6), (12, 10), (9, 12), (4, 11), (6, 7)], m),
    shovel_head=lambda m: C().poly([(5, 3), (10, 3), (11, 8), (8, 12), (7, 12), (4, 8)], m),
    hoe_head=lambda m: C().poly([(3, 5), (12, 5), (12, 10), (10, 10), (10, 8), (3, 8)], m),
    blade=lambda m: C().line([(3, 12), (12, 3)], m, 3),
    armour_plate=lambda m: C().poly([(3, 3), (12, 3), (12, 9), (8, 13), (7, 13), (3, 9)], m).line([(5, 5), (10, 5)], mul(m, .8)),
    skull_cap=lambda m: C().poly([(3, 11), (3, 7), (5, 4), (10, 4), (12, 7), (12, 11)], m).line([(3, 10), (12, 10)], mul(m, .75)).line([(7, 4), (7, 9)], mul(m, 1.2)),
    visor=lambda m: C().poly([(2, 5), (13, 5), (12, 9), (8, 13), (7, 13), (3, 9)], m).line([(4, 7), (6, 7)], mul(m, .4)).line([(9, 7), (11, 7)], mul(m, .4)).dots([(6, 10), (9, 10), (7, 11)], mul(m, .5)),
    cuisses=lambda m: C().poly([(2, 2), (6, 2), (6, 11), (4, 13), (2, 11)], m).poly([(9, 2), (13, 2), (13, 11), (11, 13), (9, 11)], m).line([(2, 9), (6, 9)], mul(m, .75)).line([(9, 9), (13, 9)], mul(m, .75)),
    greaves=lambda m: C().poly([(3, 3), (6, 3), (6, 12), (3, 12)], m).poly([(9, 3), (12, 3), (12, 12), (9, 12)], m).line([(4, 3), (4, 12)], mul(m, 1.2)).line([(10, 3), (10, 12)], mul(m, 1.2)),
    sabatons=lambda m: C().poly([(3, 5), (6, 5), (6, 12), (1, 12), (1, 10)], m).poly([(9, 5), (12, 5), (14, 10), (14, 12), (9, 12)], m).line([(2, 10), (5, 10)], mul(m, .75)).line([(10, 10), (13, 10)], mul(m, .75)),
    pauldrons=lambda m: C().poly([(1, 8), (3, 4), (6, 4), (7, 8), (6, 10), (2, 11)], m).poly([(9, 8), (10, 4), (13, 4), (14, 8), (13, 11), (9, 10)], m).line([(3, 7), (5, 7)], mul(m, 1.2)).line([(11, 7), (13, 7)], mul(m, 1.2)),
    breastplate=lambda m: C().poly([(3, 3), (5, 3), (7, 5), (8, 5), (10, 3), (12, 3), (13, 7), (11, 13), (4, 13), (2, 7)], m).line([(7, 6), (7, 12)], mul(m, .8)).line([(4, 8), (11, 8)], mul(m, .88)),
    gauntlets=lambda m: C().poly([(1, 4), (6, 3), (6, 8), (6, 12), (3, 13), (2, 9)], m).poly([(9, 3), (14, 4), (13, 9), (12, 13), (9, 12), (9, 8)], m).line([(2, 8), (6, 7)], mul(m, .75)).line([(9, 7), (13, 8)], mul(m, .75)),
)


# Things
def ingot(m): return C().poly([(4, 6), (12, 4), (14, 8), (6, 11), (2, 9)], m).line([(3, 9), (13, 6)], mul(m, 1.25))
def nugget(m): return C().poly([(6, 6), (9, 5), (11, 7), (10, 10), (7, 11), (5, 9)], m)
def raw_nugget(m, rock='77706a'): return C().poly([(4, 6), (8, 4), (12, 6), (12, 10), (8, 12), (4, 11)], rock).poly([(6, 6), (9, 6), (10, 9), (7, 10)], m).dots([(11, 7), (5, 10), (10, 11)], m)
def hide(c): return C().poly([(3, 2), (6, 4), (9, 4), (12, 2), (13, 4), (11, 7), (11, 9), (13, 12), (11, 13), (8, 11), (7, 11), (4, 13), (2, 12), (4, 9), (4, 7), (2, 4)], c)
def folded(c): return C().poly([(3, 5), (11, 3), (13, 6), (13, 10), (5, 13), (2, 10)], c).line([(3, 8), (13, 6)], mul(c, .75))
def coil(c): return C().ring(3, 3, 12, 12, c, 2).ring(6, 6, 9, 9, mul(c, .85), 1).line([(10, 11), (13, 13)], c)
def pouch(c, tie='c9b27a'): return C().poly([(5, 5), (10, 5), (13, 9), (12, 13), (3, 13), (2, 9)], c).rect(5, 3, 10, 4, mul(c, 1.1)).line([(5, 5), (10, 5)], tie)
def pile(c): return C().poly([(2, 12), (5, 8), (8, 6), (11, 9), (13, 12)], c).dots([(6, 9), (9, 8), (10, 11), (4, 11)], mul(c, .8))
def flask(c, glass='c5dbe0'): return C().rect(6, 2, 9, 5, glass).oval(3, 5, 12, 13, glass).poly([(4, 9), (11, 9), (10, 12), (5, 12)], c).rect(6, 1, 9, 2, DARK_WOOD)
def mug(c, foam='f2ead2'): return C().rect(3, 4, 10, 13, WOOD).rect(4, 3, 9, 5, foam).rect(4, 6, 9, 8, c).arc(9, 6, 13, 11, 270, 90, DARK_WOOD, 1)
def bowl(c, bits=(), top=None): return C().oval(2, 4, 13, 9, c).dots(list(bits), top or mul(c, 1.4)).poly([(2, 8), (13, 8), (11, 12), (4, 12)], WOOD)
def plate(): return C().oval(1, 6, 14, 13, 'd9d4c8')
def book(c, sign=None):
    b = C().poly([(3, 3), (11, 2), (13, 3), (13, 12), (5, 13), (3, 12)], c).line([(5, 13), (13, 12)], 'e8dfc4').line([(4, 3), (4, 12)], mul(c, .7))
    return b.poly([(9, 5), (11, 7), (9, 10), (7, 7)], sign) if sign else b
def page(c='e6d9b0', ink='6b5535'): return C().rect(3, 2, 12, 13, c).line([(5, 5), (10, 5)], ink).line([(5, 7), (9, 7)], ink).line([(5, 9), (10, 9)], ink)
def gem(c): return C().poly([(5, 3), (10, 3), (13, 6), (8, 13), (7, 13), (2, 6)], c).poly([(5, 3), (10, 3), (9, 6), (6, 6)], mul(c, 1.3))
def shard(c): return C().poly([(8, 1), (11, 5), (9, 13), (6, 13), (4, 7)], c).line([(8, 2), (7, 12)], mul(c, 1.4))
def staff(orb, wood=DARK_WOOD): return C().line([(2, 14), (10, 5)], wood, 2).oval(8, 1, 13, 6, orb).dots([(7, 4), (10, 7)], 'd9b84a')
def seeds(c): return C().oval(3, 5, 5, 7, c).oval(8, 3, 10, 5, c).oval(10, 8, 12, 10, c).oval(5, 10, 7, 12, c)
def berry(c, n=1):
    b = C()
    for x, y in ([(4, 5)] if n == 1 else [(2, 6), (8, 4), (6, 9)]):
        s = 7 if n == 1 else 4
        b.oval(x, y, x + s, y + s, c)
    return b.line([(8, 4), (10, 2)], '4e7d32')
def fruit(c, shape='round'):
    b = C().poly([(7, 4), (9, 4), (10, 7), (12, 10), (11, 13), (5, 13), (4, 10), (6, 7)], c) if shape == 'pear' else C().oval(3, 4, 12, 13, c)
    return b.line([(8, 4), (9, 1)], DARK_WOOD).poly([(9, 2), (13, 1), (11, 4)], '5b9438')
def mushroom(cap, stem='e6dcc2', wide=0): return C().rect(6, 8, 9, 13, stem).poly([(2 - wide, 8), (4, 4), (7, 2), (9, 2), (12, 4), (13 + wide, 8)], cap)

# Clothing icons
def helmet(c): return C().poly([(4, 3), (11, 3), (13, 6), (13, 11), (10, 11), (10, 8), (5, 8), (5, 11), (2, 11), (2, 6)], c)
def chestplate(c): return C().poly([(2, 3), (5, 3), (7, 5), (8, 5), (10, 3), (13, 3), (14, 7), (11, 8), (11, 13), (4, 13), (4, 8), (1, 7)], c)
def leggings(c): return C().poly([(4, 2), (11, 2), (12, 13), (9, 13), (8, 6), (7, 6), (6, 13), (3, 13)], c)
def boots(c): return C().poly([(3, 4), (6, 4), (6, 12), (1, 12), (1, 10), (3, 9)], c).poly([(9, 4), (12, 4), (12, 9), (14, 10), (14, 12), (9, 12)], c)
def hood(c): return C().poly([(7, 1), (10, 2), (13, 7), (13, 13), (2, 13), (2, 7), (4, 3)], c).oval(5, 5, 10, 12, mul(c, .35))
def robe(c, trim): return C().poly([(5, 2), (10, 2), (14, 8), (12, 10), (11, 8), (13, 14), (2, 14), (4, 8), (3, 10), (1, 8)], c).line([(8, 3), (8, 13)], trim).line([(3, 13), (12, 13)], trim)
def cloak(c, clasp='d9b84a'): return C().poly([(5, 2), (10, 2), (13, 13), (2, 13)], c).dots([(7, 3), (8, 3)], clasp)


# Bows, drawn towards the top left. pull is 0 to 3.
def bow(wood, string, pull, size=0, recurve=False, tips=None):
    c = Canvas()
    a, b = (3 - min(size, 1), 12 + min(size, 1)), (12 + min(size, 1), 3 - min(size, 1))
    belly = (4 - (size > 1), 4 - (size > 1)) if pull < 2 else (5, 5)
    pts = [a, (a[0], 8), belly, (8, b[1]), b]
    c.line(pts, wood, 2)
    if recurve:
        c.dots([(a[0] + 1, a[1] + 1), (b[0] + 1, b[1] + 1)], wood)
    if tips:
        c.dots([a, b], tips)
    k = 8 + pull * 1.5
    c.line([(a[0] + 1, a[1]), (k, k), (b[0], b[1] + 1)], string)
    if pull:
        c.line([(k, k), (3, 3)], 'b99a66').dots([(2, 2), (3, 2), (2, 3)], '8f959c')
    return c


def crossbow(wood, limb, pull, loaded=False, small=0):
    c = Canvas().line([(4 + small, 4 + small), (13 - small, 13 - small)], wood, 3)
    c.line([(2 + small, 10 - small), (3 + small, 3 + small), (10 - small, 2 + small)], limb, 2)
    k = 5 + small + pull * 1.5
    c.line([(3 + small, 10 - small), (k, k), (10 - small, 3 + small)], 'e6e0d0')
    c.dots([(10, 12), (11, 13)], 'aab0b6')
    if loaded:
        c.line([(9, 9), (2, 2)], 'c9b27a').dots([(1, 1), (2, 1), (1, 2)], '9aa0a6')
    return c


def arrow(head, fletching='ece8dc', short=False):
    s = (5, 10) if short else (3, 12)
    return C().line([s, (11, 4)], 'b99a66').poly([(10, 2), (13, 2), (13, 5), (11, 5)], head).line([(s[0] - 1, s[1] - 1), (s[0] + 1, s[1] - 3)], fletching).line([(s[0] + 1, s[1] + 1), (s[0] + 3, s[1] - 1)], fletching)


HEADS = dict(
    flint=lambda: C().poly([(8, 2), (11, 8), (9, 12), (6, 12), (4, 8)], '4a4f57'),
    hunting=lambda: C().poly([(8, 1), (13, 11), (9, 9), (9, 13), (6, 13), (6, 9), (2, 11)], METALS['iron']),
    bodkin=lambda: C().poly([(8, 1), (9, 5), (9, 13), (6, 13), (6, 5)], METALS['steel']),
    fire=lambda: C().rect(6, 5, 9, 12, 'c9b27a').poly([(8, 1), (11, 5), (10, 8), (5, 8), (4, 5)], 'f08a24').dots([(7, 6), (8, 5)], 'ffe070'),
)
HEAD_COLOURS = dict(flint='4a4f57', hunting='c9ccd0', bodkin='7f8a98', fire='f08a24')
