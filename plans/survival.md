# Rhy's Survival Mod

Slow down the start of the game and make staying alive matter: tools you have to work for, water, food that rots, temperature, leatherworking and sleep. This is the most important mod to get in.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

Survival is the most important part to get in. The difficulty is firm: running low makes you weaker first, and ignoring it for long enough kills you.

### Early game

The start is slower than normal Minecraft, but it shouldn't be annoying.

1. **Flint axe:** crafted from sticks and flint, which comes from gravel. You need it to fell whole trees and to split logs. Logs can be punched loose one at a time, but they're no use without an axe and a woodcutting log.
2. **Trees:** breaking a block of the tree makes the whole tree fall over.
3. **Planks:** you craft a woodcutting log, stand logs on it with your axe and split them into crude planks with one hit. Crude planks are their own block, and you get fewer of them per log than proper planks. A sawmill could make this more automated later.
4. **Stones:** digging enough gravel can give you a stone, which is an item and not a stone block.
5. **Stone mallet (name not final):** crafted with a stone. It breaks stone blocks, which drop more stones instead of the block. Stones can be crafted into cobblestone.
6. **Iron:** the mallet is also how you first get iron nuggets, which are smelted into ingots.
7. ~~**Blacksmithing:** ingots don't immediately give you armour and tools. There is a blacksmithing step in between.~~ (done)
8. ~~**Pickaxes:** there are no wooden or stone pickaxes. You use the mallet until you can make a copper pickaxe, which is the first tool that gives you whole stone blocks.~~ (done)

#### Keeping the start smooth

- Only natural trees fall over, so buildings made of logs are safe.
- Loose flint can be found on the ground, mostly near rivers and on gravel, and very rarely in woods and open plains. Loose stones are found all over, mostly near rivers and hills.
- A flint axe should take a few minutes, and the mallet should be ready by the first evening.
- The mallet drops 2 or 3 stones per block.

#### From logs to planks

| Station | What you need | Planks per log |
| --- | --- | --- |
| Woodcutting log | Flint axe | 2 crude planks |
| Woodworking bench | Crude planks, stones and a metal saw blade | 4 proper planks |
| Sawmill | The bench, metal gears and a water wheel in running water | 6 proper planks, cut automatically |

Crude planks are enough for a crafting table, tool handles, campfires, a small crate and a simple shelter. Doors, full-size chests, barrels, boats, shields and nicer building blocks need proper planks.

**Crafting table:** it can do far less than in normal Minecraft and is no longer the station for crafting everything. Woodworking gets its own bench, with a sawmill.

| Station | What you make there |
| --- | --- |
| Inventory | Flint axe, sticks and other tiny things |
| Crafting table | Crude basics such as the mallet, torches, campfires, a crate and a bedroll |
| Woodworking bench | Furniture, storage, doors, boats, bows and shields |
| Fletching table | The better arrows |
| Forge | Metal tools, weapons and armour |

The cooking oven is the last survival station. There should be around five or six in total. If you try a recipe in the wrong place, the game tells you which station it needs.

#### Early materials and light

- **Grass:** cutting tall grass with flint gives a material you can craft into twine, or maybe cloth.
- **Early torch:** made from tree resin or sap, cloth and a stick. This torch has to be lit with flint and steel, or from a fire that's already burning. A burning torch in your offhand can light as many others as you like.
- **Other torches:** charcoal and coal also work.
- **Small flint and steel:** gravel has a chance to give an iron nugget, which lets you craft a flint and steel right away without a full ingot. It has much less durability than the normal one, maybe 10.

### Leatherworking

Leather protects and fur warms. Fur is great in snow, but in the desert it counts as warm clothing and drains your water.

| Animal | Material | Used for |
| --- | --- | --- |
| Rabbit | Small pelt | Small waterskin (a drink or two), fur wraps or hood, boot lining, small pouch, bedroll with twine |
| Cow, horse | Thick leather | Leather armour, straps, big waterskin |
| Pig | Thin leather | Grips, pouches, book covers |
| Sheep | Sheepskin | Warm lining, bedding |
| Goat | Tough, light leather | Boots, backpacks |
| Wolf, fox | Fur | Warm cloaks and hoods |
| Polar bear | Heavy fur | The warmest clothing in the game |

Fur wraps give almost no protection. Boot lining keeps you warm in snow and stops you sinking in.

#### Backpack and pouch

