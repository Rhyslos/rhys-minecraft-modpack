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
| Village Elder | Leads the village and heals the wounded, and is found in the church. While it's light and calm, hurt guards get a splash potion where they stand. |
| Blacksmith | Runs the forge |
| Cartographer | Gives maps of the area, plus what cartographers already do |
| Merchant | Trades various items |
| Banker | Turns gold into coins |
| Mage (some villages, maybe) | Ties the village into magic and trades magical items |
| Hunter (maybe) | Has a meat rack and smokers |
| Fisher | Fishes from the pier and sells the catch. Only in harbours. |
| Shipwright | Builds and sells boats. Only in harbours. |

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

- **Roads:** every village connects to its nearest three or so neighbours, with quests and merchants to find along the way. The routes are worked out from the world's seed as new land is created, so they never cut through land that already exists.
- **Villages in different states:** some are abandoned, some have been attacked and some are just fine.
- **Signposts:** show the distances between villages.
- **Crossroads:** where roads split, there could be a mini village for travellers, with a tavern, a small farm, a guard tower and maybe a hut or two.
- **Terrain:** roads search for the easiest way. They go around mountains, climb in bends, and cross rivers where they're narrow. With the [Terrain mod](terrain.md) they also get ledges along mountainsides.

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
| Magic or Combat | Guards use normal swords and shields, and archers use normal bows. There are no mage villagers. |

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

## How it works in the game right now

Everything below is built. The numbers are first guesses, and most can be changed in `rhys_villagers-server.toml`. Prices are in text files, one per job.

**Villages**

- **Old and new worlds:** normal villages change the first time someone comes near. Every normal villager is replaced, and the village gets a church, tavern, forge, market and bank if there's room.
- **Your own villages:** villagers brought to a place without a village live there too, but nothing is built without a quest.
- **States:** about 8 in 100 villages are abandoned, 10 in 100 have just been attacked, and the rest are fine.
- **Daily life:** they work, meet in the tavern in the evening and sleep in their own bed. Farmers harvest and replant, and guards patrol day and night.
- **Food:** farmers and players bring it, and everyone eats. When there's enough food and a free bed, a child can be born. It grows up in 4 days.
- **Losing people:** an empty workplace gets cobwebs. After 12 days someone without a job takes over at tier 1, or tier 2 if they grew up watching a master.
- **Ruins:** an abandoned village has holes in the roofs, cobwebs and overgrown fields from the moment its land is made, and skeleton spawners in two of the houses. The neighbours talk about it. When the spawners are gone and you've told an elder nearby, everyone who helped gets 20 reputation there and you get 25 where you told it. After 10 days everyone on the server hears that it's being rebuilt. Two guards and three others move in, and then one more every day.
- **Mending** takes 10 days. Every block that fell down is remembered together with its land, and only put back where nobody has built anything else. It happens when the land is loaded, or one block at a time where a player is watching.
- **Losing everyone:** after 5 days without people, a village becomes a ruin in the same way. Only while nobody is near.
- **Raids:** about every 15 days per village, at night and only when a player is near. The bell rings, everyone runs to the church and the guards fight. Everyone who was there gets reputation for it.

**Talking**

- Right-click a villager. They answer from 270 lines, depending on job, tier, mood, how well they know you, time, weather, month and what's going on in the village.
- They remember you, and some choices are remembered too.
- You can write your own lines. See [How to write dialogue](<../rhys-villagers-mod/How to write dialogue.md>).

**Money and trading**

- **Banker:** 5 gold nuggets for 1 coin, 30 coins per player per day.
- **Stock:** made from the villager's supplies. Selling them materials gives them more to work with.
- **Selling to them:** the price falls to half as they get enough, and then they stop buying until the next day.
- **Orders:** half now and half when you pick it up. After 10 days without paying, you lose 10 reputation.
- **Reputation:** from -100 to 100. Prices go from 60% more to 20% less. Below -50, they won't trade at all. Reaching 60 opens the Grand Master quest.
- **Losing reputation:** hitting (-4), killing (-40), breaking a promise (-8), giving up a quest (-3), not paying for an order (-10), and bad choices in quests.
- **Services:** the smith repairs, the priest heals, the innkeeper has beds (3 coins) and free water, and the cartographer has maps to the next village (8 coins). With the Atlas mod, the cartographer also [copies and links atlases](atlas.md).

