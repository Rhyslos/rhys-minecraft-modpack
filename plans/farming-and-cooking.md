# Rhy's Farming and Cooking Mod

Make farming something you tend, and give you a real kitchen to use the harvest in. Good months, bad months and rotting food make planning ahead worthwhile.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

- **Farming:** gets a rework. Farms need more tending for things to grow well.

### Tending farms

- **Growth:** crops grow much slower than in normal Minecraft.
- **Watering:** placing water blocks next to the soil isn't enough any more. You water the soil by hand, it dries up over time, and then you water it again. Rain waters crops too.
- **Watering tools:** you start with a waterskin on one block at a time, then get a copper watering can that covers a small area. Later, water magic or simple irrigation covers a whole field.
- **Weeds:** they mostly show up on neglected soil, and barely appear if you water regularly. Pulling them gives grass fibre for twine.
- **Yield:** poorly maintained crops give little and bad food. Well maintained crops give plenty of good food.
- **While you're away:** crops, soil and weeds all pause when nobody is nearby.
- **Planning:** since food spoils and some months are bad, surviving long term means planning ahead a little.

#### Harvest seasons

There are no full weather seasons. Instead, four months mimic the seasons, and each one lasts 10 Minecraft days. Winter season should make days shorter and nights colder and longer. In winter it snows lightly, with some fog, and snow covers the ground everywhere except in warm places, unevenly up to 4 layers. It melts over a few days in spring. A blizzard is a one-time event of up to 15 minutes. Snow never breaks grass, stones or flint. The top layer of water freezes at night.

| Month | Harvest |
| --- | --- |
| Spring | Good |
| Summer | Bad, too dry |
| Fall | Good |
| Winter | Bad, too cold |

Bad months slow crops down instead of killing them. Hardy crops like potatoes and carrots still grow a little.

### Cooking and brewing

Cooking gives you something to do with everything you farm, and makes it worth having a kitchen.

- **More food:** the game needs more food types and recipes.
- **Cooking oven:** the last survival station, where you cook.
- **Pantry:** stores food so it lasts longer, and gives you a reason to build cool cellars.
- **Brewery:** makes beer, mead, and fruit and berry ciders.

#### How recipes work

Cooking follows the same idea as alchemy and the other crafting: you pick a base and combine food types with it.

| Base | Method | Example |
| --- | --- | --- |
| Pot | Boiling | Not decided yet |
| Pan | Frying | Beef and potatoes |
| Oven | Baking | Potato and cheese make a baked potato |

Advanced cooking can add side ingredients, with more than two slots or more than one base at a time.

#### Crops and ingredients

| Kind | Ingredients |
| --- | --- |
| Vegetables | Potato, carrot, onion, garlic, leek, tomato, bell pepper, cabbage, broccoli, lettuce, beans, peas |
| Berries | Blueberry, raspberry, strawberry, blackberry |
| Tree fruit | Pear, plum, cherry |
| Grains | Rice, barley, oats |
| Herbs | Thyme, basil, parsley |
| Mushrooms | Chanterelle, porcini, button mushroom, oyster mushroom |
| For brewing | Hops |
| Made from other things | Flour, yeast (left over from brewing beer) |

#### How you get them

- **Farmed:** vegetables, grains, herbs and hops.
- **Foraged:** mushrooms and wild berries, mostly in forests. Mushrooms are best in fall.
- **From trees:** fruit, which takes long to grow but comes back every year.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | Food doesn't rot and there's no thirst, so the pantry only stores food. Watering uses a bucket or watering can instead of a waterskin. |
| Blacksmithing | The watering can is made from normal copper ingots. |
| Magic and Combat | No water magic or Nurture. Everything is tended by hand. |
| Villagers | No tavern or farmers to sell to. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| Watering and weeds | 4 | 4 | 0 | Copper watering can, wet soil, 2 weeds |
| 10 new vegetables | 60 | 60 | 0 | Each: item, seeds and 4 growth stages |
| 3 grains | 18 | 18 | 0 | Rice, barley, oats. Same as vegetables |
| 3 herbs | 12 | 12 | 0 | Each: item, seeds and 2 growth stages |
| Hops | 6 | 6 | 0 | Item, seeds and 4 growth stages |
| 4 berries | 16 | 8 | 0 | Each: item and 3 bush stages. The bushes can share a shape |
| 3 fruit trees | 12 | 6 | 0 | Each: fruit, sapling, leaves and fruiting leaves |
| 4 mushrooms | 4 | 4 | 0 | Chanterelle, porcini, button, oyster |
| Basic ingredients | 3 | 3 | 0 | Flour, yeast, cheese |
| Cooking oven and pan | 4 | 4 | 2 | Models: oven, pan |
| Dishes | 20 | 20 | 0 | A guess of 20 dishes, since they aren't listed yet |
| Pantry | 2 | 2 | 1 | Model: pantry |
| Brewery | 7 | 4 | 1 | Barrel and 5 drinks. Model: brewing barrel |
| Winter | 2 | 2 | 0 | Thin ice, and a snowflake |
| **Total** | **170** | **153** | **4** |  |

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Cooking oven | Furnace |
| Pan | Pressure plate |
| Pantry | Barrel |
| Brewing barrel | Barrel lying on its side |
| All new crops | The existing wheat, carrot and berry bush shapes, which need no model |

## How it works in the game right now

