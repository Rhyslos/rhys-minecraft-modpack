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
2. **Rivers:** every 125 blocks there's a point that sends its water to the lowest point around it. The land is then shaped to meet the water, so it never floats or leaks.
3. **Villages:** the gentlest of 24 spots in each area. The ground there is evened out a little, so it still fits the hills around it.
4. **Roads:** made by the [Villagers mod](villagers.md), which searches for the easiest way through the land.
5. **Ledges:** the land is cut to fit the roads.

Minecraft builds the land from the plan, with its own caves, ores, biomes and structures.

## What's in it right now

| Part | How it is |
| --- | --- |
| World height | Open up to 560, instead of 320 |
| Ordinary mountains | About 115 blocks above the land around them |
| Really tall ranges | Rare. About 360 blocks above the land, with the highest peaks around 500. |
| Hills | Most of the land. It usually goes up or down 20 to 55 blocks within a short walk, with some calmer plains in between. |
| Seas | Drop off quickly from the shore, and are about 25 blocks deep in most places and 45 in the deepest |
| Coasts | Mostly sand all the way to the water, and some with a grassy edge above it |
| Rivers | Always run downhill, join up, and end in the sea or a lake. There's nearly always one within 200 blocks, since that's the safest water to drink. |
| Waterfalls | Where a river drops 12 blocks or more between two bends |
| Forests | Most wild trees are about as tall as the spruces in a taiga, on a trunk one log thick, and each kind keeps its own look. Only ancient yews have a thick trunk. Near houses and roads they're ordinary, and so are trees from saplings. |
| Yew | Single trees in forests, mostly where it's hilly, and a rare grove with a few ancient ones. The wood for longbows and the warbow. |
| Trees in the mountains | Get fewer from about 25 blocks up, and stop at 55. None on cliffs. |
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

| [Dynamic Trees](https://modrinth.com/mod/dynamictrees) | Not needed, but it works together with this mod. Then it grows all the wild trees, and they still get fewer up the mountains and keep off cliffs and roads. Yews grow its way too, as single trees and not in groves. Tested with version 1.7.2, which keeps the square of some plains villages where Minecraft 1.21 can't find it, so those had no streets or houses. Our mod has a copy in the right place. |

## Later

- **Yew by the church:** an old one in some villages. People could mind if you cut it down.
- **More from yew:** stairs, slabs, doors and the rest of the wood set.
- **Keeps:** ruins or a stronghold on a mountain shoulder, with a ledge road up to it. Needs at least one building.
- **Villages in terraces:** built up a hillside on purpose, instead of on the gentlest ground.

## Open questions

- Are 115, 9 and 55 the right numbers for peaks, ledges and the treeline?
