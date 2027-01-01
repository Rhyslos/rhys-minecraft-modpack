# Rhy's Blacksmithing Mod

Turn metal into a craft. Ore becomes nuggets, nuggets become ingots, and ingots are heated, shaped, cooled and assembled into gear across three tiers of equipment.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **Mining:** ore drops something like ore nuggets, which are smelted together to craft ingots.
- **Blacksmithing:** becomes more interesting. Specific kinds of ore need advanced foundries to process.

### Blacksmithing tiers

The steps are the same at every tier: heat the metal, hammer it into shape on the anvil and cool it in water. Only the equipment gets better. You stand at the anvil with the hammer in one hand and tongs in the other, and strike the metal yourself. Hammering is about aim and timing: good hits give better gear, and bad hits still finish the job.

|  | Crude | Mid | Advanced |
| --- | --- | --- | --- |
| **Heat** | Clay and stone furnace, burning charcoal | Brick forge with leather bellows | Foundry, with bellows run by a water wheel |
| **Shape** | Stone mallet on a big flat stone | Metal hammer on an iron anvil | Metal hammer on an iron anvil |
| **Metal** | Copper, then bronze, and tiny bits of iron | Iron | Steel and the special ores |
| **You make** | First tools, first saw blade, iron arrowheads | Iron tools, weapons, armour, crossbow triggers, gears | The best gear, heavy crossbow arms, ingots in large batches |
| **Feel** | Slow, one piece at a time | You do the hammering yourself, so a good blacksmith shines | The foundry only makes the ingots. Everything is still hammered by hand |

- **Crude to mid:** the crude furnace isn't hot enough for bigger pieces of iron. Bellows fix that, and they need thick leather.
- **Mid to advanced:** needs iron gears and a water wheel, the same parts the sawmill uses.
- **Steel:** iron heated with charcoal or coal, so it doesn't need a new ore.

#### Repairs

Blacksmiths repair gear, and it costs no XP. It uses the same metal, and gear can be repaired forever. It's done by players at the forge, or by a blacksmith villager if the Villagers mod is installed.

#### Copper, tin and bronze

- **Copper:** for simple things like a cooking pot, nails and a basic saw blade. Copper tools work, but wear out quickly.
- **Tin:** a new ore. Small bits turn up in gravel near rivers, and there is some shallow ore in hills. You only need a little.
- **Bronze:** copper mixed with a little tin. It gives you your first properly good tools and weapons, and it's what the crude tier builds towards.
- **Bronze or iron:** bronze is close to iron in strength but limited by how much tin you find. Iron is far more common, so it wins for armour and anything big.

#### Mithril and gems

Mithril and netherite are equally good top materials, but their different properties make both worth having.

| Material | Properties | Best for |
| --- | --- | --- |
| Steel | Mines any ore | The step before mithril |
| Mithril | Rare new ore from deep underground. Light, mines any ore, vastly better durability than steel. The best tools. | Moving fast, and cold places when lined with pelts |
| Sinanite | Mithril's sibling, from even deeper. As strong as mithril and lasts more than twice as long, but not light. Its armour needs no lining: it's comfortable in heat and cold. | Tools that almost never wear out, and travelling anywhere |
| Netherite | Heavy, tough and fireproof | Tanks and the Nether |
| Gold | Weak for tools | Magic gear such as staffs, rings and tome fittings |

- **Foundry:** mithril, sinanite and netherite need the advanced foundry. Netherite is cast from scrap and gold.
- **Rhycorium:** a glowing ore that burns far longer than coal, in forges, ovens and furnaces. Mixed with gunpowder it makes explosive arrowheads, which explode and set creatures on fire.
- **Diamond tools:** removed. Diamonds are for gemcrafting in the Magic mod and do nothing for tools. Steel can mine obsidian.
- **Armour lining:** pelts and similar materials can line any armour. Mithril is light, so lined mithril is especially good for players who prefer colder environments. There is also a cooling inlay, which makes armour cool you down in the desert.
- **Gems:** armour trims get small effects instead of being only for looks. Effects are to be planned.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | There's no mallet, so ore nuggets come from normal pickaxes. Fur lining and the cooling inlay have no effect, so they're hidden. |
| Farming and cooking | No copper watering can or cooking pots. |
| Combat | Makes tools, normal swords and armour. No two-handed swords, battle axes, daggers, spears or crossbow parts. Gold is only used for its normal things, and trim effects tied to mana are hidden. |
| Villagers | No blacksmith villagers. Players do all the smithing. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| Ores and nuggets | 21 | 10 | 0 | Tin, mithril, sinanite and rhycorium, metal blocks, the two rhycorium fuels and ore nuggets for the existing metals |
| Crude smithing | 3 | 3 | 2 | Models: clay and stone furnace, flat stone anvil |
| Mid smithing | 9 | 9 | 2 | Hammer, tongs (empty and carrying), unfinished piece, spark. Models: brick forge, bellows |
| Advanced smithing | 8 | 8 | 2 | 2 moulds, molten metal. Models: foundry, crucible |
| Armour pieces | 8 | 8 | 0 | Drawn once in iron colours, and the game makes all 7 metals from them |
| Armour lining and cooling inlay | 3 | 3 | 0 | 1 item and 2 overlays |
| Small parts | 3 | 3 | 0 | Iron trigger, nails, straps |
| Explosive arrow | 3 | 3 | 0 | Arrowhead, and the arrow as icon and in flight |
| **Total** | **63** | **53** | **6** |  |

