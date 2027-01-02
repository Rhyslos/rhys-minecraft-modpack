"""Lets the game recolour Minecraft's own iron tools and armour, so new metals look like they belong.

No picture from Minecraft is in this repo. There's one palette with the colours iron things have, and one
for each new metal. The game swaps them when it starts, so it also works with resource packs that keep the colours.
The armour pieces Minecraft doesn't have are drawn once here in iron colours, and get recoloured the same way.
"""
import json
from PIL import Image
from draw import REPO, rgb, written

METAL = ['181818', '191919', '2d2d2d', '353535', '444444', '585858', '5e5e5e', '6b6b6b', '727272', '828282', '969696', 'a8a8a8', 'bebebe', 'c1c1c1', 'c6c6c6', 'd8d8d8', 'ffffff']
WOOD = ['281e0b', '493615', '684e1e', '896727']
# What black outline, shadow, dark side, normal, light side and shine become.
STEPS = [0x18, 0x40, 0x80, 0xc2, 0xd8, 0xff]
COLOURS = {
    'copper': ['32130a', '74331d', 'a9532f', 'de7e55', 'f39d77', 'ffd9c4'],
    'bronze': ['2b1a08', '64400f', '9a6a22', 'cf9a3e', 'e6b95f', 'fff0bd'],
    'tin': ['1c2224', '465054', '828f92', 'b6c4c4', 'd0dcda', 'ffffff'],
    'iron': ['181818', '404040', '808080', 'c2c2c2', 'd8d8d8', 'ffffff'],
    'steel': ['0f141b', '2b3542', '525f70', '8291a4', 'a0aec0', 'dfe8f3'],
    'mithril': ['0f1f30', '2c4d6e', '5f8db5', '9ccbec', 'bfe3fa', 'ffffff'],
    'sinanite': ['0a1f16', '1d4a36', '357a5a', '5aa681', '80c4a0', 'd2f3e1'],
    'netherite': ['151011', '2f282a', '463d3e', '5f5759', '766c76', 'a99fab'],
    'silver': ['24282d', '565c64', '98a0a9', 'd3d9e0', 'edf1f5', 'ffffff'],
    'dark_silver': ['101012', '2b2b2e', '47474b', '6c6c71', '8a8a90', 'e2e2e6'],
    'black_steel': ['060608', '131418', '202228', '33353d', '474a54', '9a9daa'],
    'flint': ['0f1012', '26282c', '3c3f45', '565a62', '6e737c', 'a3a9b3'],
}
S, B, CORE = 'rhys-survival-mod', 'rhys-blacksmithing-mod', 'rhylib'
TOOLS = ['pickaxe', 'axe', 'shovel', 'hoe', 'sword']
ARMOUR = ['helmet', 'chestplate', 'leggings', 'boots']

PIECES = {
    'skull_cap': '''
................
................
................
.....######.....
....########....
...##########...
..####-##-####..
..####-##-####..
..####-##-####..
..############..
..------------..
..############..
................
................
................
................''',
    'visor': '''
................
................
................
................
..############..
..############..
..#  ##  ##  #..
..############..
..############..
...##########...
...###-##-###...
....###--###....
.....######.....
......####......
................
................''',
    'pauldrons': '''
................
................
................
..####....####..
.######..######.
.######..######.
#######..#######
#------..------#
#######..#######
.#####....#####.
.-----....-----.
.#####....#####.
..###......###..
................
................
................''',
    'breastplate': '''
................
................
..###......###..
..####....####..
..############..
..############..
...####--####...
...####--####...
...####--####...
...####--####...
....###--###....
....########....
....--------....
....########....
................
................''',
    'gauntlets': '''
................
................
................
.#####....#####.
.#####....#####.
.-----....-----.
..####....####..
..####....####..
.#####....#####.
#######..#######
#.#####..#####.#
..#-#-#..#-#-#..
..#.#.#..#.#.#..
................
................
................''',
    'cuisses': '''
................
................
.######..######.
.######..######.
.######..######.
.------..------.
.######..######.
.######..######.
..#####..#####..
..-----..-----..
..#####..#####..
...####..####...
...###....###...
................
................
................''',
    'greaves': '''
................
................
..####....####..
.######..######.
.##--##..##--##.
.######..######.
..####....####..
..##-#....#-##..
..##-#....#-##..
..##-#....#-##..
..##-#....#-##..
..####....####..
..####....####..
..####....####..
................
................''',
    'sabatons': '''
................
................
................
...####..####...
...####..####...
...----..----...
...####..####...
...####..####...
..#####..#####..
.######..######.
.#-#-##..##-#-#.
.######..######.
.######..######.
................
................
................''',
}


def draw(rows):
    """Shades a shape the way Minecraft does: dark outline, light from the top left. '-' is a groove, '+' a rivet, and a space a hole."""
    rows = rows.strip('\n').split('\n')
    at = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and rows[y][x] in '#-+'
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if rows[y][x] == ' ':
                im.putpixel((x, y), rgb('191919') + (255,))
            if not at(x, y):
                continue
            left, up, right, down = at(x - 1, y), at(x, y - 1), at(x + 1, y), at(x, y + 1)
            if not (left and up and right and down):
                c = '191919' if not (right and down) else '2d2d2d'
            elif rows[y][x] == '-':
                c = '6b6b6b'
            elif rows[y][x] == '+':
                c = '444444'
            elif not (at(x - 2, y) and at(x, y - 2)):
                c = 'ffffff' if not at(x - 2, y) and not at(x, y - 2) else 'd8d8d8'
            elif not (at(x + 2, y) and at(x, y + 2)):
                c = '969696'
            else:
                c = 'c6c6c6'
            im.putpixel((x, y), rgb(c) + (255,))
    return im


