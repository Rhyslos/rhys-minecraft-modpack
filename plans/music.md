# Rhy's Music Mod

A small mod that plays a soundtrack based on the type of biome you're in.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

A small, separate mod that plays Old School RuneScape soundtracks based on biome type. The mod handles when each track plays, and the music files themselves aren't included. Music is set up once on the server, which is private, locally hosted and whitelisted, and everyone who joins hears it.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| All other mods | Nothing changes. With Villagers installed, it could also play music for villages and raids. |

## Assets

No art. The audio files are supplied separately and never go in this repo.

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. Play a track from a resource pack, chosen by biome
2. A simple list that says which track goes with which biome
3. Fading between tracks, and a short wait so borders don't flip back and forth
4. Falling back to normal Minecraft music when there are no files

## Still to decide

- **Which tracks go with which biomes.**
- **Night, villages and raids:** should they have their own tracks?
- **Music files don't go in this repo.** The Old School RuneScape soundtrack belongs to Jagex. The server owner adds the tracks to the server's resource pack.
