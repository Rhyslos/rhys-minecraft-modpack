# Animal models

Fifteen wild animals. They live in [Rhy's Terrain Mod](../plans/terrain.md), and these are the files to open and change them in [Blockbench](https://www.blockbench.net). The texture is inside each file too.

![All the animals](preview.png)

- The textures in the game are in `rhys-terrain-mod/placeholder-textures/entity/wild`.
- The shapes in the game are in `rhys-terrain-mod/src/main/java/com/rhyslos/terrain/client/wild`.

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

After changing a model in Blockbench, export it again with **File > Export > Export Java Entity**, and copy the new parts into the Java file.
