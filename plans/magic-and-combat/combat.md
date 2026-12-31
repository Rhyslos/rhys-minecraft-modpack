# Combat

Make fighting without magic as deep as fighting with it: more weapon types, parrying and dodging, stamina, abilities you unlock through practice, better archery and smarter enemies.

Part of [Rhy's Magic and Combat Mod](README.md), together with [Magic](magic.md). Runs on [Rhylib](../rhylib.md).

## Design

- **Combat:** gets a slight rework.
- **Sword and shield, bows and arrows:** both are enhanced so they hold up next to magic.
- **Enemies:** get improved AI.

### Melee weapons and shields

| Weapon | Best at | Weak at |
| --- | --- | --- |
| Sword and shield | Staying alive, holding a line | Lower damage |
| Two-handed sword | A versatile fighting style of its own, not slow and heavy | No shield |
| Dual swords | Fast hits and pressure | Little protection |
| Spear | Keeping enemies at a distance, and good on horseback | Bad when they get close |
| Battle axe | Breaking shields and armour | Slow to recover after a miss |
| Daggers | Sneak attacks and hits from behind | Tiny reach |

**Parrying and blocking:** you can parry and block with swords as well as shields. Blocking at the last moment throws the enemy off balance, open for a stronger hit. A shield makes it more forgiving.

#### Shield types (maybe)

| Shield | What it's like |
| --- | --- |
| Round Viking shield | Light and quick, best for parrying |
| Kite shield | A bit of everything, and works on horseback |
| Big square shield | Extra protection that covers almost all of you, even from arrows, but you move slowly |

### Stamina

XP is no longer a useful mechanic, since crafting works so differently. The XP bar becomes a stamina bar instead. Enchanting no longer uses XP, and gear is repaired by blacksmiths.

### Weapon proficiency

Practising with a weapon type gives you proficiency in it and unlocks abilities. This gives melee fighters their own path, so they're a viable choice next to magic. Archery works the same way.

- **Shield:** shield bash and shield charge
- **Two-handed sword and battle axe:** heavy strike
- **Dodging:** fighters can dodge.
- **Choosing abilities:** fighters have a limited number of ability slots, so they have to choose, like mages do with their tome.
- **Getting better:** you improve by fighting real enemies, and tougher ones teach you more.

| Tier | What it gives |
| --- | --- |
| Novice | The basics, like blocking and a simple strike |
| Adept | Abilities like shield bash and heavy strike |
| Master | One signature move per weapon |

### Bow making and fletching

The best bow depends on how you fight. The recurve bow is for shorter range and mounts, and the warbow is the sniper bow.

| Bow | Tier | Made from | How it feels |
| --- | --- | --- | --- |
| Crude bow | Early | Stick and twine | Weak, short range, breaks quickly |
| Hunting bow | Early to mid | Proper planks, sinew string, pigskin grip | Dependable everyday bow |
| Longbow | Mid | Proper planks, sinew string, pigskin grip | Slower to draw than the hunting bow, longer range, hits harder |
| Recurve bow | Top | Advanced woodworking, layers of wood and sinew, silk string, pigskin grip | Quick to draw, shorter range, good on the move |
| Warbow | Top | Advanced woodworking, silk string, pigskin grip | Draws a little slower than the longbow, shoots really far, deals hefty damage. Slows you to a crawl while drawn. |

- **On horseback:** the recurve bow works best. The crude and hunting bows can be used too, but with worse aim. The longbow and warbow can't be used while riding.
- **Warbow look:** a stronger-looking longbow, preferably based on a real medieval design, such as the English yew warbow with its two-tone wood and horn tips.
- **Twine:** made from grass. Weak, but available on day one.
- **Sinew string:** sinew drops from larger animals such as cows and goats. You dry it on the pelt rack, then twist it.
- **Silk string:** twisted from normal spider string. The strongest of the three.
- **Grip:** steadies your aim, so a full draw doesn't start to shake as quickly.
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
- One feather fletches 4 arrows, and one iron nugget makes 2 arrowheads.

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
| Villagers | No guards or archers. Smarter enemies still work. |

## Assets

Estimates for Minecraft 1.21.1, without sounds. Claude makes placeholder textures for all of these, and Rhy replaces them over time.

| Part | Textures | Drawn from scratch | 3D models | What to make |
| --- | --- | --- | --- | --- |
| Two-handed sword | 6 | 1 | 1 | 6 metals. 1 shared model |
| Battle axe | 6 | 1 | 1 | 6 metals. 1 shared model |
| Daggers | 6 | 1 | 0 | 6 metals |
| Spears | 6 | 1 | 1 | 6 metals. 1 shared model |
| 3 shields | 3 | 3 | 3 | Models: round, kite, big square |
| 5 bows | 20 | 20 | 0 | Each: resting and 3 draw stages |
| 3 crossbows | 15 | 15 | 0 | Each: resting, 3 draw stages and loaded |
| Bow parts | 4 | 4 | 0 | Sinew, sinew string, silk string, grip |
| Arrows | 15 | 9 | 0 | Shaft, 2 fletchings, 4 heads, and 4 arrows as icon and in flight |
| Bolts | 10 | 3 | 0 | Shaft, fletching, and 4 bolts as icon and in flight |
| 2 quivers | 4 | 4 | 1 | Icons and worn textures. 1 shared model |
| Stamina and ability icons | 4 | 4 | 0 | Stamina bar and the 3 abilities named so far |
| **Total** | **99** | **66** | **7** |  |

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

1. Stamina, dodging, blocking and parrying with normal swords
2. Two-handed sword, battle axe and spear
3. Dual wielding and daggers
4. The three shields
5. Weapon proficiency and the first abilities
6. New bows and the three-part arrows
7. Quiver and switching arrows
8. Crossbows, bolts and the shot grappling hook
9. Smarter enemies

## Still to decide

- **Smarter enemies** haven't been planned at all yet.
- **Abilities:** only shield bash, shield charge and heavy strike are named. Each weapon needs a few, plus a signature move.
- **Ability slots:** how many does a fighter get at each tier?
- **Can mages dodge too,** or only fighters?
- **Animations:** dual wielding, parrying, dodging and abilities need around 10 player animations. Who makes them?
- **Diamond and netherite weapons:** which of the new weapons get a version, now that diamond tools are gone?
