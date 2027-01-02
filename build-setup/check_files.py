"""Looks for mistakes in all the data files, without starting the game. Run: python3 build-setup/check_files.py

Finds recipes and loot tables with items that don't exist, texts and pictures that are missing or unused,
and blocks that drop nothing. Items from Minecraft itself aren't checked, because its files aren't here.
"""
import collections
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MODS = {}
for folder in [ROOT / 'rhylib', *sorted(ROOT.glob('rhys-*-mod'))]:
    if (folder / 'src').exists():
        MODS[re.search(r'mod_id=(\S+)', (folder / 'gradle.properties').read_text())[1]] = folder

problems = []


def problem(where, what):
    problems.append(f'{where}: {what}')


def files(folder, *ways):
    for way in ways:
        yield from sorted(folder.glob(way))


def strings(value, key=None):
    """Every string in a piece of json, with the name it's stored under."""
    if isinstance(value, dict):
        for name, inner in value.items():
            yield from strings(inner, name)
    elif isinstance(value, list):
        for inner in value:
            yield from strings(inner, key)
    elif isinstance(value, str):
        yield key, value


def conditional(data):
    """Which of our mods a file only loads together with."""
    return set(re.findall(r'"modid": *"(\w+)"', json.dumps(data.get('neoforge:conditions', [])))) if isinstance(data, dict) else set()


# Everything that has an item model exists as an item, and everything with a blockstate as a block.
items, blocks, languages, java = {}, {}, {}, {}
for mod, folder in MODS.items():
    assets = folder / 'src/main/resources/assets' / mod
    items[mod] = {f.stem for f in files(assets, 'models/item/*.json')}
    blocks[mod] = {f.stem for f in files(assets, 'blockstates/*.json')}
    language = assets / 'lang/en_us.json'
    pairs = json.loads(language.read_text(), object_pairs_hook=lambda p: p) if language.exists() else []
    for name, count in collections.Counter(name for name, _ in pairs).items():
        if count > 1:
            problem(mod, f'the text {name} is there {count} times')
    languages[mod] = dict(pairs)
    java[mod] = '\n'.join(f.read_text() for f in files(folder, 'src/main/java/**/*.java') if 'gametest' not in str(f) and '/scene/' not in str(f))


def exists(name, kinds):
    mod, _, path = name.partition(':')
    return mod not in MODS or any(path in kind[mod] for kind in kinds)


tags = collections.defaultdict(set)
for mod, folder in MODS.items():
    for f in files(folder, 'src/main/resources/data/*/tags/**/*.json'):
        space = f.relative_to(folder / 'src/main/resources/data').parts[0]
        kind, name = f.relative_to(folder / 'src/main/resources/data' / space / 'tags').as_posix().split('/', 1)
        tags[kind].add(f'{space}:{name[:-5]}')

