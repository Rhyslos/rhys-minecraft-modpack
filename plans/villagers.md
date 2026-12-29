# Rhy's Villagers Mod

Turn villages into working societies. Villagers have jobs and tiers, sell what they really make, defend themselves, give quests that change the village, and are linked by roads.

Runs on [Rhylib](rhylib.md). See the [overview](../README.md) for how the mods fit together.

## Design

Villagers are remade from scratch. A village should be a functioning society, not random villagers walking around waiting to trade.

- **Defence:** villagers can defend themselves.
- **Trading:** works differently from today.
- **Jobs:** villagers get new kinds of jobs.
- **Loss:** if the blacksmith dies, the forge stays empty and becomes "abandoned" unless the village has another blacksmith.
- **Heritage:** villager family lines matter because of this.

This system will be intricate and it's hard to predict how it will feel, so it needs extensive testing.

### Village jobs

| Job | What they do |
| --- | --- |
| Farmer | Tends the village crops |
| Guard | Defends the villagers from mobs with sword and shield |
| Archer | Defends the villagers from mobs with a bow |
| Priest | The village healer, found in the church. Wounded villagers come to him. |
| Blacksmith | Runs the forge |
| Cartographer | Gives maps of the area, plus what cartographers already do |
| Merchant | Trades various items |
| Banker | Turns gold into coins |
| Mage (some villages, maybe) | Ties the village into magic and trades magical items |
| Hunter (maybe) | Has a meat rack and smokers |

**Villager tiers:** any villager can take any job, but they start at tier 1 and are pretty bad at it. A tier 3 blacksmith or farmer is valuable and gives access to advanced goods. If they die and someone eventually takes over, that luxury is lost until the new villager works their way up.

- **Getting better:** villagers improve by doing their job, and trading with them speeds it up.
- **Apprentices:** a child who grows up around a tier 3 villager learns by watching. If they take over the job, they start at tier 2 instead of tier 1.

#### Tier 4: Grand Master

Grand Masters are old villagers and super rare to find. They can get you almost anything, for a hefty price.

- **What they offer:** a Grand Master blacksmith can forge mithril for you, and a Grand Master merchant can fetch nearly anything after a few days.
- **Finding one:** you talk to villagers and follow their hints. Someone in the first village might say there's a Grand Master blacksmith in a village to the east, and you follow the trail through 3 or 4 villages until you find him.
- **Rarity:** they don't have to be far from spawn. There's just a really small chance that one exists.
- **Limit:** a village never has more than one Grand Master.
- **Death:** Grand Masters can die like any other villager. A new one then has to arise somewhere else.
- **Making one (idea):** a questline could let you help a villager of your choice become a Grand Master, as long as they have that job.
- **How many:** a few Grand Masters of the same job can exist in the world at once, so you never have to travel something like 25,000 blocks to find a new one.

### Church and raids

Every village has a church. During a raid, all villagers seek refuge in it, and the guards defend the church specifically.

### Money

The currency of the world is gold coins. Players can't craft their own. Instead, you trade in gold to a banker, who turns a set number of gold nuggets into a set number of coins.

### Trading

- **Real stock:** villagers sell what they've made or grown. A bad harvest means less food for sale, and prices go up in winter.
- **Selling to villagers:** they buy what they need for their job, so a smith pays well for ore and a tavern for meat.
- **Orders:** you can ask for something specific, pay part of it up front and pick it up a few days later. Higher tier villagers can take harder orders.
- **Reputation:** helping a village lowers prices and opens better goods. Hurting someone there does the opposite.

### Balancing money

The game limits how many coins come in and gives people good reasons to spend them.

- **Banker limit:** the banker only trades a set amount per player each day.
- **Limited purses:** once a villager has bought enough of something, they stop paying for it.
- **Falling prices:** selling the same thing over and over lowers its price for a while.
- **Everyday spending:** repairs, meals and beds at the tavern.
- **Shared goals:** paying for a guard tower or a rebuilt forge.
- **Big dreams:** Grand Master orders should cost weeks of savings.
- **No free money:** villagers always buy for clearly less than they sell for. A small profit on long trips is fine.