def metal(colours, grey):
    v = int(grey[:2], 16)
    for i in range(len(STEPS) - 1):
        if v <= STEPS[i + 1]:
            return blend(colours[i], colours[i + 1], max(v - STEPS[i], 0) / (STEPS[i + 1] - STEPS[i]))
    return rgb(colours[-1])


def blend(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


def palette(mod, name, metals, wood):
    im = Image.new('RGBA', (len(METAL) + len(WOOD), 1))
    for i, c in enumerate(metals):
        im.putpixel((i, 0), tuple(c) + (255,))
    for i, c in enumerate(WOOD):
        im.putpixel((len(METAL) + i, 0), rgb(c) + (255 if wood else 0,))
    folder = REPO / mod / 'src/main/resources/assets' / {S: 'rhys_survival', B: 'rhys_blacksmithing', CORE: 'rhylib'}[mod] / 'textures/palette'
    folder.mkdir(parents=True, exist_ok=True)
    im.save(folder / f'{name}.png')


def atlas(mod, sources):
    file = REPO / mod / 'src/main/resources/assets/minecraft/atlases/blocks.json'
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps({'sources': [{'type': 'minecraft:paletted_permutations', 'palette_key': 'rhylib:palette/iron', 'textures': t, 'permutations': p} for t, p in sources]}, indent=2) + '\n')


def model(mod, name, parent, texture):
    file = REPO / mod / 'src/main/resources/assets' / {S: 'rhys_survival', B: 'rhys_blacksmithing'}[mod] / f'models/item/{name}.json'
    file.write_text(json.dumps({'parent': f'minecraft:item/{parent}', 'textures': {'layer0': texture}}, indent=2) + '\n')


def diagonal(blades):
    """Blades from the lower left to the upper right, as (along, across) from and to, and how wide."""
    grid = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            along, across = (x + 15 - y) / 2, (x - 15 + y) / 2
            for start, end, middle, width in blades:
                wide = width * min(1, (end - along) / 2.5) if end > start else 0
                if start <= along <= end and abs(across - middle) <= wide:
                    grid[y][x] = '-' if abs(across - middle) < .3 and width > .8 else '#'
    return '\n' + '\n'.join(''.join(row) for row in grid)


PIECES['long_blade'] = diagonal([(1, 14.5, 0, 1.5), (1, 2.5, 0, 2.5)])
PIECES['spearhead'] = diagonal([(3, 12.5, 0, 2.6), (1, 4, 0, .6)])
PIECES['dagger_blade'] = diagonal([(3.5, 11.5, 0, 1.2), (3, 4.5, 0, 2)])
PIECES['battle_axe_head'] = '''
................
................
..##........##..
..###......###..
..####....####..
..#####--#####..
..#####--#####..
..#####--#####..
..#####--#####..
..#####--#####..
..####....####..
..###......###..
..##........##..
................
................
................'''


def draw_all():
    palette(CORE, 'iron', [rgb(c) for c in METAL], True)
    every = ['copper', 'bronze', 'iron', 'steel', 'mithril', 'sinanite', 'netherite']
    every += ['silver', 'dark_silver', 'black_steel']
    for m in every + ['tin']:
        ramp = [metal(COLOURS[m], c) for c in METAL]
        palette(B, m, ramp, True)
        palette(B, m + '_part', ramp, False)
    new = [m for m in every if m not in ('iron', 'netherite')]
    atlas(B, [
        ([f'minecraft:item/iron_{t}' for t in TOOLS + ARMOUR + ['ingot']] + [f'rhys_blacksmithing:item/{p}' for p in PIECES], {f'rhys_{m}': f'rhys_blacksmithing:palette/{m}' for m in every + ['tin']}),
        ([f'minecraft:item/iron_{t}' for t in TOOLS], {f'rhys_{m}_part': f'rhys_blacksmithing:palette/{m}_part' for m in every}),
    ])
    for m in new:
        for t in [] if m == 'dark_silver' else ['sword'] if m == 'black_steel' else TOOLS:
            model(B, f'{m}_{t}', 'handheld', f'minecraft:item/iron_{t}_rhys_{m}')
        for t in [] if m == 'dark_silver' else ARMOUR:
            model(B, f'{m}_{t}', 'generated', f'minecraft:item/iron_{t}_rhys_{m}')
    for m in ('tin', 'bronze', 'steel', 'mithril', 'sinanite', 'silver', 'dark_silver', 'black_steel'):
        model(B, f'{m}_ingot', 'generated', f'minecraft:item/iron_ingot_rhys_{m}')
    for m in every:
        if m == 'dark_silver':
            continue
        for t in ['sword'] if m == 'black_steel' else TOOLS:
            model(B, f'{m}_blade' if t == 'sword' else f'{m}_{t}_head', 'generated', f'minecraft:item/iron_{t}_rhys_{m}_part')
        for p in PIECES:
            model(B, f'{m}_{p}', 'generated', f'rhys_blacksmithing:item/{p}_rhys_{m}')
    for p, rows in PIECES.items():
        file = REPO / B / f'placeholder-textures/item/{p}.png'
        draw(rows).save(file)
        written.append(file)
    palette(S, 'flint', [metal(COLOURS['flint'], c) for c in METAL], True)
    atlas(S, [(['minecraft:item/iron_axe'], {'rhys_flint': 'rhys_survival:palette/flint'})])
    model(S, 'flint_axe', 'handheld', 'minecraft:item/iron_axe_rhys_flint')