You have two extra slots: one for a pouch, with 2 rows of 9 slots, and one for a backpack, with 4 rows of 9 slots. Pressing B opens both next to your inventory, so you can move things between them. The backpack is on top and the pouch is below it, each in its own grid.

Working a hide takes three steps:

1. Scrape the raw hide with flint.
2. Rub it with salt, or it rots like food does. Rabbit pelts skip this step.
3. Hang it on a drying rack made from sticks and twine. It dries while you do other things.

### Grappling hook

An item you can throw by hand. It's also an arrow and bolt type, so bows and crossbows can shoot it further than you can toss it. When shot, it has enough power to embed itself in any wall. Built: hold the hook in the left hand and the bow or crossbow in the right.

The rope is attached to the player first, so you can swing on it. You can choose to drop it, which detaches it from you and leaves it hanging for friends to use.

- Made from an iron hook and rope, which is braided from twine.
- When thrown by hand, it only grabs solid edges.
- The length of your rope limits how far you can go.
- While attached, you can climb up or let out rope, and it catches you if you slip.
- You get the hook and rope back when you take it down.

### Water

Water is something you deal with occasionally, like food. It should never be a constant nuisance. How safe it is depends on where you get it.

| Source | Safety |
| --- | --- |
| Flowing river | Perfectly safe, unless it's in a swampy biome |
| Still water | 50/50 chance of sickness |
| Swampy water | Guaranteed sickness |
| Rain | Safe |
| Melted snow | Safe |
| Any boiled fresh water | Safe, even swampy water |

- **Sickness:** gives the hunger effect, and maybe slowness.
- **Storage:** water doesn't spoil.
- **Rivers:** Minecraft's rivers don't really flow, so water in river biomes counts as flowing. Lakes and ponds count as still.
- **Boiling:** a clay pot over a campfire works from day one. A copper pot comes later.
- **Ocean water:** drinking it makes you thirstier. Boiling it gives you salt instead of drinking water. Later, an alchemy bench can give you both salt and water from it.
- **Salt inland:** rock salt can be found in caves or dry biomes.
- **Pace:** a full water bar lasts about as long as a full hunger bar. Sprinting, fighting and heat drain it faster, and standing around at home barely does.

### Food

- **Food and water values:** new food items give food and water depending on what they are.
- **Variety:** varied food fills you more. Eating the same type fills you less over time, but not at a punishing rate.
- **Freshness:** fresh food is better. Food left for a while feeds you less, and it can rot.
- **Preserving:** salting, smoking and other preservation methods become important. Preserved food keeps forever, but fresh food always feeds you more. There are two drying racks, one for food and one for pelts, and the food rack also gives you easy smoking early in the game. With a campfire under it, food gets smoked, which is faster but uses fuel. Without a fire it air-dries, which is slow but free.
- **Stages:** food goes from fresh to stale to rotten, and food in the same stage still stacks.
- **Storage:** food keeps forever in a cellar or a salted barrel, so it lasts while someone is offline. A cellar is a place, any dark room underground. A salted barrel is a block that works anywhere.

### Temperature

- **Wet or out at night:** rain, swimming and night-time cold count. Being wet at night makes you freeze, but not badly. The effect could be shivering that partly stops health regeneration.
- **Lining or cooling:** an armour piece can have a warm lining or a cooling inlay, never both.
- **Cold biomes:** these are dangerous. Unlined metal armour is so bad in snow that it isn't worth wearing: it's heavy, you sink into the snow faster, and the cold metal makes you freeze. You wear leather instead, or line your armour with fur. Any armour can be lined, and mithril is especially good because it's light.
- **Deserts:** warm clothing drains your water fast, and being completely parched eventually kills you. Armour with a cooling inlay cools you down instead.
- **Nether:** armour needs a fire resistance enchantment so you don't boil.
- **Fire sources:** campfires and other fires give off heat in a radius, which helps against the cold.

### Sleep