- **Months:** spring, summer, fall and winter last 10 days each, and a new world starts in spring. The game tells you when a month begins, and the date when you log in.
- **Growth:** a well-tended crop takes about 4 days in spring and fall. In summer and winter it's 3 times slower, but only 1.5 times for hardy crops: potatoes, carrots, beetroots, onions, garlic, leeks, cabbage, broccoli, barley, oats, thyme and parsley.
- **Winter:** shorter days and longer, colder nights. Bushes don't grow berries.
- **Snow and fog:** light snow falls all winter, sometimes a bit more and sometimes less, with fog. Rain becomes heavier snow, which doesn't make you or the soil wet. Deserts, savannas and jungles have no winter weather.
- **Snow on the ground:** a thin layer comes in patches during the first day of winter. It builds up unevenly until the middle of winter, to between 1 and 4 layers. In spring it melts over three days: the deep snow first, then the last layer in patches. It only fills empty air, so grass, flowers, loose stones and flint stay where they are. It doesn't lie on farmland, paths, workstations or near torches, and you can build right through it. Digging it with a shovel gives snowballs. Places that are cold all year keep their own snow.
- **Blizzard:** once every winter, on a different day each year. You get a warning first. It lasts between 3 and 15 minutes, with thick fog, wind and more cold, and adds 1 or 2 layers of snow, so 6 at most. The extra snow shrinks away over the next two days. Operators can start it early with `/blizzard`, or `/blizzard 10` for ten minutes.
- **Ice:** the top layer of lakes, ponds and rivers freezes on winter nights, from the shore and inwards, and melts in the morning. Break the ice to get to the water. A torch keeps the water around it open. The sea, streams, and water next to a water wheel or sugar cane don't freeze.
- **Watering:** water next to the soil does nothing. A waterskin waters 1 block, and a bucket or watering can waters 9. The can holds 12 uses. Watered soil stays wet for about a day and a half, and rain waters it too. Crops in dry soil grow 4 times slower.
- **Weeds:** grow on dry, neglected soil and make the crops beside them half as fast. Pull them for grass fibre.
- **Harvest:** the game remembers how each plant was looked after. Neglected plants give about half as much, and poor food. Well-tended ones give one and a half times as much, and fine food.
- **Bone meal** helps with one growth stage at a time.
- **Seeds:** cutting grass has an 8% chance to give seeds for one of the 17 new crops.
- **Wild food:** berry bushes in forests and plains, and four kinds of mushrooms in forests. New mushrooms come up around you, mostly in fall. Right-click bushes to pick them.
- **Fruit trees:** pear, plum and cherry trees grow wild now and then. They get fruit in fall, once a year. Right-click the fruit to pick it.
- **Cooking oven:** bricks and cobblestone. Put in up to 4 ingredients and fuel, then press Cook. With nothing else it bakes, with a pan it fries, and with a clay pot, copper pot or cauldron it boils.
- **Discovering dishes:** the first time you cook a real dish you learn it, and it shows up in a list next to the oven. Anything else becomes plain mash.
- **Cheese:** boil a bucket of milk. **Flour:** 2 of any grain. **Yeast:** left over from beer.
- **Pantry:** 6 rows of storage. Food keeps forever in it, as long as no sunlight reaches it, so a closed room is enough.
- **Brewing barrel:** right-click with ingredients and water, wait 2 days, then take 4 drinks with glass bottles. Sneak and use it with an empty hand to empty it.
- **Drinks:** beer makes you tougher, mead heals you slowly and ciders make you faster. All of them quench thirst and keep you warm for 3 minutes. After more than 2, the screen sways until it wears off.
- **Settings:** in `rhys_farming-server.toml`.

### Dishes

| Base | Dish | Ingredients |
| --- | --- | --- |
| Baked | Flatbread | Flour |
| Baked | Fresh bread | Flour, yeast |
| Baked | Baked potato with cheese | Potato, cheese |
| Baked | Meat pie | Flour, meat, any vegetable |
| Baked | Fruit pie | Flour, 2 fruit |
| Baked | Berry pie | Flour, 2 berries |
| Baked | Roast dinner | Meat, potato, any vegetable, any herb |
| Baked | Dried meat | Meat |
| Baked | Smoked fish | Fish, any herb |
| Fried | Beef and potatoes | Beef, potato |
| Fried | Rice bowl | Rice, meat, any vegetable |
| Boiled | Cheese | Milk bucket |
| Boiled | Porridge | 2 oats |
| Boiled | Vegetable soup | 3 vegetables |
| Boiled | Tomato soup | 2 tomatoes, any vegetable |
| Boiled | Mushroom soup | 2 mushrooms, any herb |
| Boiled | Fish stew | Fish, potato, any vegetable |
| Boiled | Hearty stew | Meat, potato, 2 vegetables |
| By hand | Garden salad | Lettuce, tomato, any vegetable |
| By hand | Cheese sandwich | Any bread, cheese |

### Drinks

| Drink | Ingredients, plus water |
| --- | --- |
| Beer | 3 barley, 1 hops |
| Mead | 2 honey bottles |
| Apple cider | 4 apples |
| Pear cider | 4 pears |
| Berry cider | 4 berries |

## Build order

1. ~~Soil that dries out, watering and the watering can~~ (done)
2. ~~Slower growth and harvest quality~~ (done)
3. ~~The four months, and longer, colder winter nights with snow, fog and ice~~ (done)
4. ~~New crops~~ (done)
5. ~~Oven, pan and pot~~ (done)
6. ~~Weeds~~ (done)
7. ~~Berries, mushrooms and fruit trees~~ (done)
8. ~~Pantry~~ (done)
9. ~~Brewery and drinks~~ (done)
10. Irrigation for a whole field
11. Selling drinks to villagers, together with the Villagers mod

## Still to decide

- **The dishes** are Claude's suggestions from the ingredient list. Rhy can swap any of them.
- **Irrigation** is mentioned next to water magic, but isn't designed yet.
