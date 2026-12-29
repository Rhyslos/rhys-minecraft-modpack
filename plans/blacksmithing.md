# Rhy's Blacksmithing Mod

Turn metal into a craft. Ore becomes nuggets, nuggets become ingots, and ingots are heated, shaped, cooled and assembled into gear across three tiers of equipment.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **Mining:** ore drops something like ore nuggets, which are smelted together to craft ingots.
- **Blacksmithing:** becomes more interesting. Specific kinds of ore need advanced foundries to process.

### Blacksmithing tiers

The steps are the same at every tier: heat the metal, shape it, cool it in water and put the parts together. Only the equipment gets better.

|  | Crude | Mid | Advanced |
| --- | --- | --- | --- |
| **Heat** | Clay and stone furnace, burning charcoal | Brick forge with leather bellows | Foundry, with bellows run by a water wheel |
| **Shape** | Stone mallet on a big flat stone | Metal hammer on an iron anvil | Moulds for casting, and a water-powered hammer |
| **Metal** | Copper, then bronze, and tiny bits of iron | Iron | Steel and the special ores |
| **You make** | First tools, first saw blade, iron arrowheads | Iron tools, weapons, armour, crossbow triggers, gears | The best gear, heavy crossbow arms, large batches |
| **Feel** | Slow, one piece at a time | You do the hammering yourself, so a good blacksmith shines | Simple things are cast in batches, but the best weapons are finished by hand |

- **Crude to mid:** the crude furnace isn't hot enough for bigger pieces of iron. Bellows fix that, and they need thick leather.
- **Mid to advanced:** needs iron gears and a water wheel, the same parts the sawmill uses.
- **Steel:** iron heated with charcoal or coal, so it doesn't need a new ore.

#### Repairs

Blacksmiths repair gear, and it costs no XP. It's done by players at the forge, or by a blacksmith villager if the Villagers mod is installed.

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
| Netherite | Heavy, tough and fireproof | Tanks and the Nether |
| Gold | Weak for tools | Magic gear such as staffs, rings and tome fittings |

- **Foundry:** mithril and netherite need the advanced foundry.
- **Diamond tools:** removed. Diamonds are set into gear instead, and steel can mine obsidian.
- **Armour lining:** pelts and similar materials can line any armour. Mithril is light, so lined mithril is especially good for players who prefer colder environments. There is also a cooling inlay, which makes armour cool you down in the desert.
- **Gems:** armour trims get small effects instead of being only for looks. Effects are to be planned.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | There's no mallet, so ore nuggets come from normal pickaxes. Fur lining and the cooling inlay have no effect, so they're hidden. |
| Farming and cooking | No copper watering can or cooking pots. |
| Magic and Combat | Makes tools, normal swords and armour. No two-handed swords, battle axes, daggers, spears or crossbow parts. Gold is only used for its normal things, and trim effects tied to mana are hidden. |
| Villagers | No blacksmith villagers. Players do all the smithing. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| Ores, nuggets and ingots | 16 | 6 | 0 | Tin, bronze, steel and mithril, plus ore nuggets for the existing metals |
| Crude smithing | 3 | 3 | 2 | Models: clay and stone furnace, flat stone anvil |
| Mid smithing | 5 | 5 | 2 | Hammer. Models: brick forge, bellows |
| Advanced smithing | 11 | 11 | 3 | 4 moulds, molten metal. Models: foundry, crucible, water-powered hammer |
| Metal parts | 36 | 6 | 0 | 6 parts (such as axe head and blade) in 6 metals |
| New tools and swords | 20 | 5 | 0 | 5 types in copper, bronze, steel and mithril |
| New armour | 24 | 6 | 0 | 4 sets in copper, bronze, steel and mithril, icons and worn textures |
| Armour lining and cooling inlay | 4 | 4 | 0 | 2 items and 2 overlays |
| Small parts | 3 | 3 | 0 | Iron trigger, nails, straps |
| **Total** | **122** | **49** | **7** |  |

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
| Water-powered hammer | Grindstone |

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. Ore nuggets, tin, and the copper and bronze ingots
2. Crude furnace and flat stone anvil, with copper tools
3. Bronze tools, swords and armour
4. Forge, bellows and iron
5. Steel
6. Foundry, moulds and water power
7. Mithril and the netherite changes
8. Fur lining, cooling inlay and trim effects

## Still to decide

- **How much skill the hammering takes:** a set number of hits, good timing, or a small minigame.
- **What each armour trim does.** The effects are still to be planned.
- **Diamonds in gear:** diamond tools are gone, and diamonds are set into gear instead. What does that give you?
- **Netherite** used to be made by upgrading diamond gear. What is it made from now?
- **Repair costs:** which materials a repair uses, and whether gear can be repaired forever.
- **Gears and the water wheel** are shared with the Survival sawmill. They need one home, probably Rhylib.
