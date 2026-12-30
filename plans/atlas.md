# Rhy's Atlas Mod

A book you craft that draws a map by hand of everywhere you walk.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **An atlas is something to look after.** The map belongs to the book, not to you. Lose the book, and you lose the map.
- **It looks medieval.** Brown ink on old parchment, and red only for places and roads. Coastlines instead of squares, dashed roads between villages, a compass rose, and monsters far out at sea.
- **Sharing is an investment.** Cartographers copy atlases, or link them so friends share one map.
- **Our own work.** The code and drawings are made for this mod. Only the font comes from elsewhere.

## How it works in the game right now

**The book**

- **Recipe:** book, compass, ink sac and feather, in any order.
- **Drawing:** the land up to 5 chunks around you is drawn while you carry the book. Deep underground nothing is added, since you can't see the land above.
- **Opening it:** right-click. Drag to move, and scroll to zoom. The button on the side goes back to where you are, and there's a bookmark for each world.
- **You** are a small red arrow. Friends aren't shown.

**Marks**

- Right-click the map to make a mark, with a name and one of ten pictures. Right-click a mark to change or remove it.
- Villages you've been to get their name. With the Villagers mod, so do stops along the roads, abandoned villages, and Grand Masters you've met. Roads are drawn as dashed lines.

**The cartographer**

| Service | What it does | Price |
| --- | --- | --- |
| Copy | A second atlas with the same content, which goes its own way from there | 15 coins, with a book and an ink sac. 23 without. |
| Link | Every atlas you carry shows the same map from then on, wherever they are | 40 coins, from tier 2 |
| Draw the way | The road to a neighbouring village, sketched before you've been there | 8 coins |

- Linking can't be undone. More atlases can be linked to the same map later, and the ones that are far away come along.

**Size**

An atlas remembers one small number per chunk, so even a big map is only a few hundred kB. An open book is only told what's new.

## With and without the other mods

| Missing mod | What happens |
| --- | --- |
| Villagers | No roads, and villages don't have names. A cartography table does the cartographer's work: right-click it with an atlas. Copying takes a book and an ink sac, and linking takes 8 emeralds. |
| Any other mod | Nothing changes. Biomes from other mods are drawn as what they're most like. |

## Assets

Everything is drawn in small sheets in `gui/map`:

| File | What's in it |
| --- | --- |
| `drawings.png` | 29 kinds of drawings with 3 versions each, 32x32. In order: grass, tree, pine, birch, dark tree, jungle, acacia, cactus, dune, mountain, snowy peak, hill, mesa, reeds, mushroom, cherry, flower, snowy pine, snow, waves, ice, spike, crimson, warped, soul, basalt, End, lava, dots. |
| `marks.png` | 15 pictures, 32x32: ten for players, then village, ruin, inn, Grand Master and the arrow. |
| `coast.png` | 16 pieces of coastline that fit together. The hardest one to redraw. |
| `wash.png` | A white spot that gives the land a little shade. |
| `sea.png` | Ship, sea serpent, whale and tentacles, 64x64 |

`gui/book.png` is the parchment, and `gui/frame.png` is the border and compass rose that lie on top of the map.

The lettering is IM Fell English, a free font based on type from the 1600s. Its license is inside the mod file.

## Still to decide

- **Prices,** after playtesting.
- **How far you can see.** 5 chunks is a first guess, and can be changed in `rhys_atlas-server.toml`.
