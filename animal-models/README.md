# Animal models

Fifteen animals that aren't in Minecraft 1.21.1. They aren't part of any mod yet, so nothing here is built or shows up in the game.

![All the animals](preview.png)

| Folder | What's in it |
| --- | --- |
| `blockbench` | The models, to open and change in [Blockbench](https://www.blockbench.net). The texture is inside each file too. |
| `textures` | The textures on their own |
| `java` | The same models as code, for a NeoForge mod. They need no other mods. |

| Animal | File name | Texture | Scale |
| --- | --- | --- | --- |
| Stag | `stag` | 64 × 64 | 1 |
| Doe | `doe` | 64 × 64 | 0.88 |
| Fawn | `fawn` | 64 × 64 | 0.55 |
| Beaver | `beaver` | 64 × 64 | 1 |
| Otter | `otter` | 64 × 64 | 1 |
| Squirrel | `squirrel` | 32 × 64 | 0.8 |
| Hedgehog | `hedgehog` | 64 × 32 | 0.85 |
| Badger | `badger` | 64 × 64 | 1 |
| Raccoon | `raccoon` | 32 × 128 | 1 |
| Wild boar | `wild_boar` | 64 × 64 | 1 |
| Owl | `owl` | 64 × 32 | 0.85 |
| Seagull | `seagull` | 32 × 64 | 0.9 |
| Crow | `crow` | 32 × 64 | 0.8 |
| Raven | `raven` | 32 × 64 | 1.05 |
| Crane | `crane` | 64 × 64 | 0.9 |

**Scale** is how big the renderer should draw the animal. It's also `SCALE` in the Java file.

Left and right legs, ears and wings share the same part of the texture, so they only have to be painted once.

## Putting one in a mod

1. Copy `AnimalModel.java` and the animal's own file, and change the package at the top.
2. Put the texture in the mod's `placeholder-textures/entity` folder.
3. Register `createModel()` as a layer, and give the baked layer to `new AnimalModel<>(...)` in the renderer.

`AnimalModel` moves the legs and turns the head. Flying, swimming and sitting aren't made yet.

After changing a model in Blockbench, export it again with **File > Export > Export Java Entity**, and copy the new parts into the Java file.