New ingots, tools, swords and armour need no pictures. They're Minecraft's own iron ones, which the game recolours when it starts. The colours are in `build-setup/placeholder_art/recolour.py`.

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Clay and stone furnace | Furnace |
| Flat stone anvil | Smooth stone slab |
| Brick forge | Blast furnace |
| Bellows | Loom |
| Foundry | Blast furnaces, 2x2 |
| Crucible | Cauldron |

## How it works in the game right now

- **Ore:** iron, gold, tin and mithril drop raw nuggets, about 3 per block, and copper drops more. 3 raw nuggets make an ingot, or 4 for mithril and sinanite. Normal furnaces can't smelt ore any more.
- **Tin:** in hills and mountains near the surface, a bit everywhere underground, and a 10% chance from gravel by rivers. **Mithril** is deep underground, below height -30, and needs a steel pickaxe. **Sinanite** is below height -40, a bit rarer than mithril, and needs one too.
- **Rhycorium:** in stone and deepslate between height -40 and 25. It glows a little and needs an iron or bronze pickaxe. One piece burns four times as long as coal, in every furnace, forge and oven. Nine make a block.
- **Silver, dark silver and black steel:** see the [Combat mod](combat.md). Silver and black steel also work without it, but dark silver is only for its medium armour.
- **Rhycorium briquettes:** 1 rhycorium, 1 coal or charcoal and 1 clay ball. The foundry needs them to melt or heat mithril, sinanite and netherite. Everything else still works with coal. They last as long as rhycorium.
- **Blazing rhycorium:** 1 rhycorium, 1 blaze powder and 1 coal or charcoal make 2. It makes forges, ovens and normal furnaces three times as fast, but only burns as long as coal. It isn't hot enough for the top metals.
- **Explosive arrows:** 1 rhycorium and 1 gunpowder make 4 explosive arrowheads. Put one on an arrow at a crafting table. They work in bows, crossbows and dispensers. The blast hurts every creature within 3 blocks and sets it on fire for 6 seconds, including you. It doesn't break blocks or dropped items. The size, and whether it breaks blocks, can be changed in the settings.
- **Sinanite gear:** a pickaxe has 7000 uses, where mithril has 2800. It's a little slower than mithril. The armour protects like mithril and works like it has both a warm lining and a cooling inlay, except in the Nether. It's heavy in deep snow.
- **Crude furnace:** clay and cobblestone, burns coal, charcoal or rhycorium. Makes copper, tin and gold, bronze from 3 copper and 1 tin, and tiny bits of iron.
- **Brick forge:** bricks around a crude furnace. With bellows next to it, it also makes iron, and steel from an iron ingot and 2 coal or charcoal.
- **Bellows:** wood, leather and nails. One pump lasts 30 seconds, and a water wheel next to it keeps it going.
- **Foundry:** steel, gears and deepslate bricks around a forge. Needs a crucible beside it, bellows run by a water wheel, and a mould. Mithril, sinanite and netherite also need rhycorium briquettes as fuel. Makes 4 at a time. It only makes ingots, including mithril and sinanite, and netherite from 4 scrap and 4 gold. Everything else is hammered by hand.
- **Heating in a hearth:** a hollow slab made of 5 bricks, on top of a brick forge or foundry. Right-click to lay ingots in the fire, up to 4, or one unfinished piece. The metal gets more and more orange, and glistens when it's ready. Take it out with tongs. It can't burn, and if you take it early it's only as hot as it got.
- **Times:** in a brick forge, copper takes 10 seconds to heat, iron 12, steel 14, mithril 18 and netherite 20. It can be hammered for 18 to 25 seconds after that, longer for better metals. A crude furnace takes half as long again and gives a little less time. A foundry is a quarter faster and gives a little more.
- **The crude furnace** heats ingots inside, like before.
- **Tongs:** 4 sticks and a copper ingot. Hold them in one hand to carry hot metal. Without them it burns you after a few seconds.
- **Laying metal on the anvil:** right-click with hot ingots and tongs, and pick what to make from the list. Sticks and leather straps are taken at the same time, so the piece is finished when it's cooled. Copper and bronze can be done on a flat stone with a stone mallet. Everything else needs an anvil and a smithing hammer.
- **Hammering:** a spot on the metal glows and fades. Aim at it, hold left click to lift the hammer, and let go when it glows the most. If you hold it before the hammer is ready, it goes up as soon as it can. The spot moves after each hit, and each hit changes the shape. Nails take 4 hits, a sword 10 and a breastplate 16, because bigger pieces have more metal. A clear ring and lots of sparks mean a good hit.
- **Armour is made in pieces**, and strapped together with leather straps: copper and bronze at a crafting table, and iron and better on an armour stand. Hang the pieces on the stand with right-click, use the straps on it, and take the armour off with an empty hand. It takes the same amount of metal as before, and gets the average quality of its pieces. With the [Combat mod](combat.md), you also pick a shape for each piece at the anvil, and can mix metals and leave pieces out.

  | Armour | Pieces |
  | --- | --- |
  | Helmet | Skull cap (3 ingots, 10 hits) and visor (1 ingot, 6 hits) |
  | Chestplate | Pauldrons (2 ingots, 8 hits), breastplate (4 ingots, 16 hits) and gauntlets (2 ingots, 8 hits) |
  | Leggings | Cuisses for the thighs (4 ingots, 12 hits) and greaves for the shins (2 ingots, 8 hits) |
  | Boots | A pair of sabatons (4 ingots, 12 hits) |

