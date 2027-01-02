# Rhy's Minecraft Modpack

A collection of mods that turn Minecraft into a slightly more hardcore survival experience with magic added, but never so hardcore that it becomes impossible to play. It should keep the light Minecraft feel.

- **Version:** Minecraft Java Edition 1.21.1, with NeoForge 21.1.269 or newer
- **Played on:** a private server with a few friends
- **Status:** in development. Survival, Blacksmithing, Farming and Cooking, Villagers, Music, Atlas, and Terrain are ready for playtesting. Combat has its armour, bows, crossbows, quivers, two-handed swords, battle axes, spears, daggers and shields so far, on its own branch. Magic is planned, but not started.

## The mods

Every mod works on its own, and with some or all of the others. They all run on Rhylib.

| Mod | What it does | Plan |
| --- | --- | --- |
| Rhylib | The core: networking and everything the mods share | [rhylib.md](plans/rhylib.md) |
| Rhy's Survival Mod | Slower start, water, rotting food, temperature, leatherworking, sleep | [survival.md](plans/survival.md) |
| Rhy's Farming and Cooking Mod | Tended farms, harvest months, new crops, a kitchen and a brewery | [farming-and-cooking.md](plans/farming-and-cooking.md) |
| Rhy's Blacksmithing Mod | Ore nuggets, bronze, steel, mithril and sinanite, and three tiers of smithing | [blacksmithing.md](plans/blacksmithing.md) |
| Rhy's Combat Mod | New armour and weapons, stamina, abilities, archery and smarter enemies | [combat.md](plans/combat.md) |
| Rhy's Magic Mod | Six types of magic, shrines, workshops, alchemy, gems and enchanting | [magic.md](plans/magic.md) |
| Rhy's Villagers Mod | Jobs, trading, dialogue, quests, roads and Grand Masters | [villagers.md](plans/villagers.md) |
| Rhy's Music Mod | Plays your own songs depending on where you are, and has a music player | [music.md](plans/music.md) |
| Rhy's Atlas Mod | A book that draws a map by hand of everywhere you walk | [atlas.md](plans/atlas.md) |
| Rhy's Terrain Mod | A world type with real mountain ranges, rivers that run to the sea, and ledge roads | [terrain.md](plans/terrain.md) |

## Trying the mods

1. Open the **Actions** tab on GitHub and click the newest build with a green check.
2. Download **builds** at the bottom of the page and unzip it. All the mods are in that one folder.
3. Copy all the `.jar` files into the `mods` folder of a Minecraft 1.21.1 profile that runs NeoForge.

Everyone on the server needs the same files.

In the game, type `/rhylib help` to open the wiki, with tutorials and a page for every item.

## What's where

| Folder | What's in it |
| --- | --- |
| `rhylib` | Rhylib |
| `rhys-survival-mod` | Rhy's Survival Mod |
| `rhys-blacksmithing-mod` | Rhy's Blacksmithing Mod |
| `rhys-farming-and-cooking-mod` | Rhy's Farming and Cooking Mod |
| `rhys-villagers-mod` | Rhy's Villagers Mod |
| `rhys-music-mod` | Rhy's Music Mod. Songs are never in this repo. |
| `rhys-atlas-mod` | Rhy's Atlas Mod |
| `rhys-terrain-mod` | Rhy's Terrain Mod |
| `rhys-combat-mod` | The Combat mod |
| `rhys-magic-and-combat-mod` | Placeholder textures for both the Combat and the Magic mod so far |
| `animal-models` | The Blockbench files for the wild animals in the Terrain mod |
| `plans` | The design of each mod |
| `ART.md` | Which placeholder textures have been replaced |
| `build-setup` | The tools that turn the code into mod files. You never need to open this. |

Every push that changes code builds all mods. The ones that have changed, and the ones they affect, are tested on a server and in the game to check for crashes, and then all of them are tried together. The finished files are kept for 14 days.

Names shown to players are written like *Rhy's Survival Mod*. IDs can't have apostrophes or spaces, so the same mod is `rhys_survival` in the code.

## Adding art

Each mod has two texture folders: `placeholder-textures`, made by Claude, and `textures`, for the finished ones. Put a finished texture in `textures` with the same path and name as the placeholder, and it takes over. Placeholders have a pink corner in the game.

## Art still to make

Estimates, without sounds. Claude makes placeholder textures, and Rhy makes the final textures and all 3D models over time.

| Mod | Textures | Drawn from scratch | 3D models | Buildings |
| --- | --- | --- | --- | --- |
| Survival | 64 | 54 | 15 | 0 |
| Farming and cooking | 170 | 153 | 4 | 0 |
| Blacksmithing | 63 | 53 | 6 | 0 |
| Magic and Combat | 359 | 283 | 36 | 1 |
| Combat, the armour | 107 | 107 | 0 | 0 |
| Villagers | 22 | 22 | 2 | 15 |
| Atlas | 9 | 9 | 0 | 0 |
| Terrain | 5 | 5 | 0 | 0 |
| **Total** | **799** | **686** | **63** | **16** |

## Working with the plans

- Each mod has one plan, and that plan is the only place its design is written down.
- When an idea changes, change it in that mod's plan.
- Anything shared by several mods goes in the Rhylib plan.
- Open questions are at the bottom of each plan. Remove them as they're answered.

## Not planned yet

- **New biomes:** maybe a couple.
- **New dimensions:** none, since that seems too extreme.