- **Spawn point:** every bed, including the bedroll, lets you choose between setting your spawn point and just sleeping. That way you can travel a lot without moving your spawn point.
- **Bedroll:** made from rabbit pelts and twine, and easy to bring when you travel.
- **Skipping the night:** sleeping still skips it, but the world catches up on those hours. Crops grow, soil dries, food ages and racks keep drying. You wake up a bit hungry and thirsty.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Blacksmithing | The woodworking bench and sawmill take plain iron parts instead of a saw blade and gears. The mallet drops raw ore instead of ore nuggets. |
| Farming and cooking | Rotting, water values and preserving still work on all normal Minecraft food. |
| Magic or Combat | The grappling hook can only be thrown by hand. Hides, sinew and string have fewer uses. The Nether check uses normal Fire Protection. Sea water gives salt when boiled, but never drinking water. |
| Villagers | Nothing changes. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| First tools | 2 | 2 | 2 | Mallet, stone item. The flint axe is Minecraft's iron axe, recoloured. Models: loose flint and loose stones on the ground |
| Woodworking | 14 | 13 | 4 | Crude planks, crude crate, gear, 2 saw blades. Models: woodcutting log, woodworking bench, sawmill, water wheel |
| Early materials | 5 | 5 | 0 | Grass fibre, twine, cloth, resin, rope |
| Early torch and small flint and steel | 3 | 2 | 0 | Torch lit and unlit, small flint and steel |
| Hides and leather | 12 | 6 | 0 | 6 raw hides and 6 finished materials |
| Drying racks | 2 | 2 | 2 | Models: food rack, pelt rack |
| Warm clothing | 0 | 0 | 2 | Minecraft's leather clothes in the colours of the fur. Models: hood, cloak |
| Pouch and backpack | 4 | 4 | 1 | 2 icons, the empty slots and 1 worn texture. Model: backpack |
| Water | 7 | 5 | 2 | 2 waterskins full and empty, thirst bar. Models: clay pot, copper pot |
| Preserving and rotting | 6 | 6 | 0 | Salt, rock salt, salted barrel, stale and rotten overlays |
| Temperature | 4 | 4 | 0 | Temperature icons, effect icons, freezing and heat screen effects |
| Bedroll | 2 | 2 | 1 | Icon and block. Model: bedroll |
| Grappling hook | 3 | 3 | 1 | Icon, hook, rope. Model: hook |
| **Total** | **64** | **54** | **15** |  |

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Loose flint and stones | Stone button |
| Woodcutting log | Stripped log |
| Woodworking bench | 2 crafting tables side by side |
| Sawmill | Stonecutter, which already has a blade |
| Water wheel | Plain block with a wheel texture |
| Food rack and pelt rack | Open trapdoor |
| Hood and cloak | Leather helmet and chestplate |
| Backpack | Chestplate |
| Clay pot | Decorated pot |
| Copper pot | Cauldron |
| Bedroll | Carpet, 2x1 |
| Grappling hook | Arrow, with a lead as the rope |

## How it works in the game right now

