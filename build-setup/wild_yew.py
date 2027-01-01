"""Draws the shapes that wild yews can have with Dynamic Trees. Run: python3 build-setup/wild_yew.py

Dynamic Trees grows wild trees from codes, one row of steps for each shape. See the JoCode class in its source:
0 to 5 are down, up, north, south, west and east, 6 begins a side branch, and 7 ends it. Two steps share a letter.
"""
import pathlib
import random

LETTERS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/'
STEPS = [(0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1), (-1, 0, 0), (1, 0, 0)]
OUT = pathlib.Path(__file__).resolve().parent.parent / 'rhys-terrain-mod/src/main/resources/trees/dynamictrees/jo_codes/wild_yew.txt'


def add(a, step):
    return tuple(x + y for x, y in zip(a, STEPS[step]))


def grow(radius, rng):
    """Low and wide, with long branches that start close to the ground."""
    tall = round(2.5 + radius * 0.85 + rng.random())
    tree = {(0, 1, 0): []}

    def step(here, way):
        there = add(here, way)
        # Branches that touch each other would grow together.
        if there in tree or any(add(there, side) in tree and add(there, side) != here for side in range(6)) or there[1] < 2:
            return None
        tree[here].append((way, there))
        tree[there] = []
        return there

    trunk = [(0, 1, 0)]
    for _ in range(tall):
        bend = radius > 4 and len(trunk) > 2 and rng.random() < 0.2
        there = step(trunk[-1], rng.choice([2, 3, 4, 5]) if bend else 1)
        if there:
            trunk.append(there)

    def reach(y):
        return (radius - 1.6) * (1 - 0.55 * max(0, y / tall - 0.35) ** 1.5)

    def branch(here, way, left):
        while left > 0:
            turn = rng.random()
            there = step(here, 1 if turn < 0.22 else rng.choice([2, 3, 4, 5]) if turn < 0.42 else way)
            if there and (there[0] ** 2 + there[2] ** 2) ** 0.5 > reach(there[1]) + 0.5:
                tree[here].pop()
                del tree[there]
                there = None
            left -= 1
            if there:
                if rng.random() < 0.45 and left > 0:
                    branch(there, rng.choice([2, 3, 4, 5]), left - 1)
                here = there

    for here in trunk[1:]:
        for way in rng.sample([2, 3, 4, 5], 4):
            if radius > 2 and rng.random() < 0.72:
                there = step(here, way)
                if there:
                    branch(there, way, radius + 1)
    return tree


def write(tree, here=(0, 1, 0)):
    steps = []
    ways = tree[here]
    for i, (way, there) in enumerate(ways):
        inner = [way, *write(tree, there)]
        steps += inner if i == len(ways) - 1 else [6, *inner, 7]
    return steps


def code(tree):
    steps = [1, *write(tree)]
    steps += [7] * (len(steps) % 2)
    return ''.join(LETTERS[a << 3 | b] for a, b in zip(steps[::2], steps[1::2]))


if __name__ == '__main__':
    rng = random.Random(7)
    rows = []
    for radius in range(2, 9):
        shapes = [grow(radius, rng) for _ in range(120)]
        # Full ones look the most like yews, but the very fullest are just a thicket.
        shapes.sort(key=lambda tree: sum(not ways for ways in tree.values()), reverse=True)
        rows += [f'{radius}:{code(tree)}' for tree in shapes[30:46]]
        print(radius, 'branch blocks', len(shapes[30]), 'ends', sum(not ways for ways in shapes[30].values()), 'tall', max(y for _, y, _ in shapes[30]))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text('\n'.join(rows) + '\n')
