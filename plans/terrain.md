# Rhy's Terrain Mod

A world that looks like a place in a fantasy book: mountain ranges that build up slowly, rivers that run to the sea, and roads that follow the land. Think of Kaer Morhen and Middle-earth.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## What we're going for

- **Made to be lived in.** Most of the land is open enough to walk through and build on, and the mountains are something you see and travel to. It has to work on foot, not just from the air.
- **Left to chance.** Plains, lakes, forests and mountains don't know about each other. No place is put together on purpose, so a great one is a real find.
- **Nothing starts from nowhere.** Hills become foothills, and foothills become mountains.
- **Everything fits together.** Rivers, villages and roads are planned on one map before any land is made.
- **Biomes stay as they are.** Same size as in normal Minecraft, and no tiny spots of one biome in another.
- **Use it without getting lost in it.** Mountains have flat shelves to build on, and roads over them.

## How it works

Pick the world type **Rhy's World** when you make a world. Older worlds aren't changed.

The plan is made in layers, and each one only looks at the ones above it:

1. **Land:** seas, lowlands, lakes, hills and mountain ranges.
2. **Rivers:** the large ones follow a slow, winding noise line, like in Minecraft's own worlds. Such a line never ends and never starts out of nowhere, and the land opens up into a valley around it. Small streams run down to them from the hills.
3. **Villages:** the gentlest of 24 spots in each area. The ground there is evened out a little, so it still fits the hills around it. Two villages are never closer than 300 blocks.
4. **Roads:** made by the [Villagers mod](villagers.md), which searches for the easiest way through the land.
5. **Ledges:** the land is cut to fit the roads.

Minecraft builds the land from the plan, with its own caves, ores and structures, and its own biomes apart from the forests in the mountains.

Two things are never changed on purpose: the zigzag climbs, and how roads find their way. Roads along rivers between mountains happen by themselves.

## What's in it right now

