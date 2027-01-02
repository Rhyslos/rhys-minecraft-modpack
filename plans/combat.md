# Rhy's Combat Mod

Make fighting without magic as deep as fighting with it: more weapon types, parrying and dodging, stamina, abilities you unlock through practice, better archery and smarter enemies.

It used to be one half of the Magic and Combat mod, and is now a mod of its own. Runs on [Rhylib](rhylib.md), and works with or without [Rhy's Magic Mod](magic.md).

## Design

- **Combat:** gets a slight rework.
- **Sword and shield, bows and arrows:** both are enhanced so they hold up next to magic.
- **Enemies:** get improved AI.

### Armour

The armour is built, and ready for playtesting. Rhy has signed off on the shapes in a mockup, and the game uses exactly those.

- **Pieces:** pauldrons, breastplate and gauntlets, and cuisses and greaves, are strapped together on the armour stand and worn as one item. Metals and shapes can be mixed, and some pieces can be left out by sneaking. Something for the body or the thighs always has to be there. You wear one helmet and one pair of boots.
- **Sizes:** helmet, gauntlets and leg pieces are close to the size of the body. Breastplate, pauldrons and boots stick out a little. The outer layer of the skin is hidden where there's armour.
- **Shapes are only looks.** You pick one at the anvil. The basic one can always be made. The others are on **patterns**, which are made through the skill tree and never used up. Studying one teaches you its shapes, and then you can give it to a friend. Leather pieces are crafted together with the pattern instead.
- **Settings:** the armour we have today stays as a setting, and it's what you get without this mod.
- **Metal armour first.** Leather and fur clothes come later. Armour trims don't fit the new shapes.

| Kind | Good against | Made from |
| --- | --- | --- |
| Plate | Arrows and magic | Hammered at the anvil |
| Chainmail | Close combat | Rivets forged at the anvil, and then crafted into mail |
| Medium | Less than the others, but you move freely | Leather with any metal. Dark silver is the best. |

- **Lining:** plate and chainmail can be lined with sheepskin or fur, and then it shows as leather and fur. The stats are the same as now. Medium armour is leather, so it's already warm. Chainmail under plate is left out, because it's too strong.
- **Medium armour and arrows:** each piece gives your quiver room for 4 more arrows, so 16 with a full set.
- **Ranger:** one-shouldered, lamellar or hardened leather. Only ranger armour has the hood, which lies down behind the neck and follows the colour of the cape. The brigandine is medium armour too, but isn't the ranger's.
- **Cape:** goes on any armour for the chest and can be dyed. It's added in a crafting grid, and comes off again the same way. The backpack lies on top of it.
- **Grand Master set:** a calm look with a few gold edges. Its pattern comes from a really hard quest, which is designed later, or from a Grand Master blacksmith for 2000 coins. It has every piece of the set, and works for any metal.
- **Best for knights:** mithril, sinanite and netherite. Black steel is the one against explosions.

Numbers Claude picked, to be tested. They can be changed in the settings:

| What | How much |
| --- | --- |
| A full set of plate | Arrows and magic hurt 20% less. 1.5% slower for each piece. |
| A full set of chainmail | Close combat hurts 20% less. 1% slower for each piece. |
| Medium armour | Protects about a fifth less than plate of the same metal. Not slower at all. |
| One ingot | 12 rivets or 4 small plates |

- **Mail:** 4 rivets make a piece of mail, which is crafted in the same shapes as normal armour.
- **Patterns:** soldier's, northern, knight's, heavy knight's and Grand Master's for metal. One-shouldered, lamellar and hardened leather for leather.

| Piece | Shapes |
| --- | --- |
| Helmet | Nasal helm, kettle hat, barbute, great helm, sallet, bascinet, mail coif, spectacle helm, ranger's hood, Grand Master |
| Breastplate | Plain, ridged, round belly, mail shirt, brigandine, scale, one-shouldered, lamellar, hardened leather, Grand Master |
| Pauldrons | Round, layered, great, spiked, mail sleeves, archer's caps, scale, one shoulder, lamellar, hardened leather, Grand Master |
| Gauntlets | Plain, hourglass, layered, mail gloves, bracers, clawed, hardened leather, Grand Master |
| Cuisses | Plain, winged knees, mail leggings, leather and plates, scale, hardened leather, Grand Master |
| Greaves | Plain, ridged, splinted, mail stockings, leather wraps, scale, hardened leather, Grand Master |
| Boots | Round, pointed, layered, soft boots, spurred, Grand Master |

### Silver, dark silver and black steel

Rhycorium burns and explodes, so it's only fuel and explosives, and not armour. It looks like it always has. These three are built, in the Blacksmithing mod.

| Metal | Where it comes from | Used for | What's special |
| --- | --- | --- | --- |
| Silver | A new ore. The block is made, and the world generation places it (see [terrain](terrain.md)). Needs an iron or bronze pickaxe. | Swords, tools, arrowheads and all kinds of armour | Swords, tools and arrows hurt the undead 50% more. Mines slightly faster than iron, but lasts a bit shorter. |
| Dark silver | 3 silver and 1 Rhycorium make 3 | Only medium armour, where it's the best there is | Dark grey, without any glow |
| Black steel | 3 steel and 1 obsidian make 3 | Swords and armour, no tools | Explosions hurt 60% less with a full set, and each piece gives its share. Otherwise only a smidge better than steel. Black, without any glow. |

- **Mixing:** both are made in a brick forge with bellows, like steel.
- **Silver arrows:** one ingot is 8 arrowheads. Put one on an arrow at a crafting table.
- **Protection on the armour stand:** look at a stand, and you see how much each piece protects and how much it slows you down, and the total. Hold another piece to see what it would add.

### Melee weapons and shields

| Weapon | Best at | Weak at |
| --- | --- | --- |
| Sword and shield | Staying alive, holding a line | Lower damage |
| Two-handed sword | A versatile fighting style of its own, not slow and heavy | No shield |
| Dual swords | Fast hits and pressure | Little protection |
| One sword or dagger | Cheap, and a hand free for a torch | Little protection |
| Spear | Keeping enemies at a distance, and good on horseback | Bad when they get close |
| Battle axe | Breaking shields and armour | Slow to recover after a miss |
| Daggers | Very quick, and made for dodging in and out | Low damage, tiny reach |

**Parrying and blocking:** you can parry and block with swords as well as shields. Blocking at the last moment throws the enemy off balance, open for a stronger hit. A shield makes it more forgiving.

### How fighting feels

Animations are made one move at a time, and Rhy signs off on each before the next. He has signed off on all the moves of the two-handed sword. He has also signed off on the battle axe, which has the same moves, but slower and heavier. The spear moves in long flowing arcs, inspired by the Nobushi in For Honor: a low stance with the point down, two sweeps that run into each other, a deep lunge, a whole turn for the heavy hit, and a dodge where you lean far back. He has signed off on those too, and on the sword and shield (slash, slash, and a punch with the rim of the shield that knocks them off balance) and the daggers. He has also signed off on dual swords and the punch with one sword. Throwing the spear is built and waits for his word. There are no items for two at once. A dagger in each hand gives the dagger moves, and a sword in each hand gives the dual sword moves. One sword or dagger alone has the moves of the sword and shield, with a punch of the fist as the third hit. In the left hand, with the right one free, everything is mirrored. The dagger moves: two quick slashes and a cross with both, a leap with both points for the heavy hit, and a low dash right after a dodge. There is no sneak attack, because there will be no stealth.

Built for the two-handed sword, the battle axe, the spear, daggers, and every normal sword with or without a shield: everything in this part, and stamina. Blades go through grass, flowers and leaves, and every weapon hits enemies behind grass. Other weapons use Minecraft's own fighting until it's their turn, but everyone can dodge.

Fighting should be hard. You win by timing and by reading the enemy, not by clicking fast.

- **Swings have weight.** They start, hit and recover, like the smithing hammer.
- **You step into your attacks.** The swing itself carries you a little forward, towards where you aim, and you can't walk around freely until it's done. That way nobody can swing while backing away or circling to avoid getting hit. Games that do this well: Epic Fight, The Witcher and Assassin's Creed. One cut is almost one block. It doesn't turn you towards enemies, you aim yourself. And it can carry you off a cliff, so look where you swing.
- **Combos and heavy hits:** clicking in rhythm gives a combo, and holding the button gives a heavy hit.
- **Each weapon reaches differently.** Daggers hit one enemy, can dodge out of their own attacks and dash back in, and the spear hits in a line.
- **Two-handed sword:** versatile, with wide cuts, thrusts, parries and quick changes between them. Think of Aragorn, and the Warden in For Honor.
- **Up and down:** aiming high or low turns any attack into a stab with longer reach, so flying enemies and things below you can be hit.

| Move | Stamina |
| --- | --- |
| Attacking | Costs some |
| Heavy hit | Costs more |
| Blocking a hit | Costs some |
| Parrying | Free |
| Dodging | Free, but costs stamina if you spam it |

- **Dodging** is a quick step back or to the side, the same for everyone. With three of the four armour pieces medium, you can chain three of them for free. Plate and chainmail both count as heavy.
- **Out of stamina:** you lose the moves until it's back. You can still do a weak, slow swing. You don't walk slower.
- **Mages can't dodge.** They get spells to move around with instead. Whatever is in the tag `rhys_combat:no_dodging` stops you from dodging while you hold it, and the Magic mod puts its staffs and tomes there.
- **Parrying** is only about timing, not about which side the attack comes from. A perfect parry throws the enemy off balance, open for a stronger hit.
- **Heavy hits can't be parried,** only dodged. They give a clear warning, like a glint on the weapon.

**Two kinds of fighter:** knights in heavy armour stand their ground, and medium armour is for agile fighters. The spear and the two-handed sword suit both, so medium armour isn't only for archers.

### Enemies

- **Skeletons** spawn with weapons, either melee weapons or bows. They use the same attacks and animations as players, so you can read them, parry them and dodge them. There are types, like sword and shield, spear, two-handed sword and bow, so you learn to recognise them.
- **What they drop:** you see what a skeleton carries, and that's what it might drop. Every type has its own weapons and its own chance, which can be changed in the settings.

| Type | Carries | Chance to drop it |
| --- | --- | --- |
| Skeleton | Crude or hunting bow. 6 of 10 fight up close with copper, bronze or iron: as many with a two-handed sword, a battle axe, a spear, two daggers, and a sword and shield | 8% |
| Stray | Hunting bow or longbow | 6% |
| Bogged | Crude bow | 12% |
| Wither skeleton | Half have a two-handed sword, a battle axe, a spear or daggers of black steel | 4% |

- **With daggers** they slash, jump back, and dash in again a little later. You always see the jump first, and they pause after the dash.
- **Strays and bogged** only have bows, because their arrows slow or poison you.
- **Zombies** are simpler. One is easy, and a swarm is dangerous. Built: the one that sees you calls the others, they spread out around you, they are faster the more they are, they all hurt you at the same time, and two or more close to you slow you down.
- **Everyone attacks at once.** They don't wait for their turn, so where you stand matters.

#### Shield types

| Shield | What it's like |
| --- | --- |
| Round Viking shield | Light and quick, best for parrying |
| Kite shield | A bit of everything, and works on horseback |
| Tower shield (big and square) | Extra protection that covers almost all of you, even from arrows, but you move slowly |

All three are built. The round one doesn't cover your sides, the kite shield costs half the stamina on a horse, and the tower shield lets only a quarter of a heavy hit through. Skeletons with a sword and shield carry one of the three. Minecraft's own shield still works, and is like the kite shield.

### Stamina

XP orbs are removed, so mobs and ores no longer drop them. Normal enchanting costs only lapis, unless the Magic mod replaces it.

Built: no orbs and no levels from anything, the stamina bar is always there, and enchanting only takes lapis. Mending used XP, so it's removed from loot, trades and the creative menu. It can be turned off in the settings.

XP is no longer a useful mechanic, since crafting works so differently. The XP bar becomes a stamina bar instead. Enchanting no longer uses XP, and gear is repaired by blacksmiths.

### Weapon proficiency

Practising with a weapon type gives you proficiency in it and unlocks abilities. This gives melee fighters their own path, so they're a viable choice next to magic. Archery works the same way.

- **Shield:** shield bash and shield charge
- **Two-handed sword and battle axe:** heavy strike
- **Choosing abilities:** fighters have a limited number of ability slots, so they have to choose, like mages do with their tome.
- **Getting better:** you improve by fighting real enemies, and tougher ones teach you more.

| Tier | What it gives |
| --- | --- |
| Novice | The basics, like blocking and a simple strike |
| Adept | Abilities like shield bash and heavy strike |
| Master | One signature move per weapon |

### Bow making and fletching

Bows, arrows and quivers belong to this mod, but are made at the woodworking bench and fletching table, and learned in the woodworking tree.

The best bow depends on how you fight. The recurve bow is for shorter range and mounts, and the warbow is the sniper bow.

| Bow | Tier | Made from | How it feels |
| --- | --- | --- | --- |
| Crude bow | Early | Stick and twine | Weak, short range, breaks quickly |
| Hunting bow | Early to mid | Proper planks, sinew string, pigskin grip | Dependable everyday bow |
| Longbow | Mid | Yew planks, sinew string, pigskin grip | Slower to draw than the hunting bow, longer range, hits harder |
| Recurve bow | Top | Advanced woodworking, layers of yew and sinew, silk string, pigskin grip | Quick to draw, shorter range, good on the move |
| Warbow | Top | Advanced woodworking, yew logs and planks, silk string, pigskin grip | Draws a little slower than the longbow, shoots really far, deals hefty damage. Slows you to a crawl while drawn. |

- **On horseback:** the recurve bow works best. The crude and hunting bows can be used too, but with worse aim. The longbow and warbow can't be used while riding.
- **Warbow look:** a stronger-looking longbow, preferably based on a real medieval design, such as the English yew warbow with its two-tone wood and horn tips.
- **Twine:** made from grass. Weak, but available on day one.
- **Sinew string:** sinew drops from larger animals such as cows and goats. You dry it on the pelt rack, then twist it.
- **Silk string:** twisted from normal spider string. The strongest of the three.
- **Grip:** steadies your aim, so a full draw doesn't start to shake as quickly.
- **Yew:** the longbow, the recurve bow and the warbow are made of yew from the Terrain mod. Without that mod they take any wood.
- **Arrows:** go from sharpened sticks to flint tips to metal tips. Feathers make them fly straighter. The better arrows are made at the fletching table.

#### Arrow making and quiver

Getting arrows should be reliable instead of grindy, and arrows should be better than in normal Minecraft. They're built from three parts:

- **Shafts:** their own item. A woodworking station gives 3 shafts per stick.
- **Fletching:** feathers, attached with twine and a bit of resin. Parchment, made from thin pig leather or sheepskin, is the backup.
- **Arrowheads:** their own items, and different arrowheads do different things.

Arrows come in three categories:

| Category | Arrows |
| --- | --- |
| Basic | Flint arrow |
| Hunting | Hunting arrow |
| Fighting | Bodkin arrow, fire arrow, explosive arrow (already made, in the Blacksmithing mod) |

The hunting arrow does extra damage to animals, which also drop better pelts. It's poor against armour, so bodkins are still the choice for fighting.

A crafted quiver holds your arrows.

- The quiver has its own slot, and you press a key to switch arrow type.
- A small quiver is made from rabbit pelts, and a big one from thick leather.
- Most arrows can be picked up again, including ones that hit a mob.
- One feather fletches 4 arrows, and one iron nugget makes 2 arrowheads. With the Blacksmithing mod, one ingot makes 16 at the anvil.

Built so far: all five bows, the flint, hunting, bodkin and fire arrows, both quivers and the fletching table. The flint arrow is Minecraft's own arrow with a new name, and the hunting bow takes the place of its bow. The crossbows and the flint, hunting, bodkin and fire bolts are built too. Bolts don't fit bows, and arrows don't fit crossbows, but a quiver holds both. Minecraft's own crossbow can't be made any more, but pillagers still carry it. With the grappling hook in the left hand, any bow or crossbow shoots it, and then it gets stuck in any wall.

#### Crossbows

Crossbows get the same crafting treatment as bows. Their bolts use wood or leather for fletching.

A bow rewards skill and shoots often. A crossbow stays loaded, is easy to aim and hits hard, but reloads slowly.

| Crossbow | Tier | Made from | Role |
| --- | --- | --- | --- |
| Light crossbow | Mid | Proper planks, sinew string, iron trigger | Solid all-rounder that's easy to use |
| Hand crossbow | Mid | Same as the light crossbow, but smaller | One-handed, so you can also hold a shield or torch. Weaker, but works on horseback. |
| Heavy crossbow | Top | Advanced woodworking, metal bow arms, silk string, iron trigger | Punches through armour, very slow to reload, and can't be reloaded while moving |

- **Crude version:** there isn't one. The iron trigger means you need some smithing first.
- **Bolts:** made like arrows, with a shorter shaft and the same arrowheads.
- **Warbow or heavy crossbow:** the warbow wins at long range, and the heavy crossbow wins up close against heavy armour.

## With and without the other mods

Every mod has to work on its own. This is what changes when another mod is missing.

| Missing mod | What happens |
| --- | --- |
| Survival | Bow strings and grips are made from normal string and leather. Quivers use normal leather and rabbit hide. |
| Farming and cooking | Nothing changes. |
| Blacksmithing | Weapons are made from normal Minecraft metals at normal stations. Bronze, steel and mithril versions are hidden. Anvils repair gear with materials only, without XP. |
| Magic | Normal enchanting stays, for lapis only. Armour doesn't touch your mana, because there is none. |
| Villagers | No guards or archers. Smarter enemies still work. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| Two-handed sword | 6 | 1 | 1 | 6 metals. 1 shared model |
| Battle axe | 6 | 1 | 1 | 6 metals. 1 shared model |
| Daggers | 6 | 1 | 1 | 6 metals. 1 shared model |
| Spears | 6 | 1 | 1 | 6 metals. 1 shared model |
| 3 shields | 3 | 3 | 3 | Models: round, kite, big square |
| 5 bows | 20 | 20 | 0 | Each: resting and 3 draw stages |
| 3 crossbows | 15 | 15 | 0 | Each: resting, 3 draw stages and loaded |
| Bow parts | 4 | 4 | 0 | Sinew, sinew string, silk string, grip |
| Arrows | 15 | 9 | 0 | Shaft, 2 fletchings, 4 heads, and 4 arrows as icon and in flight |
| Bolts | 10 | 3 | 0 | Shaft, fletching, and 4 bolts as icon and in flight |
| 2 quivers | 4 | 4 | 1 | Icons and worn textures. 1 shared model |
| Stamina and ability icons | 4 | 4 | 0 | Stamina bar and the 3 abilities named so far |
| **Total** | **99** | **66** | **8** |  |

### Stand-ins until the 3D models are ready

Existing Minecraft shapes with a placeholder texture. Rhy makes the real models.

| Needs a model | Stand-in |
| --- | --- |
| Two-handed sword | Normal sword, scaled up |
| Battle axe | Normal axe, scaled up |
| Spear | Trident |
| Round, kite and big square shield | The normal shield, 3 textures and sizes |
| Quiver | Icon only, not shown on the player |

## Suggested build order

A proposal from Claude. Each step should be playable before the next one starts.

1. ~~Armour: shapes, chainmail, medium armour, lining and capes~~ Done, except the Grand Master quest
2. ~~New bows and the three-part arrows~~ (done)
3. ~~Quiver and switching arrows, with the bonus from medium armour~~ (done)
4. ~~Stamina, dodging, blocking and parrying with normal swords~~ (built, waiting for playtesting)
5. ~~Two-handed sword, battle axe and spear~~ (built, waiting for playtesting)
6. ~~Daggers and dual swords~~ (built, waiting for playtesting)
7. ~~The three shields~~ (built, waiting for playtesting)
8. Weapon proficiency and the first abilities
9. ~~Crossbows and bolts~~ (built, waiting for playtesting)
10. ~~Smarter skeletons and zombies, the shot grappling hook, and no XP~~ (built, waiting for playtesting)

## Still to decide

- **Other enemies** than skeletons and zombies come later.
- **Abilities:** only shield bash, shield charge and heavy strike are named. Each weapon needs a few, plus a signature move.
- **Ability slots:** how many does a fighter get at each tier?
- **Animations:** dual wielding, parrying, dodging and abilities need around 10 player animations. Who makes them?
- **Metals (decided):** every weapon comes in copper, bronze, iron, silver, steel, black steel, mithril, sinanite and netherite. Gold and diamonds are for the Magic mod, and dark silver is only for armour. Each weapon has its own part to forge: a long blade, a battle axe head, a spearhead or a dagger blade.
