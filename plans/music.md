# Rhy's Music Mod

Plays your own songs depending on where you are, and has a music player for the songs you've unlocked.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **No music in the mod.** It only knows how to play songs. The songs, their names and where they play are all in a folder on the server, and never in this repo.
- **One setup for everyone.** The server sends the songs to everyone who joins, in the background while they play.
- **Your own music.** Everyone's own game picks what plays, so two players in the same place can hear different songs.
- **Something to explore for.** Songs are unlocked by hearing them out in the world, and never many at once.

## Setting it up

1. Start the server, or a world, once. The mod makes the folder `config/rhys_music/songs`.
2. Put songs in it as `.ogg` files (Ogg Vorbis). The name of the file is the name players see. They show up after about 10 seconds, without a restart.
3. Press `M` in the game, and then **Set up songs**. Pick a song on the left, and tick where it plays on the right. The button beside a song plays it, and **Not used yet** shows the ones without a place.
4. One song can be for the **Main menu**.
5. Tick **Known from start** on the songs everyone should have from the beginning. Pick a few that cover most places, because these are what new players hear between discoveries.

Only operators, and whoever owns the world, can set up songs. The choices are saved in `config/rhys_music/places.json`. A renamed song keeps its places and stays unlocked.

## How it works in the game right now

**Where songs play**

A song can have as many places as you like. When several places fit, the most special one that has songs wins:

1. Raids
2. Taverns
3. Villages
4. Caves
5. Night
6. One particular biome, like Cherry Grove
7. A kind of biome: plains, forest, taiga, jungle, savanna, desert, badlands, swamp, mountains, snow, beach, river, ocean, mushroom fields, the Nether, the End

- **Crossing a border:** the music follows after 6 seconds in the new place, and fades. If the song fits both places, it just keeps playing. Raids start almost right away.
- **Paused game:** the music goes on.
- **After a song:** 5 to 15 seconds of silence before the next one.
- **Known from start without a place:** plays wherever no other song fits.
- **Places without songs:** normal Minecraft music.

**Both ears**

- Songs sound the same in the left and the right ear. **Songs in Stereo** under Options, Music & Sounds turns the difference back on. Each player chooses for themselves.

**The main menu**

- One song plays there, with a few seconds of silence before it starts over.
- Everyone who has joined the server hears it too, from the next time they're on the main menu. It counts as unlocked.
- Each player's game remembers the song from the last world that had one, in `rhys_music_downloads/main_menu.txt`.

**The music player**

- If music is turned off in Minecraft's sound settings, both pages say so. **Set up songs** has a button that turns it on.
- Opens with `M`. It has search, pause, skip, repeat and its own volume.
- **Biome mode** follows where you are. **Picking a song** plays it to the end wherever you go, and then biome mode takes over again.
- A song is discovered after 5 seconds of listening out in the world, and both the chat and a notification in the corner say which one it was. Locked songs are shown as `???` with a hint about where they play, and come up more often than the ones you have.
- **After a discovery,** it takes 20 minutes before you can discover another song. Until then only songs you know are played. If you don't know any for the place you're in, a less special place that fits is used instead, like the forest instead of Cherry Grove. If that doesn't help either, it's normal Minecraft music.
- The time is different for each player, and goes on while they're away from the server. The music player shows how long is left. It can be changed with `discoveryRest` in `rhys_music-server.toml`, and 0 turns it off.
- A song that's already playing isn't cut short when the time is up.
- The server remembers what each player has unlocked.

**Sending songs**

- Songs that fit where you are come first. They're kept in `rhys_music_downloads`, so each song is only sent once.
- The server sends 600 kB per second in total, which is about 5 Mbit/s. It can be changed in `rhys_music-server.toml`.
- A download that's interrupted continues where it stopped.

## With and without the other mods

| Missing mod | What happens |
| --- | --- |
| Villagers | Normal villages and raids still have music, but there are no taverns. |
| Any other mod | Nothing changes. |

## Assets

No art. The build tests the mod with beeps that it makes itself.

## Still to decide

- **Which songs play where.** Rhy sets this up in the game.
- **The numbers,** like the silence between songs, the 5 seconds to discover a song, and the 20 minutes between discoveries.