for mod, folder in MODS.items():
    resources = folder / 'src/main/resources'
    assets = resources / 'assets' / mod
    text = languages[mod]
    for f in files(resources, '**/*.json'):
        where = f.relative_to(ROOT).as_posix()
        try:
            data = json.loads(f.read_text())
        except ValueError as e:
            problem(where, f"can't be read: {e}")
            continue
        parts = f.relative_to(resources).parts
        if parts[0] != 'data':
            continue
        others = {other for _, name in strings(data) for other in re.findall(r'^#?(rhys_\w+):', name)} - {mod}
        optional = conditional(data) | {name.split(':')[0].lstrip('#') for name in re.findall(r'"id": *"(#?rhys_[^"]+)", *"required": *false', json.dumps(data))}
        # The villagers leave out goods from mods that aren't there.
        if parts[2] == 'trades':
            for key, name in strings(data):
                if key == 'item' and not exists(name, (items, blocks)):
                    problem(where, f'{name} does not exist')
            continue
        # Skill trees skip what isn't there, because it can be missing or not made yet. Only the page's own mod is certain.
        if parts[2] == 'skills':
            for name, box in data['boxes'].items():
                for other in box['after']:
                    if other not in data['boxes']:
                        problem(where, f'{name} comes after {other}, which does not exist')
            continue
        # Handing a file to another mod by putting it in its folder is fine too.
        for other in others - optional - {parts[1]}:
            problem(where, f'needs {other}, but would also be loaded without it')
        if parts[2] in ('recipe', 'loot_table', 'loot_modifiers', 'advancement') or parts[2] == 'neoforge':
            for key, name in strings(data):
                if key in ('item', 'name', 'id', 'items') and re.match(r'rhys_\w+:[a-z0-9_/]+$', name) and not exists(name, (items, blocks)) and not (key == 'name' and name in tags['item']):
                    problem(where, f'{name} does not exist')
                if key == 'tag' and name.startswith('rhys_') and name not in tags['item'] and name not in tags['block']:
                    problem(where, f'the tag {name} does not exist')
        if parts[2] == 'tags':
            for key, name in strings(data):
                kinds = {'item': (items, blocks), 'block': (blocks,)}.get(parts[3])
                if name.startswith('#rhys_'):
                    if name[1:] not in tags[parts[3]]:
                        problem(where, f'the tag {name} does not exist')
                elif kinds and re.match(r'rhys_\w+:', name) and not exists(name, kinds):
                    problem(where, f'{name} does not exist')

    # Pictures
    pictures = {}
    for kind in ('textures', 'placeholder-textures'):
        for f in files(folder / kind, '**/*.png'):
            pictures.setdefault(f.relative_to(folder / kind).as_posix()[:-4], f)
    used = set()
    # Pictures the game makes by recolouring others, see placeholder_art/recolour.py.
    recoloured = set()
    for f in files(assets.parent, 'minecraft/atlases/*.json'):
        for source in json.loads(f.read_text())['sources']:
            for texture in source['textures']:
                recoloured |= {f'{texture}_{ending}' for ending in source['permutations']}
                used |= {texture.split(':')[1]} if texture.startswith(mod + ':') else set()
                if texture.startswith(mod + ':') and texture.split(':')[1] not in pictures:
                    problem(f'{mod} recolouring', f'the picture {texture} is missing')
    models = {f.relative_to(assets / 'models').as_posix()[:-5]: json.loads(f.read_text()) for f in files(assets, 'models/**/*.json')}
    for name, model in models.items():
        for _, texture in strings(model.get('textures', {})):
            if '_rhys_' in texture and texture not in recoloured:
                problem(f'{mod} model {name}', f'nothing makes the picture {texture}')
            if texture.startswith(mod + ':'):
                used.add(texture.split(':')[1])
                if texture.split(':')[1] not in pictures and texture not in recoloured:
                    problem(f'{mod} model {name}', f'the picture {texture} is missing')
        for parent in [model.get('parent', ''), *[o['model'] for o in model.get('overrides', [])]]:
            if parent.startswith(mod + ':') and parent.split(':')[1] not in models:
                problem(f'{mod} model {name}', f'the model {parent} is missing')
    for f in files(assets, 'blockstates/*.json'):
        for key, name in strings(json.loads(f.read_text())):
            if key == 'model' and name.startswith(mod + ':') and name.split(':')[1] not in models:
                problem(f'{mod} block {f.stem}', f'the model {name} is missing')
    for f in files(assets, 'particles/*.json'):
        used |= {'particle/' + name.split(':')[1] for _, name in strings(json.loads(f.read_text()))}
    for f in files(assets, 'sea/*.json'):
        # The animals in the sea, which aren't ordinary models.
        name = json.loads(f.read_text())['texture'].split(':')[1]
        used.add(name)
        if name not in pictures:
            problem(f'{mod} animal {f.stem}', f'the picture {name} is missing')
    for name in sorted(set(pictures) - used):
        # Pictures that the code uses by name, sometimes put together from pieces.
        last = name.split('/')[-1]
        pieces = [last] + [last[:i] for i, c in enumerate(last) if c == '_' and i > 2] + [last[i + 1:] for i, c in enumerate(last) if c == '_']
        if name.startswith(('models/armor', 'entity/villager/', 'armour/shield/')) or any(f'{p}' in java[mod] for p in pieces if len(p) > 2):
            continue
        problem(mod, f'the picture {name} is never used')

    # Texts
    for item in sorted(items[mod]):
        if f'item.{mod}.{item}' not in text and f'block.{mod}.{item}' not in text and not re.search(rf'"{mod}:item/{item}"', json.dumps([m.get('overrides', []) for m in models.values()])):
            problem(mod, f'{item} has no name')
    for block in sorted(blocks[mod]):
        if f'block.{mod}.{block}' not in text:
            problem(mod, f'the block {block} has no name')
        table = resources / f'data/{mod}/loot_table/blocks/{block}.json'
        if not table.exists() and block not in java[mod].replace('noLootTable', ''):
            problem(mod, f'the block {block} drops nothing')
        elif not table.exists() and not re.search(r'List<ItemStack> getDrops|noLootTable', java[mod]):
            problem(mod, f'the block {block} drops nothing')
    for key in sorted(set(re.findall(rf'"((?:\w+\.)+{mod}(?:\.\w+)+)"', java[mod]))):
        if key not in text and not key.startswith(('mixin', 'config.')):
            problem(mod, f'the text {key} is missing')
    for key, value in text.items():
        if not value.strip() and key not in ('status.rhys_blacksmithing.idle', 'screen.rhys_villagers.feeling.neutral'):
            problem(mod, f'the text {key} is empty')
        start = [key[:i] for i, c in enumerate(key) if c in '._'] + [key]
        if key.startswith(('item.', 'block.', 'entity.')):
            name = key.split('.')[2]
            if key.count('.') == 2 and key not in ('item.rhys_villagers.letter', 'item.rhys_villagers.road_map') and key.startswith(('item.', 'block.')) and name not in items[mod] | blocks[mod]:
                problem(mod, f'the text {key} is for something that does not exist')
        elif key.startswith(f'effect.{mod}.'):
            # The game puts these together from the effect's name.
            if f'"{key.split(".")[2]}"' not in java[mod]:
                problem(mod, f'the text {key} is for an effect that does not exist')
        elif key.startswith('biome.'):
            space, name = key.split('.')[1:]
            if not (resources / f'data/{space}/worldgen/biome/{name}.json').exists():
                problem(mod, f'the text {key} is for a biome that does not exist')
        elif key.startswith('generator.'):
            # The name of a world type.
            space, name = key.split('.')[1:]
            if not (resources / f'data/{space}/worldgen/world_preset/{name}.json').exists():
                problem(mod, f'the text {key} is for a world type that does not exist')
        elif not key.startswith('death.attack.') and '.configuration.' not in key and not any(s in java[mod] for s in start[1:] if s.count('.') >= 2 or s == key) and not any(f'"{s}."' in java[mod] for s in start):
            problem(mod, f'the text {key} is never used')

for line in problems:
    print(line)
print(f'{len(problems)} problems in {sum(len(i) for i in items.values())} items and {sum(len(b) for b in blocks.values())} blocks')
sys.exit(bool(problems))
