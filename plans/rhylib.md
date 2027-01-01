# Rhylib

Rhy's Library, the core mod that all the others run on. It handles all networking and other shared implementation in one place, and adds almost nothing to the game by itself.

See the [overview](../README.md) for how the mods fit together.

Runs on Minecraft 1.21.1 with NeoForge.

## Rules

- **Mods never need each other, only Rhylib.** If a mod wants something from another mod, it asks Rhylib whether that mod is installed, and has a fallback if it isn't.
- **Rhylib stays small.** Something only moves in here when at least two mods use it.
- **The server decides.** Thirst, mana, stamina, trades and spells are worked out on the server, and players' games only show the result.
- **Balance lives in settings files.** Numbers like thirst speed or spell costs can be changed without touching code.

## What goes in it

A proposal from Claude, based on what the plans share.

| Part | What it does | Used by |
| --- | --- | --- |
| Networking | Keeps server and players in sync | All mods |
| Player data | Saves thirst, mana, stamina, tiers and learned recipes per player | Survival, Farming and cooking, Magic and Combat |
| Bars on screen | One system for thirst, temperature, mana and stamina, so they never overlap | Survival, Magic and Combat |
| Base plus ingredients | The shared crafting system: pick a base, add ingredients, discover the result and learn the recipe | Farming and cooking, Magic and Combat |
| Three tiers | Shared progress through three tiers | Magic and Combat, Villagers |
| Stations | Tells you which station a recipe needs, and lets one mod add recipes to another mod's station | All mods with stations |
| Calendar | The four months, their length and the day count | Farming and cooking, Survival, Villagers |
| Special places | Tells when someone is in a village, a tavern or a raid | Villagers, Music |
| Cartography | Villages and roads on maps, and work that cartographers do on atlases | Villagers, Atlas |
| Landscape | Lets roads and terrain plan together before any land is made | Villagers, Terrain |
| Catching up on time | Lets the world catch up on the hours skipped by sleeping | Survival, Farming and cooking, Blacksmithing |
| Shared materials | Gears, the water wheel, twine, resin and other items that several mods need | Survival, Blacksmithing, Magic and Combat |
| Is it installed? | Checks which of the other mods are present | All mods |
| Placeholders | Uses a real texture if there is one, and otherwise the placeholder | All mods |

## Skill trees

You have to learn how to make things, by trying. Press `K`, or the book in the inventory.

- **Pages:** Woodworking, Smithing, and Farming and cooking. Each one belongs to its mod, and is a file in `data/<mod>/skills/`. Without the mod, the page isn't there.
- **Ranks:** novice, apprentice, journeyman, expert and master. Novice is open from the start.
- **Attempts:** each box has one item with a gold frame. When the box is open, you can attempt to make it. The first attempt has a 10% chance, and each failure adds 5%. The tenth attempt always works. On average it takes 4 to 5.
- **When it works,** you get the item, can make everything in the box from then on, and the next box opens.
- **When it fails,** about half of the materials can be used again:
  - **Wood:** failed woodwork. Burn it, or turn it into a crude plank.
  - **Metal:** failed metalwork, worth half an ingot each. Melt two of them into a new ingot.
  - **Food:** plain mash. You can eat it, but it isn't good.
  - **Plants:** the seed or sapling doesn't take root. Every second time you can use it again.
  - **Everything else:** half of it comes back.
- **Without attempts:** the anvil, because it takes so much iron, and things that aren't made by hand, like beer, cider and a baked potato.
- **Other crafts:** some boxes need something from another craft. Having it once is enough, so a friend can make it for you.
- **Locked things** can't be crafted, smithed, cooked or planted yet. The screen says what to learn first. You can still find, buy and get them from friends.
- **Not in the trees yet:** boxes for things that aren't in the game yet are written in the files, but don't show. They appear by themselves when the items are made.
- **Settings:** `serverconfig/rhylib-server.toml` has the chances and the number of attempts, and can turn the trees off.
- **Commands** for operators: `/skills all` learns everything, and `/skills reset` starts over.

## The wiki

Type `/rhylib help` and the wiki opens in the browser. `/rhylib help tongs` looks something up, and right-clicking anything in the skill trees opens its page.

- **Written by the game:** the recipes, numbers and pictures come from the game you're playing, so they're right for your version, your settings and the mods you have. It's made again each time you join a world. Nothing is sent anywhere.
- **Every item** has a page with what you have to learn, where to find it, how to make it, what it's used for and the rest of the mod at the bottom.
- **Guides:** your first day, how learning works, tutorials for woodworking, cooking and smithing, water and warmth, leather and bags, farming, villages, the land, the atlas and music.
- **Texts** are in `assets/<mod>/wiki/`: where to find things in `wiki.json`, and one file for each guide.
- **Rule:** the wiki is updated with every update. New things get a text, and the guides are changed when something works in a new way.
- **A test** stops the build if an item has neither a recipe nor a text about where to find it, or if a link goes nowhere.

## What's in it right now

- **Networking:** numbers for your own screen, looks that others can see, and actions players ask the server for
- **Calendar:** the four months
- **Water power:** lets machines from any mod run on the water wheel
- **Discoveries:** recipes players find out by trying
- **Working with your hands:** moving players' arms so others see what you do, and the camera over your shoulder. Only the anvil uses it now, but cooking and sawing will too.
- **Blocks with something in them:** racks, chopping blocks and barrels tell everyone nearby what they hold
- **Small links between mods:** warmth from drinks, watering with a waterskin, and containers that keep food

## Placeholder textures

- Claude makes placeholder textures for everything, so the mods can be tested right away.
- Placeholders are kept in their own folder, apart from the real textures, and are marked as AI placeholders.
- A real texture replaces a placeholder by having the same name. No code has to change.
- Every placeholder has the same small bright mark in one corner, so it's easy to spot in the game.
- 3D models are made by Rhy. Until then, existing Minecraft shapes are used with a new texture. Each plan lists its stand-ins.
- A small script counts how many placeholders are left in each mod.

## Suggested build order

Rhylib grows together with the first mod that needs each part.

1. Empty Rhylib and one empty mod that runs on it, started on a server with two players
2. Networking, player data and settings files
3. Bars on screen, together with thirst in Survival
4. Placeholders and the script that counts them
5. Stations, together with the woodcutting log
6. The calendar and catching up on time, together with rotting food and farming
7. Base plus ingredients, together with cooking
8. Three tiers, together with weapon proficiency in Magic and Combat

## Later

- **Third person mod:** a mod of its own, with a tight camera over the shoulder that also shows what you're doing with your hands.
- **In the wiki:** the smithing tutorial shows raw iron instead of raw iron nuggets for the iron ingot.

## Still to decide

- **Who owns the shared materials.** If twine is in Rhylib, it exists even when only Magic and Combat is installed. That's simple, but makes Rhylib a bit bigger.
- **What happens to old worlds** when a mod is added or removed later.
