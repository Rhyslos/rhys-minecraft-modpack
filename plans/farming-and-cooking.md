# Farming and cooking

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

There are no full weather seasons. Instead, four months mimic the seasons, and each one lasts 10 Minecraft days. Winter season should make days shorter and nights colder and longer.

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
| Combat | Nothing changes. |
| Magic | No water magic or Nurture. Everything is tended by hand. |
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
| **Total** | **168** | **151** | **4** |  |

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Cooking oven | Furnace |
| Pan | Pressure plate |
| Pantry | Barrel |
| Brewing barrel | Barrel lying on its side |
| All new crops | The existing wheat, carrot and berry bush shapes, which need no model |

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. Soil that dries out, watering and the watering can
2. Slower growth and harvest quality
3. The four months, and longer, colder winter nights
4. The first 4 new crops, to test the system
5. Oven, pan and pot with a handful of recipes
6. Weeds, then the rest of the vegetables, grains and herbs
7. Berries, mushrooms and fruit trees
8. Pantry and cellar
9. Brewery and drinks

## Still to decide

- **Cheese** is used in the baked potato but isn't in the ingredient list. How is it made?
- **Boiling** has no example dish yet.
- **The list of dishes** isn't written. The asset count guesses 20.
- **Drinks:** what do beer, mead and cider do for you?
- **Failed dishes:** what do you get when the ingredients don't match a recipe?
