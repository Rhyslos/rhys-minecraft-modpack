# Rhy's Magic Mod

Add magic you research and discover instead of simply crafting: six types with their own way of playing, shrines, a workshop at home, spells you choose for your tome, alchemy, gems and a new kind of enchanting.

It used to be one half of the Magic and Combat mod, and is now a mod of its own. Runs on [Rhylib](rhylib.md), and works with or without [Rhy's Combat Mod](combat.md). With both, armour lowers your mana but plate resists magic, and fighters can use gems made by mages.

## Design

Magic isn't earned easily. It's researched and discovered. You start by researching the basics, and a shrine ritual then gives you mana and your first type of magic.

You aren't locked to one type, but you can only use one at a time, so it pays to pick one and stick to it. Most types are combat based, but all of them should give some kind of crafting bonus. Each type also gives bonuses in certain areas.

**Magic never changes blocks.** Spells of every type affect creatures, not builds. Anything a spell leaves on the ground sits in the empty space on top of a block, skips spots where something already is, and fades after a while.

### The three paths

- **Alchemy:** its own path, which eventually leads into potion making.
- **Magic research:** lets you discover and practice magic, and requires rituals and similar work.
- **Enchanting:** heavily reworked into a skill you progress, so it's no longer about farming XP, spamming lapis and books, or using villager farms to get specific books.

### Mana

- **Before the shrine:** you have no mana. You build a magical research desk, research items and gather what the ritual needs.
- **After the shrine:** you have a small amount of mana that refills slowly and is used for casting spells. A mage's strength grows with progression.

### Growing stronger

Research is the main goal and the main way a mage progresses. The power of your gear and your magical workshop then enhances you, so tending to the workshop is important too.

### Tiers

Magic has three tiers, like everything else in the mod.

| Tier | Spells you can craft | Workshop radius |
| --- | --- | --- |
| 1. Initiation | Initiation spells | 15 blocks |
| 2. Adept | Adept and Initiation spells | 30 blocks |
| 3. Mastery | All spells | 60 blocks |

You have to craft your spells. From day one you can pick any spell your tier allows, in any order, and spells from lower tiers always stay available.

Each type of magic has its own tier. If you pick up a new type, you start again at Initiation. A tier you've earned is never lost, so if you go back to an earlier type you still have it.

### Progression tree

Each type has a research tree with three branches, and each branch leads to one of its three ultimates.

- **Intertwined branches:** some steps need progress in two branches, so you can't speedrun just one.
- **Free choice of spells:** the tree is for research, and you never need one spell to get another. You pick whichever spells you want among those your tier allows, like in Iron's Spells 'n Spellbooks.
- **See before you craft:** once you've researched a spell, you can see all its effects before you craft it. If several spells use overlapping ingredients, you can tell them apart.

Each research step is a piece of knowledge that opens a small group of spells. This is a starting point for fire:

| Tier | Research step | Needs | Opens |
| --- | --- | --- | --- |
| Initiation | Flame | Shrine | Firebolt, Combustion, Ignite |
| Initiation | Warmth | Shrine | Warmth, Smelting touch |
| Initiation | Embers | Shrine | Burning ground, Extinguish |
| Adept | Explosion | Flame and Embers | Fireball, Backdraft, Heat burst |
| Adept | Fire body | Warmth and Flame | Fireproof, Molten skin, Flame dash |
| Adept | Fire shaping | Embers and Warmth | Ring of fire, Fire wall, Flame wave |
| Mastery | Ultimates | One Adept step fully, and another partly | Meteor, Phoenix or a third |

Fire spray, Healing flames, Lava walker, Smoke screen and Flaming weapons still need a place.

### Unlocking research and spells

Everything is brought back to the magical workshop and studied at the research desk.

#### Researching a step

1. The step starts as a black outline with a hint.
2. You bring home things that fit and study them at the desk. Any 5 of about 8 will do, and each one only counts once.
3. When it's full, you complete the step and its spells appear in your book.

#### Crafting a spell

1. You pick a spell and see what it does.
2. You combine a blank page with two magical items. The book gives a hint, and you work out the items yourself.
3. If it's right, the spell goes on the page and into your tome. Wrong guesses teach you something about the items, like in alchemy.

#### What each tier asks for

| Tier | How you research |
| --- | --- |
| Initiation | Things you can find near home |
| Adept | Things you have to do, like surviving a thunderstorm |
| Mastery | Something rare, like an item from the Nether |

The specific items, tasks and numbers here are only examples. They get locked in when the entire magic system is reviewed.

### Research

Research follows a progression tree, kept in a research book. Thaumcraft is the inspiration, because it did this so well.

1. **Research items** to find out whether they're essential to magic.
2. **Discover clues** by doing things in the world, such as surviving a thunderstorm.
3. **Reveal a spell's outline** in the book, with a hint about what it needs.
4. **Experiment** at the magical research desk with magical items.
5. **Craft the spell** and write it into your tome, as long as your tier allows it.

**The overworld comes first:** every type of magic is fairly easy to start in the overworld, and can be progressed relatively far there. Nether content for fire mages is late game, because the survival side already makes the start much slower.

**The tree:** a shared trunk covers basics like mana, essence and your first tome, then each element gets its own branch. Alchemy and enchanting have branches too. You can look into any element, but going deep in one takes long enough that most people pick a favourite.

| Type | First steps | Mid game | Late game |
| --- | --- | --- | --- |
| Fire | Campfires, charcoal | Lava pools, deserts, smithing | The Nether |
| Water | Rivers, rain | Oceans, ice | Ocean monuments |
| Air | Hilltops, feathers | High peaks, storms | The End |
| Nature | Saplings, crops | Old forests, jungles, bees | Lush caves |
| Curses | Bones, night-time | Graveyards (a small new structure), witches | Deep dark |
| Blood | Your own health, animals | Different mob types | Bosses |

### Shrines

To start a type of magic properly, you infuse a shrine. Air, water and nature need the right place. Fire, curses and blood can be done anywhere, because their rituals take more work instead. All shrines are simple and look the same until they're infused. An item placed inside, like in an item frame, or objects placed around it decide the type. For air, water and nature, the location confirms it.

| Type | Location | Item or ritual | When |
| --- | --- | --- | --- |
| Air | A mountain biome, or above a certain height | A feather and a copper rod. A scripted lightning strike hits the shrine, so it never depends on chance. | Any time |
| Water | Near water or underwater | Kelp | Any time |
| Fire | Anywhere | 4 lit braziers around the shrine, with a torch or maybe flint and steel as the item | Any time |
| Nature | Any living biome, so not deserts, frozen lakes or snowy biomes | A sapling planted next to the shrine. You tend it until it's a full tree, and the shrine fills as it grows. | Any time |
| Curses | Anywhere | A totem made from bones, with an ender pearl as the item. The ritual summons waves of mobs, and killing them fills the shrine. | Night only |
| Blood | Anywhere | An animal sacrificed with a ritual knife. An animal kill charges the knife, and animals killed from the knife drops blood. You place blood around the shrine and place candles on the corners. Then place the knife inside the shrine. The shrine will drain half your health, and after a day you go back to it and get the health back, with magic. | Night only |

1. **Charge:** after the ritual, the shrine gathers magical energy for one day and night until it's full.
2. **Harness:** you bring an empty tome back to the shrine, which infuses it with that type of power.
3. **Repeat:** once someone has harnessed it, the ritual has to be redone and the shrine has to recharge. This keeps people from switching types easily.
4. **Progress:** you return to the shrine for each of the three tiers: Initiation, Adept and Mastery. Each tier needs a rarer item, and fire's last one could be in the Nether.

- A charging shrine glows and can be seen from far away.
- A shrine belongs to whoever did the ritual, so nobody else can harness it first.

### Magical workshop

The workshop is a place you set up, normally your home. It's an area, not a block. Inside it and near it you're at your strongest, with faster mana regeneration and more maximum mana.

- **Starting one:** you place your magical research desk, and the workshop forms in a ring around it.
- **Objects make it stronger:** bookshelves speed up research, and candles raise mana regeneration. Items from your element strengthen your spells, such as braziers and lava for a fire mage or living plants for a nature mage.
- **Variety:** each kind of object only counts up to a limit, so placing endless candles doesn't help.
- **Your tier makes it bigger:** the radius is 15 blocks at Initiation, 30 at Adept and 60 at Mastery.
- **Tending:** candles burn down and need replacing, and plants need watering. If you neglect it the bonuses shrink, but you never lose the size you've earned.
- **Sharing:** friends can share a workshop, and mages of different elements each get the bonuses from their own things.

#### Discovering what works

You aren't told what makes a workshop stronger. You find out by exploring and placing things.

- **Feedback:** when you place something that works, a chat message tells you, like "The magical workshop pulses with mana" when a fire mage places a brazier.
- **Workshop menu:** a discovered object unlocks in the menu and shows how many you've placed out of how many count, such as 1/20 candles.
- **Undiscovered objects:** shown as black outlines without a number, so you can see there's more to find.
- **Repeat objects:** the chat message only shows the first time. After that, a small count above the hotbar is enough.
- **Wrong element:** a hint tells you the object is magical but not for you, like "The flame stirs, but not for you."
- **Personal discoveries:** each player has their own menu and has to place an object themselves to unlock it.

### Magical essence

Every item is either alchemical, magical or nothing. You bring it to the magical research desk to find out which.

### Alchemy

Once you know an item is alchemical, you can use it at the alchemy station. The station has three slots: a liquid as the base, and two ingredients. Gems use the same system at the jewellery station.

- **Discovering:** you can mix any alchemical items together, but you never know what you'll make until you combine them. This is how you find potions.
- **Learning:** once you've made something, you automatically learn the recipe, so you don't have to remember it.
- **Known recipes:** if you combine something you've already learned, the station tells you so and shows a crafting prompt instead of a research prompt.
- **Traits:** each item has a couple of hidden traits, like healing, fire, cold or poison. The result depends on which traits the two ingredients share, so several pairs can make the same thing and you start to see patterns.
- **Failed mixes:** if two items don't match, you get a murky brew and learn one of their traits, so nothing is wasted.
- **Consistent:** recipes are the same in every world, so what you remember stays true.

### Gemstone magic

Alchemy ties gemstones into magic. It makes instant-use gems that work like premade spells. The mana is in the gem, so anyone can use them, not only mages.

| Gem | Used for | What it does |
| --- | --- | --- |
| Shield | Fighting | Summons a shield |
| Negate | Fighting | Negates a spell |
| Freeze | Fighting | Freezes someone |
| Blink | Fighting | Teleports you a few blocks forward |
| Shockwave | Fighting | Knocks everything around you back |
| Decoy | Fighting | Leaves a copy of you behind that mobs attack instead |
| Snare | Fighting | Thrown on the ground, it roots whoever steps there |
| Silence | Fighting | Stops a mage from casting for a few seconds |
| Ember | Fighting | Sets your weapon or next few arrows on fire |
| Heal | Survival | Heals |
| Mana shard | Survival | Quickly recharges your own mana |
| Warmth or cooling | Survival | Protects you from cold or heat for a few minutes |
| Featherfall | Survival | Saves you from one big fall |
| Air bubble | Survival | Lets you breathe underwater for a while |
| Light | Survival | Sticks to a wall and glows for a long time, with no fire needed |

The gem is the container, and what you combine it with decides the spell. A jewellery station in your magical workshop turns amethyst into a mana shard. You then combine a shard, a gem and one more ingredient to make a magical gem, using the same discovery system as alchemy. All of this happens at the jewellery station, while the alchemy station makes liquids.

- **Ingredients:** for example, an ender pearl for Blink, feathers for Featherfall, charcoal and resin for Ember (blaze powder makes a stronger late version), a pufferfish for Air bubble and packed ice for Freeze.
- **Quality:** the type of gem sets how strong the spell is and how long it lasts. Amethyst is common and weak, while emerald and diamond hold more mana.
- **Essence as a hint:** an ender pearl is magical, blaze powder is alchemical and cobblestone is nothing, so you can guess what might work before you try it.

### Mages and knights

Wearing armour and being a knight reduces your mana heavily, so choosing to be a warrior is close to exclusive. In return, armour has innate magic resistance.

### Magic types

There are six types, and more can be added later.

| Type | Abilities so far | Strongest where |
| --- | --- | --- |
| Fire | Immunity to fire and lava, and walking on lava. Custom magic fuel for furnaces that speeds up cooking and smelting. Its crafting side is basically blacksmithing. | The Nether (late game) |
| Water | Water breathing, walking on water, waves, slowing enemies, and summoning rain, which could become a storm that damages or drowns enemies. Also gives drinkable water and waters fields. | Not decided yet |
| Air | Gusts that knock enemies back or pull them together, turning arrows aside, and lightning as its top attack. Higher jumps, slow falling, dashing and later gliding, but no free flight. Wind can power bellows, sawmills and drying racks. Can summon a storm, and together with a water mage's rain it becomes a thunderstorm that empowers both mages. Could help the group by clearing the weather. | High up on mountains and in thunderstorms |
| Nature | Farming bonuses. Perhaps stronger spells or more mana in the forest. | The woods and outdoors |
| Curses | Binding enemies and draining their life over time. | Not decided yet |
| Blood | Casts with mana like other types, but some spells, especially the stronger ones, also cost your own health. Siphoning health from mobs, though not from ones without blood, like skeletons. Necromancy: give up part of your own health to revive a dead player with that amount of health. | Not decided yet |

#### What they're called

Every type has a proper magic name, and some split into two branches with a name each. The rest of this plan still uses the short names.

| Type | Name | Named branches |
| --- | --- | --- |
| Fire | Pyromancy | Not decided yet |
| Water | Has no name of its own | Hydromancy (water) and cryomancy (ice) |
| Air | Has no name of its own | Aeromancy (wind) and electromancy (lightning) |
| Nature | Has no name of its own | Floramancy (plants) and faunamancy (animals) |
| Curses | Hexomancy | Not decided yet |
| Blood | Hemomancy | Not decided yet |

### How each type helps the group survive

| Type | Looks after |
| --- | --- |
| Fire | Smithing and fuel |
| Water | Drinking water, watering crops, and a frozen chest that keeps food fresh |
| Air | Weather, and power for machines |
| Nature | Farming |
| Curses | Storage: the void chest, an ender chest you can open anywhere |
| Blood | Hunting and medicine: tracking animals, more meat and hide from each one, and curing sickness from bad water or food |

### Starter spells

The shrine ritual is what gives you mana, so you can't cast anything before it. Mana bolt is the first spell everyone learns afterwards. Each type then has its own starter spell.

| Type | Spell | What it does |
| --- | --- | --- |
| None | Mana bolt | A bolt of pure damage with no special effect |
| Fire | Firebolt | A quick shot that sets the target alight |
| Water | Waterbolt | Soaks and slows the target, and puts out fires |
| Air | Gust | Little damage, but knocks enemies back |
| Nature | Thorn shot | A thorn that poisons lightly. Hits harder when you're standing on grass. |
| Curses | Hex | Marks an enemy so they slowly lose life and hit weaker |
| Blood | Blood clot | Costs some of your own health. Turns the target's body against them: they seize up, then take a burst of damage that grows the more they move. Skeletons are immune. |

### Nature in detail

Nature mages use the environment. They're a bit of a healer, but not only that, and they're not bad at combat. Nature is one of the weaker types early on and one of the strongest in the late game.

| Ability | Kind | What it does |
| --- | --- | --- |
| Nurture | Non-combat | One simple spell that tends the world and keeps it in harmony, with better harvests and so on. Doing all of it in one spell makes it worth a place in the tome. |
| Animal friend | Non-combat | Animals are friendly and follow you. Could go further and let you tame any animal. |
| Eating restores mana | Passive | Food gives you mana as well as its normal effect |
| Firefly swarm | Combat | Sends a swarm of fireflies at a target mob. It glows so the whole group can see it, and it misses more often. |
| Root | Combat | Roots a target mob in place |
| Thorny ground (maybe) | Combat | Covers a larger area in thorny vines or twigs. Anyone stepping on it is slowed and takes poison damage over time. |
| Targeted heal | Support | Heals a chosen target |

- **Power from living things:** nature spells get stronger the more plants, trees and animals are nearby. This is where the late-game strength comes from, and it makes nature mages weaker in caves and the Nether.
- **Magic seeds:** can be planted to create a small patch of living ground, so a nature mage can bring some nature along.
- **Never changes blocks:** nature magic adds something on top of a block, but never replaces or destroys the block itself. Chests, dragon eggs and builds are always safe.
- **Mastery spell:** Heart of the forest. You plant a glowing heart in the ground, and a living area spreads out from it. Inside, all your spells hit harder, friends heal slowly and vines grab every enemy. The more nature was there already, the bigger it gets.

#### More nature spells

| Spell | Group | What it does |
| --- | --- | --- |
| Bee swarm | Attack | Angry bees chase a target and sting it |
| Spore cloud | Attack | A patch of mushrooms that poisons and confuses enemies |
| Vine whip | Attack | Grabs an enemy and slams it down |
| Leech seed | Attack | Sticks to an enemy, takes its health and gives it to you |
| Bark skin | Defence | Tough as wood for a while, but you burn more easily |
| Thorn armour | Defence | Anyone who hits you gets hurt |
| Camouflage | Defence | Mobs don't notice you while you stand still among plants |
| Healing blossom | Support | A flower that heals everyone standing near it |
| Cleanse | Support | Removes poison, sickness and curses |
| Call of the wild | Animals | Nearby wolves, foxes and bears come and fight for you |
| Tree walk | Movement | Step into one tree and out of another nearby |

Spell names aren't final.

### Curses in detail

Cursed magic is heinous and dangerous to many enemies at once. Instead of one focused hit like a fireball, it does a little damage to a lot of enemies. It leans slightly towards void magic, which ties it to the End.

| Spell | Group | What it does |
| --- | --- | --- |
| Hex | Starter | Marks an enemy so they slowly lose life and hit weaker |
| Slow | Weakening | Slows enemies |
| Plague | Weakening | Jumps to anyone standing close to the target |
| Dread | Weakening | Enemies run away from you for a few seconds |
| Wither field | Weakening | A dark area that slowly drains everyone inside |
| Heavy air | Weakening | Enemies can't jump, sprint or fly |
| Blindness | Weakening | Mobs lose track of you |
| Turn on each other | Punishing | Makes enemies fight each other |
| Mirror | Punishing | The target takes part of the damage it deals |
| Shared pain | Punishing | Links several enemies, so hurting one hurts them all |
| Unhealing | Punishing | The target can't heal |
| Mana drain | Punishing | Drains mana from a target to restore your own |
| Doom | Punishing | A slow countdown, then a super destructive burst. Basically a magic nuke, and maybe the strongest spell in the game. |
| Mana rain | Destruction | A stronger take on Mana bolt. A giant ring in the sky rains down mana needles that damage everything below. |
| Black hole trap | Void | When someone steps on it, a small black hole appears 2 blocks up. It pulls enemies together and damages them until it explodes. The damage isn't crazy high, but pulling it off gives you a good buff. |
| Void step | Void | Teleports you to somewhere you can see, like an enderman. The distance decides the mana cost and the health debuff. |
| Swap | Void | You and a target trade places |
| Phase | Void | Nothing can hit you for a moment, but you can't attack either |
| Disintegrate | Void | While active, hitting a mob with your staff either kills it in one hit without any drops, or deals a set amount of damage. Makes the curse path a hybrid fighter, a bit like Gandalf. |
| Self curse | Void | You become intangible, with a swiftness bonus, so you can run through enemies without being touched. Anything you touch takes damage. You get hunger and poison, but they heal you while it lasts. When it ends, you suffer hunger and maybe slowness for a few seconds. |
| Void pocket | Non-combat | Spawns an ender chest that disappears 10 seconds after you close it. Reopening it restarts the timer. |
| Bounded field | Non-combat | An area that gives you information |

**Similar spells:** Slow leads to Heavy air, and Phase leads to the Self curse. Either the first upgrades into the second, or it's just easier to get and natural to swap out later.

**The price:** powerful curses later on temporarily lock some of your own health, a debuff on yourself like being hit by a wither skeleton.

Spell names aren't final.

### Blood in detail

- **Casting:** uses mana like every other type. Some spells, especially the stronger ones, also cost some of your own health. A spell's health cost can never kill you, and always leaves you with at least half a heart.
- **Low health is power:** the lower your health, the more potent your spells, up to a ceiling.
- **Blood pool:** stolen health goes into extra hearts that fade over time. Your real health can stay low while the pool powers your big spells.
- **Living blood:** animals, villagers, players and spiders can be siphoned normally.
- **Tainted blood:** zombies and other rotting mobs can be siphoned, but it makes you a little sick.
- **No blood:** skeletons, golems and blazes can't be siphoned, though your other spells still hit them.

**Vampirism:** blood magic is mostly about stealing health and dealing damage, so vampirism may describe it better. The more health you drain, the stronger you become for a while.

| Spell | Group | What it does |
| --- | --- | --- |
| Blood clot | Starter | The target seizes up, then takes damage that grows the more they move |
| Drain | Attack | Drains the health of one enemy |
| Paralysis | Attack | Grips the blood in a target's body so they can't move |
| Blood strike | Attack | Teleports you to a mob, and your melee hit deals extra damage |
| Blood wave | Attack | A wave of blood that damages anything in its path |
| Blood blade | Attack | Your staff becomes a sword that heals you on hit |
| Boil | Attack | Burns an enemy from the inside, worse if they're already wounded |
| Leeches | Attack | A swarm that drains several enemies and brings the blood back |
| Blood cage | Control | A barrier that locks mobs inside or outside. Only you can walk through it until it disappears. |
| Thrall | Control | A mob fights for you for a short time |
| Bat form | Movement | Lets you fly for a few seconds |
| Invisibility | Movement | Makes you invisible |
| Sink | Movement | You sink into the ground for a second to dodge an attack |
| Frenzy | Movement | Each kill makes you faster for a few seconds |
| Blood scent | Support | See wounded creatures through walls |
| Transfusion | Support | Gives some of your health to a friend |
| Healing bite | Support | You bite a friend and give up some of your own health to heal them, or to cure them if they're sick. The bite always deals half a heart of damage first, so you can kill a friend who is too weak. |
| Blood pact | Support | Links you with a friend, so your stolen health heals them too |
| Necromancy | Support | Gives up part of your own health to revive a dead player with that amount of health |

Spell names aren't final.

### Fire in detail

Fire is about pure damage, the type you bring when something needs to die quickly.

- **Heat:** the longer you keep casting, the hotter and stronger your fire gets.
- **Flames on the ground:** they burn on top of blocks and fade, and never damage the blocks themselves.

| Spell | Group | What it does |
| --- | --- | --- |
| Firebolt | Starter | A quick shot that sets the target alight |
| Fireball | Attack | An upgraded Firebolt that's slower, heavier and explodes |
| Fire spray | Attack | Opens a small portal that sprays firebolts at the target like a minigun for 3 seconds |
| Combustion | Attack | Sets a targeted enemy on fire directly. Costs more mana than Ignite. |
| Flame wave | Attack | A short cone of fire that pushes groups back |
| Ring of fire | Area | A ring that spreads outwards and sets the ground ablaze for a short time |
| Burning ground | Area | Leaves a patch of fire that enemies avoid or burn in |
| Ignite | Non-combat | Lights fireplaces, torches, furnaces and similar things for 1 mana. It doesn't set blocks on fire, and furnaces still need fuel. |
| Warmth | Survival | Keeps you warm in cold biomes for a while |
| Fireproof | Survival | Immunity to fire and lava |
| Lava walker | Survival | Lets you walk on lava |
| Phoenix | Survival | When you'd die, you burst into flames and get back up. Has a long wait before it works again. |

#### Living off fire

- **Healing flames:** standing in fire heals you. Lava does too, but only while Fireproof is active.
- **Extinguish:** takes the fire from anything that's burning and recharges your mana. Anything you lit yourself gives back less than it cost.

#### More fire spells

| Spell | Group | What it does |
| --- | --- | --- |
| Backdraft | Attack | Pulls in every flame nearby and turns it into one big blast |
| Heat burst | Attack | Releases all your built-up heat at once, then leaves you cold for a moment |
| Meteor | Attack | The mastery spell: a slow, huge hit from the sky that everyone sees coming |
| Fire wall | Area | A line of flames that blocks a path and burns up arrows |
| Smoke screen | Defence | Enemies inside lose sight of you |
| Molten skin | Defence | Anyone who hits you up close catches fire |
| Flame dash | Movement | A quick dash that leaves a burning trail |
| Flaming weapons | Support | Your friends' swords and arrows burn for a while |
| Smelting touch | Support | Melts a few nuggets in your hand, with no furnace needed |

Spell names aren't final.

### Water in detail

Water mages summon water and use what's around them, and hit with it as physical damage. This makes them horrible in the desert, except for summoning water to drink.

| Spell | Group | What it does |
| --- | --- | --- |
| Waterbolt | Starter | Soaks and slows the target, and puts out fires |
| Submerge | Attack | Submerges enemies in water |
| Whirling water | Attack | Summons water in the air that sucks mobs in and twirls them around |
| Wave | Attack | A wave of water that hits enemies |
| Trident strike | Attack | Summons tridents that strike enemies |
| Rainstorm | Attack | Summons rain, which can become a storm that damages or drowns enemies |
| Water mobs | Summon | Water mobs fight for you, such as guardians |
| Water breathing | Movement | Breathe underwater |
| Water walking | Movement | Walk on water |
| Summon water | Survival | Gives drinking water, even in the desert |
| Water the fields | Survival | Waters a whole field of crops |

- **Tsunami:** the mastery spell. Fills an entire area with water that rises up to a set number of blocks. It drowns mobs, crushes and drags them around, and soaks everything. You set how high the water reaches, so allies can go for higher ground. It's magical water, so it never floods chests or washes anything away.
- **Soaked:** most water spells soak their target. Soaked enemies are slower and get cold, take much more damage from air's lightning and less from fire.

#### Ice spells

Ice magic belongs to water.

| Spell | Group | What it does |
| --- | --- | --- |
| Ice shards | Attack | A fan of sharp ice that hits several enemies |
| Deep freeze | Attack | Freezes a soaked target solid, and the next hit shatters it for big damage |
| Blizzard | Attack | Turns your rainstorm into freezing snow |
| Ice wall | Defence | Blocks a path for a while |
| Frost ground | Defence | Enemies slip and slide around |
| Frost armour | Defence | Slows anyone who hits you up close |
| Ice bridge | Movement | Freezes a path for your group across water, then melts |
| Cold storage | Survival | Ice that slows down rotting food in a chest |

Spell names aren't final.

### Air in detail

Air is about positioning: throwing enemies around, staying out of reach and never standing still. It's also the best type to combine with everything else, because wind spreads other magical effects. If something is burning, for example, air can push the fire so it spreads to more places.

| Spell | Group | What it does |
| --- | --- | --- |
| Gust | Starter | Little damage, but knocks enemies back |
| Pull | Control | Pulls enemies together |
| Deflect | Defence | Turns arrows aside |
| Lightning | Attack | Air's top attack. Hits soaked enemies much harder. |
| Storm | Attack | Summons a storm. With a water mage's rain it becomes a thunderstorm that empowers both. |
| High jump | Movement | Lets you jump higher |
| Slow falling | Movement | You fall slowly |
| Dash | Movement | A quick dash |
| Glide | Movement | Lets you glide, but not fly freely |
| Clear weather | Survival | Clears bad weather |
| Wind power | Survival | Powers bellows, sawmills and drying racks |

#### More air spells

| Spell | Group | What it does |
| --- | --- | --- |
| Air slash | Attack | A fast, sharp cut of wind |
| Chain lightning | Attack | Jumps between enemies, further if they're soaked |
| Thunderclap | Attack | Stuns everyone close to you |
| Vacuum | Attack | Takes the air away, so the target can't cast and slowly suffocates |
| Updraft | Control | Throws enemies into the air, and the fall does the rest |
| Wind wall | Control | Blocks arrows and pushes back anyone who tries to get through |
| Tornado | Control | The mastery spell. Moves across the ground, picking up enemies and any magic it touches, so a ring of fire makes a fire tornado and Blizzard makes an ice storm. |
| Tailwind | Support | Everyone nearby moves faster |
| Swift shot | Support | Your friends' arrows fly further and hit harder |
| Safe landing | Support | No fall damage for the whole group |
| Listening wind | Support | Lets you hear where mobs are behind walls |

#### How wind spreads other magic

| Type | What wind does with it |
| --- | --- |
| Fire | Pushes flames along the ground, over the tops of more blocks |
| Water | Spreads Soaked and Blizzard over a wider area |
| Nature | Carries poison from thorny ground, and spreads healing |
| Curses | Makes Plague jump further |
| Blood | Sends Leeches out to more enemies |

Spell names aren't final.

### Gear

Tomes and staffs are used together, not one or the other. Both also boost your mana.

- **Tomes:** there is one tome per element, and it holds a select number of spells or inscriptions. Each type should have around 20 spells, which is a ballpark and not a hard limit. A tome holds 3 spells at Initiation, 6 at Adept and 9 at Mastery. The 9th slot is for an ultimate, and you can only carry one. Every type has 3 ultimates to choose from. It goes in its own tome slot, so you can never use several from your inventory at once.
- **Infusing a tome:** you infuse an empty tome by harnessing a shrine, which decides its element. Switching types means a new tome and a new ritual.
- **Staffs:** let you cast the tome's spells faster or stronger, depending on the staff, instead of using your hands.
- **Robes:** cloth armour that suits mages best, with bonuses such as mana recovery.
- **Elemental gear:** robes and staffs strengthen a specific element, which is one more reason to stick to one type.

### Enchanting

Enchanting is one system that everyone can use, fighters and mages alike. You get better at it by learning and progressing, not by spamming books and lapis. Unlocking an enchantment is a lot of work, but the reward is that you can craft it reliably from then on. Enchantments come in tiers.

- **Discovering:** uses three slots like alchemy, with a blank book as the base and two magical items. You find magical notes in the world and decipher them. A note tells you one of the two items, and you work out the other yourself. Higher tiers need rarer notes.
- **Crafting:** once you've unlocked an enchantment, you use mana from the workshop to infuse books with it.

### Stations

Magic gets its own full set of stations, kept separate from the survival ones.

Most of them are shared by every magic type, with maybe one special station per type. The two sides meet through items: a fire mage makes fuel at a magic station, and anyone can burn it in a normal furnace.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | No cold, heat or thirst, so spells about them are hidden: Warmth, Summon water, and the Warmth or cooling gem. Resin and candles use normal Minecraft items. |
| Farming and cooking | Nurture and Water the fields help normal crops. Cold storage has nothing to slow down. |
| Blacksmithing | Staffs and tomes use normal gold. Smelting touch melts raw ore. |
| Villagers | No mage villagers to trade with. Magical notes are found as normal loot. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | Buildings | What to make |
| --- | --- | --- | --- | --- | --- |
| Magic stations | 9 | 9 | 3 | 0 | Models: research desk, alchemy station, jewellery station |
| Shrine | 8 | 3 | 1 | 0 | Plain shrine and 6 infused versions. Model: shrine |
| Ritual items | 6 | 5 | 2 | 0 | Ritual knife plain and charged, blood. Models: brazier, bone totem |
| Research book and menus | 4 | 4 | 0 | 0 | Book icon, research tree, workshop menu, spell crafting |
| Mana, Mana bolt and shared gear | 4 | 4 | 2 | 0 | Mana bar, Mana bolt, empty tome. Shared models: tome, robe |
| Gemstone magic | 17 | 17 | 1 | 0 | 15 gems, trap and light effects. Model: shield bubble |
| Enchanting and alchemy | 6 | 4 | 0 | 0 | 3 notes, blank page, spell page, murky brew |
| Fuel and frozen chest | 2 | 2 | 0 | 0 | Fire mage fuel, frozen chest |
| Fire | 36 | 36 | 3 | 0 | 23 icons, 5 effects, tome, staff, robes. Models: staff, meteor, fire portal |
| Water | 34 | 27 | 4 | 0 | 20 icons, 6 effects, tome, staff, robes. Models: staff, water orb, ice wall, ice shard |
| Air | 34 | 27 | 2 | 0 | 22 icons, 4 effects, tome, staff, robes. Models: staff, tornado |
| Nature | 34 | 27 | 5 | 0 | 20 icons, 6 effects, tome, staff, robes. Models: staff, vines, thorny ground, blossom, forest heart |
| Curses | 35 | 28 | 3 | 1 | 22 icons, 5 effects, tome, staff, robes. Models: staff, black hole, mana ring. Building: graveyard |
| Blood | 31 | 24 | 3 | 0 | 19 icons, 4 effects, tome, staff, robes. Models: staff, blood cage, blood blade |
| **Total** | **260** | **217** | **29** | **1** |  |

Tomes and robes are drawn once, under Fire, and recoloured for the other types.

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Research desk | Lectern |
| Alchemy station | Brewing stand |
| Jewellery station | Smithing table |
| Shrine | Lodestone, with the item floating above |
| Brazier | Campfire |
| Bone totem | Bone block with a skull on top |
| Tome | Normal book |
| Robes | Leather armour shape |
| Shield bubble | Slime block |
| All 6 staffs | Blaze rod, scaled up |
| Meteor | Magma block |
| Fire portal | Nether portal |
| Water orb | Blue stained glass |
| Ice wall | Packed ice |
| Ice shard | Arrow |
| Tornado | Wind charge particles |
| Vines and thorny ground | Vines and carpet |
| Healing blossom | Azalea |
| Forest heart | Sea lantern |
| Black hole | Black concrete |
| Mana ring | Ring of particles |
| Blood cage | Iron bars |
| Blood blade | Normal sword |

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. Research desk, item essence and the research book
2. Shrine, with fire as the first type
3. Mana, tome, Mana bolt and Firebolt
4. The workshop area and its menu
5. The other five types, with only their starter spells
6. Playtest: do all six feel different?
7. Alchemy station and traits, then the jewellery station and gems
8. Staffs and robes
9. More spells in small rounds, about 4 per type at a time
10. Enchanting
11. Adept and Mastery tiers, and the ultimates

## Still to decide

- **Three ultimates per type.** Each branch leads to one, but most types only have one so far. Fire has Meteor and Phoenix, Water has Tsunami, Air has Tornado and Nature has Heart of the forest. For Curses, Doom is the obvious one, and Blood has none picked.
- **Names for the rest of the branches.** Every research tree has three branches, but Water, Air and Nature only have two names each. Fire, Curses and Blood have none. Ideas so far: solmancy (sun and rebirth) for Fire, voidmancy for Curses and necromancy for Blood.
- **The research trees** for the other five types, and the five fire spells without a place.
- **Which tier each spell belongs to,** and what you need to craft it.
- **Two descriptions of research.** The Research section and the Unlocking section overlap. They agree on the main idea, but should become one list of steps.
- **Mana for enchanting.** Everyone can enchant, using mana from the workshop. Can a fighter who never did a shrine ritual have a workshop, and where does its mana come from?
- **Late game for Air and Curses.** The table gives the End to Air, but Curses are the type tied to the End.
- **Food in the frozen chest.** One place says it keeps food fresh, and Cold storage says it only slows rotting.
- **Where Water, Curses and Blood are strongest** isn't decided.
- **Vanilla enchanting:** the normal table, books and villager books have to be switched off or replaced. XP is gone, since its bar is now stamina.
- **The graveyard** is a small new structure that only this mod uses.
