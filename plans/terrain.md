# Rhy's Terrain Mod

A world that looks like a place in a fantasy book: mountain ranges that build up slowly, rivers that run to the sea, and roads that follow the land. Think of Kaer Morhen and Middle-earth.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## What we're going for

- **Nothing starts from nowhere.** Hills become foothills, and foothills become mountains.
- **Everything fits together.** Rivers, villages and roads are planned on one map before any land is made.
- **Biomes stay as they are.** Same size as in normal Minecraft, and no tiny spots of one biome in another.
- **Use it without getting lost in it.** Mountains have flat shelves to build on, and roads over them.

## How it works

Pick the world type **Rhy's World** when you make a world. Older worlds aren't changed.

The plan is made in layers, and each one only looks at the ones above it:

1. **Land:** seas, lowlands, hills and mountain ranges.
2. **Rivers:** the large ones follow a slow, winding noise line, like in Minecraft's own worlds. Such a line never ends and never starts out of nowhere, and the land opens up into a valley around it. Small streams run down to them from the hills.
3. **Villages:** the gentlest of 24 spots in each area. The ground there is evened out a little, so it still fits the hills around it. Two villages are never closer than 300 blocks.
4. **Roads:** made by the [Villagers mod](villagers.md), which searches for the easiest way through the land.
5. **Ledges:** the land is cut to fit the roads.

Minecraft builds the land from the plan, with its own caves, ores and structures, and its own biomes apart from the forests in the mountains.

## What's in it right now

| Part | How it is |
| --- | --- |
| World height | Open up to 560, instead of 320 |
| Ordinary mountains | About 115 blocks above the land around them, on around a tenth of the land |
| Really tall ranges | Rare. About 360 blocks above the land, with the highest peaks around 500. |
| Hills | Most of the land, with some calmer plains in between |
| Seas | Drop off quickly from the shore, and are about 25 blocks deep in most places and 45 in the deepest |
| Coasts | Sand, grass down to the water, bare rock, or cliffs up to about 35 blocks high with pillars of rock in the sea below |
| Large rivers | Wind through the whole land and out into the sea, from small creeks to wide rivers between mountains. Now and then one spreads out into a long lake. Usually within 150 blocks, since that's the safest water to drink. |
| Streams | Start up in the hills and always reach a large river or the sea |
| Waterfalls | Where a river drops 12 blocks or more between two bends |
| Forests | Most wild trees are about as tall as the spruces in a taiga, on a trunk one log thick, and each kind keeps its own look. Only ancient yews have a thick trunk. Near houses and roads they're ordinary, and so are trees from saplings. |
| Yew | Single trees in forests, mostly where it's hilly, and a rare grove with a few ancient ones. The wood for longbows and the warbow. |
| Forests in the mountains | Spruce forest the highest up, then mixed forest, and then whatever is in the lowlands. Dry mountains stay open. |
| Mixed Forest | A biome of its own, with spruce, birch, oak and now and then a yew. Only on hillsides. |
| Treeline | Most trees get fewer from about 25 blocks up and stop at 55. Spruces go on to about 95. None on cliffs. |
| Inland cliffs | Here and there the lowlands drop straight down about 19 blocks |
| River banks | Level with the water in most places, so you can walk right out |
| Springs | No lava out of mountainsides, and only a few with water. Caves are as always. |
| Ledges | 9 blocks wide where a road crosses a steep mountainside. The road takes 3. |
| Village houses | Stand on stone when the ground slopes away under them |

- **Settings:** the numbers are in `serverconfig/rhys_terrain-server.toml`, with one for how big everything is. Change them before the world is used, because new land won't fit the old land afterwards.
- **Commands** for operators: `/terrain peak` and `/terrain waterfall` find good places nearby.
- **On a server:** write `level-type=rhys_terrain\:rhys_world` in `server.properties` before the world is made.

## With and without the other mods

| Without | What happens |
| --- | --- |
| Villagers | No roads and no ledges. Everything else is the same. |
| This mod | The Villagers mod still searches for the best way for its roads, and digs a little where it has to. |

Other mods that change the shape of the land, like Terralith and Tectonic, don't work together with this world type.


## Later

- **Yew by the church:** an old one in some villages. People could mind if you cut it down.
- **More from yew:** stairs, slabs, doors and the rest of the wood set.
- **Keeps:** ruins or a stronghold on a mountain shoulder, with a ledge road up to it. Needs at least one building.
- **Villages in terraces:** built up a hillside on purpose, instead of on the gentlest ground.

## Open questions

- Are 115, 9 and 55 the right numbers for peaks, ledges and the treeline?