Prices are anchored to one rule: a simple meal costs 1 coin, and a normal day's work earns about 20. These prices are only examples, and they'll be adjusted through playing.

| Thing | Example price in coins |
| --- | --- |
| Bed at a tavern | 3 |
| Iron sword | 40 |
| Guard tower | 300 |
| Grand Master's mithril sword | 1,000 |

### Quests

The mod gets a quest system, and villagers can give quests. Some could be about finding other villages or places along the roads.

- **Real problems:** some quests come from what's happening in the village. If the blacksmith dies, for example, you could be asked to find a new one in another village and escort them back.
- **Classic quests:** there are gathering quests too, but they need a purpose beyond "gather 20 logs".
- **Growing villages:** quests can make a village grow. You bring the resources they ask for, and a few days later there's a new guard tower.

### Roads and the places between villages

- **Roads:** every village connects to its nearest two or so neighbours, with quests and merchants to find along the way. The routes are worked out from the world's seed as new land is created, so they never cut through land that already exists.
- **Villages in different states:** some are abandoned, some have been attacked and some are just fine.
- **Signposts:** show the distances between villages.
- **Crossroads:** where roads split, there could be a mini village for travellers, with a tavern, a small farm, a guard tower and maybe a hut or two.
- **Terrain:** the first version uses simple dirt paths and wooden bridges, and skips a road where the land is too rough.

### Possible buildings

The structures might not all be added. The core villager experience comes first.

- **Tavern:** travelling players can sleep for the night, get food and water, and maybe find more quests.
- **Garrison:** a base for the guards.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | The tavern serves food and beds, but there's no thirst. |
| Farming and cooking | Farmers grow normal crops. Prices don't change with the months. |
| Blacksmithing | The blacksmith sells iron and diamond gear. A Grand Master sells netherite instead of mithril. |
| Magic and Combat | Guards use normal swords and shields, and archers use normal bows. There are no mage villagers. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | Buildings | What to make |
| --- | --- | --- | --- | --- | --- |
| New villagers | 15 | 15 | 1 | 0 | 10 job outfits, 4 tier badges, Grand Master look. Model: villager with arms that can fight |
| Money | 1 | 1 | 0 | 0 | Gold coin |
| Quests | 3 | 3 | 0 | 0 | Quest book icon, quest screen, marker |
| Trading | 2 | 2 | 0 | 0 | Trade and order screen, reputation icon |
| Village buildings | 0 | 0 | 0 | 10 | Church, forge, bank, cartographer, merchant, mage, hunter, guard tower, tavern, garrison |
| Abandoned and attacked villages | 0 | 0 | 0 | 2 | Worn-down versions of the buildings |
| Roads and crossroads | 1 | 1 | 1 | 3 | Model: signpost. Buildings: crossroads hamlet, 2 bridges |
| **Total** | **22** | **22** | **2** | **15** |  |

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Villager with arms that can fight | The pillager body, which already has arms and can hold weapons |
| Signpost | Hanging sign on a fence post |
| Village buildings | The normal village houses, with new signs outside |

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. New villagers with jobs and daily routines, using normal village houses
2. Coins, the banker and trading with real stock
3. Villager tiers, learning by working and apprentices
4. Guards and archers
5. The church, the priest and raids
6. Empty jobs and abandoned workplaces
7. Quests, and villages that grow
8. Crossroads and signposts
9. Roads between villages
10. Grand Masters and their rumours

## Still to decide

- **Heritage and tiers.** The first idea was that family lines decide jobs. Later, any villager could take any job, with apprentices starting at tier 2. I treat the later version as the current one.
- **What refills an empty job,** and how long does it take without help from a player?
- **How children are born** and how a village grows or shrinks in numbers.
- **Losing a village:** can all villagers die, and does it then become an abandoned village?
- **Building styles.** Matching every village style in Minecraft means about five versions of each building.
- **Final prices,** after playtesting.
- **What reputation is worth** in practice, and how you lose it.