| Part | How it is |
| --- | --- |
| World height | Open up to 560, instead of 320, and down to -128, instead of -64 |
| Open land | About half of the land is flat or gentle. Around a quarter is steep. |
| Ordinary mountains | Most end at a height between 130 and 190 |
| Tall ranges | Rare, with tops at 210 to 250, and wider than the ordinary ones |
| Mega mountains | Very rare: at most one in every 10,000 by 10,000 blocks. One wide mountain with the top at 290 to 330, about 1,300 blocks across at the foot and 500 at height 200, and always with snow on top. Large rivers bend around it. Trees grow further up than on other mountains. |
| Kinds of mountains | Some are pointed, and some have a wide open top. Shelves and high valleys with level ground turn up here and there, from 50 to 200 blocks across. |
| Mountain walls | Ledges and cracks, layers of stone, andesite and tuff, and loose stones at the bottom |
| Lakes | Out in the open land, with bays and now and then an island. Sand along parts of the shore. |
| Swamps | In low land, on about 3% of the land |
| Sea floor | Areas 150 to 400 blocks across, each with its own colour in the water: seagrass meadows (6 to 22 deep), coral gardens (8 to 26, only where it's warm), rocky reefs with arches (13 to 46), kelp forests (16 to 42), and open sand between them |
| Seas | Drop off quickly from the shore, and are about 25 blocks deep in most places and 50 far out. Beside a beach you can swim after a few steps. |
| Ocean monuments | Stand on the sea floor, however deep it is |
| Coasts | Sand, grass down to the water, bare rock, or cliffs up to about 35 blocks high with pillars of rock in the sea below |
| Large rivers | Wind through the whole land and out into the sea, from small creeks to wide rivers between mountains. Now and then one spreads out into a long lake. Usually within 150 blocks, since that's the safest water to drink. |
| Streams | Start up in the hills and always reach a large river, a lake or the sea |
| Waterfalls | Where a river drops 12 blocks or more between two bends |
| Forests | Most wild trees are about as tall as the spruces in a taiga, on a trunk one log thick, and each kind keeps its own look. Only ancient yews have a thick trunk. Near houses and roads they're ordinary, and so are trees from saplings. |
| Yew | Single trees in forests, mostly where it's hilly, and a rare grove with a few ancient ones. The wood for longbows and the warbow. |
| Forests in the mountains | Mixed forest from the foot of the mountain and up, and in the valleys between mountains all the way to the river. Only spruces where it's cold. Dry mountains stay open. |
| Mixed Forest | A biome of its own. Mostly oak and birch at the bottom with now and then a yew, and more and more spruce further up. A few spruces also stand in the ordinary forests right below. |
| How close the trees are | Changes all the time, whatever the biome is: thick, thin, and clearings with grass. Plains get small groves and a few trees along the rivers, and forests thin out before they end. |
| Maple Forest | Red, orange and golden maples with birch and oak, and leaves on the ground. In mild places, and some maples stand low down in the mixed forests too. |
| Lowlands | Green grass with golden tufts, bushes, boulders and small bent trees, with low mounds. No mountains, cliffs or lakes, and the rivers are wide and shallow with banks of gravel. Looks like New Zealand. |
| Plains | Long soft waves of grass, mostly 400 to 700 blocks across, without cliffs, holes or mountains. About a tenth of the land. Half of what would have been savanna is plains too. |
| Riverlands | Low green land, 300 to 500 blocks across, with shallow streams 40 to 90 blocks apart that split up and meet again, and often one large river. Willows, reeds, flowers, sandbanks and stepping stones. Crops grow 20% faster. Not a swamp. |
| Reef Trench | 400 to 1,000 long, 30 to 60 wide, and always down to 160 under the surface. Only where the sea floor is 40 to 55 deep. Ledges and plateaus in the walls, corals on the floor, the ledges and 40 blocks around the edge, and the same water colour as the sea around it. Ore in the walls: about 600 gold, 200 each of iron and copper, 150 coal, 75 each of lapis and redstone, 60 diamonds, 10 mithril and a few sinanite in a large one. |
| Giant clams | 10 to 15 at the bottom of each trench. One that's open a little has an ender pearl, and grows a new one in about 10 days. What's in them is the loot table `rhys_terrain:gameplay/giant_clam`, so the Magic mod can add to it. |
| The deep | The sea floor falls away to 120 to 140 under the surface in the middle of large seas. Mostly it's a slope, and here and there a wall. Never any trenches there. |
| Maple and yew | Full wood sets |
| Treeline | Most trees get fewer from about 20 blocks up and stop at 45. Spruces go on to about 90. None on cliffs. |
| Inland slopes | Here and there the lowlands go down 9 to 21 blocks over a long soft hillside, and for a short way it can be a cliff |
| River banks | Level with the water in most places, so you can walk right out |
| Springs | None out in the open, since they'd run down the hillside and end in the grass. Down in the caves they're as always. |
| Lava pools | One in ten of those Minecraft would have made in the open |
| Caves | Minecraft's own, and mostly dry. The ground is kept whole above them, on hillsides too, and there are no openings by water, roads or houses. About every 480 blocks a tunnel leads down from a dip with crumbled stones around it. Here and there a cave comes out through the side of a real cliff. |
| Collapsed caves | Every 1,000 blocks or so the roof of a cave has fallen in. It's a wide hole with broken stones, and a slope you can walk down. |
| The Deeps | From -64 to -128. Few but huge halls, mostly 20 to 35 tall and now and then over 40, with pillars, and lava at the lowest places. Each has a passage up to the ordinary caves. No water, and no deep dark. |
| Dwarven halls | About one in four of the great halls has a ruin, and one in six a whole city: a street with pillars up to the roof, houses on both sides, two stone dwarves at one end and a throne at the other. Much of it has fallen down. There are chests, and skeletons in a few of the houses. |
| Mega mountain caverns | Up to six inside each, with a way out through the mountainside |
| Ledges | 9 blocks wide where a road crosses a steep mountainside. The road takes 3. |
| Village houses | Stand on stone when the ground slopes away under them |
| Villages by the water | Some villages look for a calm coast or a large lake, so there's room for a harbour. The coast isn't changed for it. See the [Villagers plan](villagers.md). |


### Sea animals

21 kinds, drawn from the mockups Rhy approved, and none of them is dangerous. They share Minecraft's own limits for animals in water, so there are never more to keep track of than before. They steer without searching for paths, so each one costs very little.

| Where | Who |
| --- | --- |
| Almost everywhere | Mackerel in large shoals, sea bass, moon jellyfish, and now and then tuna, a manta ray or a lemon shark |
| Sand and seagrass | Stingrays that lie still on the bottom, crabs, seahorses |
| Coral gardens | Clownfish in anemones, blue tangs, butterflyfish in pairs, emperor angelfish, moorish idols, mandarin fish, royal grammas, pink jellyfish |
| Rocky reefs | Lobsters, crabs, lemon sharks |
| Kelp forests | Sea bass, seahorses, lion's mane jellyfish |
| The deep | Lanternfish, jellyfish and tuna, around warm vents with bubbles you can breathe |
| Reef trenches | Most of the reef fish, lanternfish and reef rays, which glow |
| Beaches | Crabs |

Crab, lobster, mackerel, sea bass and tuna can be eaten, and fishers sell them. With the [Farming and Cooking mod](farming-and-cooking.md) they also become crab soup, lobster dinner and tuna steak.

### Wild animals

15 models from the branch `animal-models`, given a life here. They share Minecraft's own limit for animals.

| Animal | Where | What's special |
| --- | --- | --- |
| Stags and does | Forests, taigas, meadows and the Riverlands | Small herds that run unless you sneak. Fawns grow up to be either. They give venison and hide. |
| Wild boar | Forests and swamps | Leaves you alone, and fights back when it's hit. Pork and pig hide. |
| Squirrel, hedgehog | Forests, and hedgehogs in open land too | Hedgehogs aren't afraid of anyone |
| Badger, raccoon | Forests | Mostly out at night. Fur. |
| Otter | By any river, stream or lake, and the most in the Riverlands | Good swimmer. Fur. |
| Beaver | By any river, stream or lake with trees close to it. Rare in the Riverlands. | Good swimmer. Fur. |
| Owl | Forests and taigas | Sits still in the daytime |
| Crow | Open land and forests | Flocks |
| Raven | Mountains and taigas | Alone or in pairs |
| Seagull | Beaches and harbours | Flocks that let you come quite close |
| Crane | Riverlands and swamps | Long legs, slow wings |

Birds take off when someone who isn't sneaking comes close, and land somewhere else. There are no sounds of their own yet, so they borrow Minecraft's.

### Ore

Everything can be found underground. The ground itself is the poorest, and both the mountains and the Deeps are worth a trip. This is on top of what Minecraft and the Blacksmithing mod place.

| Where | What |
| --- | --- |
| Ordinary ground | As in Minecraft, with tin and Rhycorium. Silver from -45 to 20, a bit rarer than iron. |
| The Deeps | Mithril and sinanite, which are nowhere else. Most of the diamonds and redstone, and more iron, gold, silver, copper and lapis. |
| Mountains | More coal, iron, silver and copper, some gold, and a little redstone and lapis. Always at least 25 blocks inside, and more the taller the mountain is. |
| The heart of a mega mountain | Even more of it, with gold, emeralds, a few diamonds and amethyst |

- **Settings:** the numbers are in `serverconfig/rhys_terrain-server.toml`, with one for how big everything is. Change them before the world is used, because new land won't fit the old land afterwards.
- **Farming:** biomes in the tag `rhys_farming:fertile` make crops grow 20% faster. Only the Riverlands are in it.
- **Commands** for operators: `/terrain peak`, `waterfall`, `harbour`, `mega` and `city` find good places nearby.
- **On a server:** write `level-type=rhys_terrain\:rhys_world` in `server.properties` before the world is made.

## Speed

Made for a server with many players, where new land must never hold up the game.

- The land itself is made in about half the time Minecraft needs for its own, even though our world is taller. The plan already knows where the sky starts, so nobody looks at the empty blocks up there.
- Roads are searched for in the background, several at the same time. The server thread never waits for one.
- What's decided for a column is remembered, like its biome and how much of the ground stays whole.
- Heights that decide biomes are looked up once and shared with the squares around, so finding out what's around a new village takes less than half the time it did.
- Still water is never checked for whether it should flow.
- The tests compare our speed with Minecraft's own, and the picture tour writes down what the land threads and the server thread spend their time on.

## With and without the other mods

| Without | What happens |
| --- | --- |
| Villagers | No roads and no ledges. Everything else is the same. |
| This mod | The Villagers mod still searches for the best way for its roads, and digs a little where it has to. |

Other mods that change the shape of the land, like Terralith and Tectonic, don't work together with this world type.


## Later

- **Yew by the church:** an old one in some villages. People could mind if you cut it down.
- **Maple syrup:** tap the maples, and use it with the Farming and Cooking mod.
- **Keeps:** ruins or a stronghold on a mountain shoulder, with a ledge road up to it. Needs at least one building.
- **Villages in terraces:** built up a hillside on purpose, instead of on the gentlest ground.

## Open questions

- Is half of the land the right amount of open land?
- Are 78, 128 and 45 the right numbers for mountains, tall ranges and the treeline? They're counted from the land around.