- **Cooling:** metal cools bit by bit. It gets darker and the glowing spot gets slower. When it's too cold, a hit gives a dull sound and no sparks. Two perfect hits are forgiven. After that each one costs quality, and so does any bad hit on cold metal. Heating it again gives two new free hits. Most things need to be heated once on the way.
- **Camera:** first person, or over the shoulder. Change it under Mods, Rhylib, Config. It will count for cooking and woodworking as well.
- **Quality:** good timing gives fine or masterwork parts, and bad timing gives crude ones. Fine gear lasts 20% longer and masterwork 40%, and both are a little faster and stronger.
- **Quenching tub:** 4 planks and nails. Fill it with a bucket or let it rain. Hold right-click with the tongs for 5 seconds, and see the piece cool in the water. A river or a cauldron takes as long. If it cools by itself, it gets one step worse.
- **Repairs:** damaged gear is at the bottom of the list when you have hot ingots of the same metal. One ingot fixes a third, and it takes 6 hits. It works as many times as you like. An anvil opens the normal screen for naming things when you have nothing hot, or when you sneak.
- **No water-powered hammer:** all hammering is done by hand.
- **Metals:** copper tools are between stone and iron, bronze is almost iron, steel mines obsidian and mithril and sinanite are the best. Mithril armour makes you a little faster, and netherite armour a little slower.
- **Diamond tools and armour** can't be crafted, and netherite gear is smithed like the rest.
- **Cooling inlay:** a copper ingot, a tin ingot and packed ice. Craft it onto armour to stay cool in the desert. It replaces a warm lining.
- **For Survival:** copper and iron saw blades and gears are shaped on the anvil too. With both mods, the woodworking bench needs a saw blade, and the sawmill and water wheel need gears.
- **Settings:** in `rhys_blacksmithing-server.toml`.

## Build order

1. ~~Ore nuggets, tin, and the copper and bronze ingots~~ (done)
2. ~~Crude furnace and flat stone anvil, with copper tools~~ (done)
3. ~~Bronze tools, swords and armour~~ (done)
4. ~~Forge, bellows and iron~~ (done)
5. ~~Steel~~ (done)
6. ~~Foundry, moulds and water power~~ (done)
7. ~~Mithril and the netherite changes~~ (done)
8. ~~Cooling inlay~~ (done). The fur lining is in the Survival mod.
9. Crossbow triggers and arrowheads, together with the Combat mod
10. Armour trim effects

## Still to decide

- **What each armour trim does.** The effects are still to be planned.