**Quests**

| Quest | About |
| --- | --- |
| A new worker | Someone important has died. Find a new one in another village and walk them home. |
| A new building | Guard tower, garrison, house or field. Bring materials or pay. It stands three days later. |
| Monsters | Make the nights safer |
| A letter | To a village down the road |
| Food, arrows, coal | What someone needs for their job |
| Medicine | For a sick child. The merchant offers you more for it. |
| The thief | Turn them in, pay it back for them, or take a share |
| A masterpiece | Help a tier 3 smith, merchant, priest or cartographer become a Grand Master |

**Roads**

- New land gets roads from each village to its nearest three, with signposts. The road to the nearest one is wider. Roads that would run side by side become one, and split where they have to, with a sign at the crossroads.
- Roads never go up faster than one block for every four, with slabs on the half steps. Dirt and dirt path have their own slabs for that, and a shovel turns one into the other. Small bumps are cut away and dips are filled.
- Packed earth on grass, sandstone in the desert, and cobbles on rock and in snow.
- Bridges are only built over rivers, lakes and the sea. They have railings, which open where another road goes on from the bridge, and the longer ones are high enough for a boat. Where water is wider than 90 blocks there's no road at all.
- The church, tavern, forge, market and bank are part of the village from the moment its land is made. If there isn't room for one, the villagers build it themselves a few days later. Inns along the road also come with the land.
- Lanterns on posts stand by the road here and there, and closer together near villages and crossroads.
- Some crossroads and longer roads have a few buildings, and many have nothing. There are nine kinds: an inn with a stable, a hamlet, a farm, traders, a lookout on high ground, a smithy, a woodcutter, a shrine, and travellers in a camp. Two stops are never closer than 380 blocks, and two of the same kind are further apart than that.
- Traders and travellers have a wagon, designed by Rhyslos, with a mule tied to a post beside it.

**Harbours**

- About one village in four lies by calm water and has a harbour. Most are by the sea, and some by a large lake.
- The quay follows the shore and is 40 to 90 blocks long. Along it there are 3 to 8 houses, both on land and on stilts, 1 to 3 piers, a fish market, racks for drying fish, and a boatyard with a hull that's half done. They come in a different order in every village. A street leads down to it from the middle of the village.
- The tavern is always on the quay. By the sea there's always a lighthouse at one of the ends. It's only for the looks.
- Two fishers and a shipwright live there, and more people the more houses there are. Fishers stand on the pier in the morning and sell the catch in the afternoon.
- By the sea there's always a garden of coral with glowing sea pickles, about 160 blocks along the shore and 80 out, in cold seas too. There's none in lakes.

**Grand Masters**

- About 1 in 25 villages has one. Ask anyone about rumours. Far away you only get a direction, and close by you get the name of the village.
- They take orders for mithril gear (netherite without the Blacksmithing mod), and things like elytra and tridents.
- If one dies, a new one arises in a village nobody has found yet.

**Choices Claude made**

- **Innkeeper:** a new job, because someone has to run the tavern.
- **Names, moods, all dialogue, prices and the stories in the quests** are Claude's suggestions.
- **Tavern beds** can only be slept in after paying.
- **Buildings** are simple stand-ins made of blocks, in the wood that fits the village.

## Still to do

- **Bug:** our structures suddenly pop into the world when you get close to them, which looks bad. They should be there from a distance. Found by Rhy, not fixed yet.
- **Mages** come with the Magic mod.
- **Signposts** are a normal sign on a fence until there's a model.
- **Better buildings:** Rhy can design them in the game, and they can replace the stand-ins.

## Still to decide

- **Heritage.** Children learn from masters, but families aren't tracked.
- **Final prices,** after playtesting.
- **How often raids should come** and how hard they should be.