- **Flint axe:** 2 sticks and 1 flint, made in the inventory. Lasts for 64 uses, and each log in a felled tree counts as one.
- **Finding sticks:** leaves have an extra 20% chance to drop a stick, since you need sticks before you can cut a tree.
- **Trees:** the whole tree tips over away from you, and the wood ends up in a line where the trunk lands. Sneak to break only one log. Logs placed by players never fall.
- **Punching wood:** works as normal, one log at a time.
- **Woodcutting log:** any log and a flint axe. Right-click it with an axe to stand a log from your inventory on it, which is as thin as a stone wall post. One left click with the axe splits it into 2 crude planks, and you can swing once a second. Break the standing log without an axe to get it back.
- **Crude planks:** make a crafting table or sticks, and work as furnace fuel.
- **Loose stones and flint:** stones lie on natural ground all over the overworld, and more often by rivers, hills, mountains and beaches. Flint is mostly found on river banks and on gravel. It's very rare on grass anywhere else, and never lies on sand. Right-click to pick them up. Gravel also has a 25% chance to give a stone.
- **Stone mallet:** 2 stones and a stick, made in the inventory. Lasts for 120 blocks. It smashes natural stone into 2 or 3 stones, and mines everything a stone pickaxe could, so iron ore gives raw iron until the Blacksmithing mod adds nuggets.
- **Cobblestone:** 4 stones. Placed cobblestone comes back whole.
- **Pickaxes:** wooden and stone ones can't be crafted. Until the Blacksmithing mod is in, an iron pickaxe is the first.
- **Grass fibre:** cut grass or ferns with flint, the flint axe, a sword or a hoe. 2 fibre make twine, 4 twine make cloth and 3 twine make rope.
- **Resin:** each log of a felled tree has a 20% chance to drop some.
- **Dropped blocks:** lie still on the ground as small blocks until you right-click them, which also takes the same kind lying right next to it. Other items are still picked up by walking over them.
- **Resin torch:** resin, cloth and a stick make 4 unlit torches. It only burns in a hand or placed in the world, and goes out if you put it away, drop it or break it. Right-click a placed torch with an empty hand to take it, still burning.
- **Lighting torches:** use a burning torch or flint and steel on a placed torch, or click a fire with an unlit torch in your hand, which lights one of them. With a burning torch in the other hand, torches you place are already lit. Torches made with coal light themselves when placed.
- **Small flint and steel:** an iron nugget and flint, lasts 10 uses. Gravel has an 8% chance to give an iron nugget.
- **Temperature:** shown by a thermometer left of the hotbar, and as an effect when you're too cold or too hot. Hold the mouse over the effect in the inventory to see how to fix it. Milk doesn't take it away. It changes slowly. In the cold, frost creeps in from the corners of the screen, you can see your breath, and your view shivers for 1 second with 5 seconds of calm in between, or 2.5 seconds once the cold starts to hurt you. Shivering halves healing, and freezing stops healing, slows you down and costs half a heart every 4 seconds.
- **Cold:** snowy biomes, night, rain, water and high mountains. Leather warms you, metal armour makes it worse and slows you in snow, a roof helps, and campfires, furnaces and other big fires warm you within about 6 blocks.
- **Heat:** the desert is hot by day, and warm clothes make it worse. It makes you thirsty much faster. The Nether boils you unless your armour has Fire Protection, or you have Fire Resistance.
- **Thirst:** ten drops above the hunger bar. Sprinting, jumping, fighting and mining use water, heat uses a lot, and resting uses almost none. At zero you lose half a heart every 4 seconds until you drink or die. You don't get thirsty on peaceful.
- **Drinking:** right-click water with an empty hand, or look up in the rain. River water is safe. Lakes, ponds and wells have a 50% chance to make you sick each time you stop to drink. Swamps always do. The sea, including beaches, makes you thirstier.
- **Sickness:** a minute of the hunger effect, with slowness for the first half.
- **Clay pot:** 5 clay balls. Holds 4 drinks, and one drink is 2.5 drops. Dip it in water or fill it with a bucket, waterskin or snowballs, or leave it out in the rain. It takes 20 seconds to boil over a campfire or other big fire. Sea water leaves 1 salt per drink. Drink from it or take the salt with an empty hand. It keeps what's inside when you break it.
- **Small waterskin:** 2 rabbit hides and a twine, holds 2 drinks. Use it on water to fill it. On a pot, it fills up with clean water, or pours in water that needs boiling.
- **Buckets and bottles:** remember what kind of water they were filled with.
- **Food and drinks:** melons, apples, berries, carrots, beetroots, soups, stews, milk and potions also give some water. Dried kelp takes a little.
- **Beds:** using one only sleeps. Sneak and use it to set your spawn point. This goes for every bed, and the bedroll.
- **Bedroll:** 3 rabbit hides and 3 twine.
- **Sleeping:** crops and saplings near players grow as if the night had passed, and you wake up a bit hungry and thirsty.
- **Rotting:** raw meat and hides go stale after a day and a half and rot after 3 days. Cooked meat lasts 6 days, bread 8, fruit and vegetables 4 to 10. Stale food feeds you 60%, and rotten food 25% with a big risk of getting sick. Rotten food can't be cooked. Honey, golden food and dried kelp never rot.
- **Preserving food:** salted, smoked and dried food keeps forever and feeds you 75%. Smoked and dried meat counts as cooked.
- **Salting:** craft one salt with up to 8 pieces of the same meat or fish.
- **Food drying rack:** sticks and twine, holds 4 pieces. Air-drying takes 20 minutes. Over a lit campfire you can right-click it with wood or coal, and then smoking takes 4 minutes.
- **Cellar:** any chest in a dark room at least 3 blocks underground, with light level 7 or less. Food doesn't get older in it.
- **Salted barrel:** a barrel and 4 salt. Food doesn't get older in it, anywhere.
- **Variety:** food you haven't had among your last 10 meals feeds you 15% more. After three of the same, each one feeds you a bit less, down to 70%.
- **Rock salt:** in caves everywhere, and closer to the surface in deserts, badlands and savannas. Gives 2 to 4 salt.
- **Hides:** cows, pigs, sheep, goats, wolves, foxes and polar bears drop raw hides. Craft a hide with flint to scrape it, which keeps the flint, then with salt, then hang it on a pelt drying rack for 20 minutes. Rabbit hides don't need salt.
- **Leather:** thick leather makes leather armour, thin leather makes books and item frames. Rabbit hides no longer become leather.
- **Large waterskin:** 2 thick leather and twine, holds 6 drinks.
- **Warm clothing:** a hood and a body piece each in rabbit fur, fur and heavy fur. Rabbit fur is as warm as leather, fur is twice as warm and heavy fur three times. Goat boots protect but hardly warm.
- **Lining:** craft any armour piece with sheepskin, fur or a cured rabbit pelt. It gets warm, and metal is no longer cold or slow in snow. Lined leather boots become fur-lined boots, which can walk on powder snow.
- **Backpack and pouch:** both have a slot in the normal inventory. Right-click or shift-click a bag to put it on. Press B, or right-click it in its slot, to open them. Things stay inside when you take a bag off, and bags drop when you die. You can see others' backpacks.
- **Crude crate:** 8 crude planks, 2 rows of storage.
- **Woodworking bench:** crude planks, 2 stones and an iron ingot. The only place to make proper planks, chests, boats, beds, bows, shields and other woodwork. Simple shapes like slabs, stairs, doors and fences are made at a normal crafting table, once you've learned them. If you try it somewhere else, the game says so. It can also make everything a crafting table can.
- **Sawmill:** a woodworking bench, 3 iron ingots and planks. Cuts a log into 6 planks every 5 seconds while a water wheel next to it touches a river or flowing water. Hoppers can fill and empty it.
- **Grappling hook:** 3 iron ingots and a rope, with 16 blocks of rope. Each extra rope adds 8, up to 48. Throw it at the top edge of something. Hold jump to climb, sneak to let out rope, and swing by moving. Use it again to leave the rope hanging, or sneak and use it to pull it back. A hanging rope works like a ladder, and anyone can take it down by sneaking and right-clicking with an empty hand.
- **Iron parts:** without the Blacksmithing mod, the bench, sawmill and wheel use plain iron ingots. With it, they need a saw blade and gears.
- **Copper pot:** 5 copper ingots. Works like the clay pot, but boils twice as fast.
- **Settings:** numbers like planks per log, stones per block and the drop chances can be changed in `rhys_survival-server.toml`. Each player can change the frost and shaking in `rhys_survival-client.toml`.

