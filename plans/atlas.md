# Rhy's Atlas Mod

A book you craft that draws a map by hand of everywhere you walk.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **You never explore the same land twice.** You remember everywhere you've walked, with or without an atlas, and any atlas you carry gets it.
- **An atlas is still something to look after.** Your own marks, and what you got from cartographers and linked atlases, belong to the book. Lose the book, and you lose those.
- **It looks medieval.** Brown ink on old parchment, and red only for places and roads. Coastlines instead of squares, dashed roads between villages, a compass rose, diagonal lines over the unknown, and monsters far out at sea.
- **Better together.** Party mates see each other on the map, and fill out each other's maps.
- **Sharing is easy.** A party does it by itself. Cartographers can also copy atlases, or link them so they're one map forever.
- **Our own work.** The code and drawings are made for this mod. Only the font comes from elsewhere.

## How it works in the game right now

**The book**

- **Recipe:** book, compass, ink sac and feather, in any order.
- **Drawing:** you remember the land up to 5 chunks around you, also when you don't have an atlas. Roads and the places you visit are remembered too. Deep underground nothing is added, since you can't see the land above.
- **Picking up an atlas:** everything you remember is drawn in it within a second. That goes for a new book, and for a friend's book too. What's in a book doesn't become part of your memory.
- **Unknown land** is a little darker and covered in soft diagonal lines, with a thin dashed line along the edge. Land and roads you've only heard about from a cartographer are drawn faintly on top of the lines until you go there.
- **Opening it:** right-click. Drag to move, and scroll to zoom. The button on the side goes back to where you are, and there's a bookmark for each world.
- **You** are a small red arrow. The others in your party are shown as the head from their skin, wherever they are in the same world.

**Parties**

- `P` opens the party menu. Click a name on the list to invite them. They press `P` to join, and have five minutes to answer.
- Everyone in the party can invite. The first one is the leader, and can remove others. If the leader leaves, the next one takes over.
- Parties are remembered when you log out and when the server restarts. You can be in one at a time.

**Sharing maps**

- **Share discoveries** is a setting at the bottom of the party menu. It's on from the start, and the leader can change it.
- While it's on, everyone in the party fills out each other's maps: land, roads, and places like villages. It also brings along what you had found before.
- It works without an atlas too. You find land for the others, and you remember what they find. A new atlas gets all of it.
- Your own marks are never shared unless you choose to. See **Marks**.
- It happens between those who are online. Others catch up when they're back. Everyone keeps what they have when it's turned off, or when they leave.
- Party mates always see each other on the map. That needs no linking and no setting.
- **Linking** is for a map that stays shared outside the party, with everyone's marks in it.

On the server, `partiesShare` and `linking` in `rhys_atlas-server.toml` turn each of these off for everyone.

**Marks**

- Right-click the map to make a mark, with a name and one of ten pictures. Right-click a mark to change or remove it.
- In a party, a mark can be shared by ticking **Share with party**. It shows up in the others' atlases after a couple of seconds, also when the party doesn't share its discoveries. Anyone who has it can change or remove it for everyone. If you stop sharing it, the others keep the one they have.
- Villages you've been to get their name. With the Villagers mod, so do stops along the roads, abandoned villages, and Grand Masters you've met. Roads are drawn as dashed lines.

**The cartographer**

| Service | What it does | Price |
| --- | --- | --- |
| Copy | A second atlas with the same content, which goes its own way from there | 15 coins, with a book and an ink sac. 23 without. |
| Link | Every atlas you carry shows the same map from then on, wherever they are | 40 coins, from tier 2 |
| Draw the way | The road to a neighbouring village, sketched before you've been there | 8 coins |

- Linking can't be undone. More atlases can be linked to the same map later, and the ones that are far away come along.

**Size**

An atlas remembers one small number per chunk, and so does each player, so even a big map is only a few hundred kB. An open book is only told what's new.

## With and without the other mods

| Missing mod | What happens |
| --- | --- |
| Villagers | No roads, and villages don't have names. A cartography table does the cartographer's work: right-click it with an atlas. Copying takes a book and an ink sac, and linking takes 8 emeralds. |
| Any other mod | Nothing changes. Biomes from other mods are drawn as what they're most like. |

## Assets

Everything is drawn in small sheets in `gui/map`:

| File | What's in it |
| --- | --- |
| `drawings.png` | 29 kinds of drawings with 3 versions each, 64x64. In order: grass, tree, pine, birch, dark tree, jungle, acacia, cactus, dune, mountain, snowy peak, hill, mesa, reeds, mushroom, cherry, flower, snowy pine, snow, waves, ice, spike, crimson, warped, soul, basalt, End, lava, dots. |
| `marks.png` | 15 pictures, 64x64: ten for players, then village, ruin, inn, Grand Master and the arrow. |
| `coast.png` | 16 pieces of coastline that fit together. The hardest one to redraw. |
| `stripes.png` | The diagonal lines over unknown land. It's repeated, so the sides have to fit together. |
| `sea.png` | Ship, sea serpent, whale and tentacles, 128x128 |

The game makes smaller copies of these by itself, so they stay smooth when you zoom out. Finished art can have another size, as long as the grid is the same.

`gui/book.png` is the parchment, and `gui/frame.png` is the border and compass rose that lie on top of the map.

The lettering is IM Fell English, a free font based on type from the 1600s. Its license is inside the mod file.

## Still to decide

- **Prices,** after playtesting.
- **How far you can see.** 5 chunks is a first guess, and can be changed in `rhys_atlas-server.toml`.