## Build order

Each step ends with something you can play.

1. ~~**Wood:** flint axe, falling trees, woodcutting log, crude planks~~ (done)
2. ~~**Stone:** mallet, loose stones and flint, no wooden or stone pickaxes~~ (done)
3. ~~**Thirst:** water bar, safe and unsafe water, sickness, rain and snow, clay pot, salt from the sea, a simple waterskin~~ (done)
4. ~~**Grass and light:** grass fibre, twine, cloth, rope, resin torches, small flint and steel~~ (done)
5. ~~**Temperature and sleep:** cold, heat, getting wet, warm fires, bedroll, sleeping without moving your spawn point~~ (done)
6. **First big playtest** with a friend, on a new world. Moved to the end, so everything is tested in one go.
7. **Food:** fresh, stale and rotten food, variety, rock salt, food rack, smoking, salted barrel
8. **Hides:** scraping, salting and drying hides, all the leathers and furs, both real waterskins
9. ~~**Clothing and bags:** fur clothing, lined boots, pouch, backpack~~ (done)
10. ~~**Woodworking bench:** proper planks, crude crate, the smaller crafting table, a hint when you use the wrong station~~ (done)
11. ~~**Sawmill:** gears, water wheel, automatic planks~~ (done)
12. ~~**Grappling hook:** throwing, climbing and leaving the rope first, then swinging~~ (done)

## Still to decide

- **Arrow shafts come too late.** The crude bow is an early weapon, but shafts are made at a woodworking station that needs a metal saw blade. Until then you'd only have sharpened sticks. Should the woodcutting log also make a few shafts?
- **Number of stations.** The goal is five or six survival stations. Counting the woodcutting log, crafting table, woodworking bench, fletching table, forge, oven, racks, pantry and brewery, it's already more. Either raise the goal or count some as furniture.
- **Weapons on the woodworking bench:** bows and shields are listed there, but they belong to the Combat mod, which has to add them to this bench.
