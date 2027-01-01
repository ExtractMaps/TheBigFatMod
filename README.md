# The Big Fat Mod

Technology, magic, mobs and world generation that all work together, in one Fabric mod for Minecraft 26.4.1. The only other mod it needs is Fabric API.

## What is in it so far

- Tin ore, bronze, plates, gears and dusts
- A rotation network: shafts carry the turning of a hand crank to machines, and stop when too much hangs on one source
- An advancement tab that shows your progress and tells you how to make each next part
- The water wheel, which turns by itself in flowing water, and the gearbox, which takes rotation around corners
- Pages for our machines in Roughly Enough Items, if the player has it
- The millstone, with its own screen: 25% chance of an extra dust from each raw ore, coal dust and flour

## The world part

The `worldgen` folder is a mod of its own for now, so the two parts can be made at the same time. Its blocks and biomes already use the `bigfatmod` name, so worlds keep working when the parts are merged.

- The Hearthlands: Hedgerow Vale, Old Orchard, Bluebell Wood, Willowmere and Thatch Downs, on wider climates and rolling hills
- Willow wood, fruit trees with fruit to pick, hedges, low stone walls, thatch, reeds, bluebells and clover
- Empty cottages with a garden

It replaces the normal world type and removes the others, such as Superflat and Amplified, from the Create World screen. So make a new world for it, and do not use it together with another mod that replaces Overworld generation.

## Building

Needs Java 25.

```
./gradlew build
```

The technology part is `build/libs/thebigfatmod-<version>.jar` and the world part is `worldgen/build/libs/thebigfatmod-world-<version>.jar`.

## Testing

| Command | What it does |
| --- | --- |
| `./gradlew runGameTest` | Checks machines and recipes on a server, in about 15 seconds |
| `./gradlew runClientGameTest` | Plays the mod in a real game window and saves pictures to `build/run/clientGameTest/screenshots` |
| `./gradlew runClientGameTest -PwithoutRei` | The same, without Roughly Enough Items installed |
| `./gradlew :worldgen:runGameTest` | Checks the biomes, trees, recipes and cottage of the world part |
| `./gradlew :worldgen:runClientGameTest` | Visits every biome in a new world and takes pictures. `TOUR=cottage,items` visits only those stops, `TOUR_SEED` picks the world |
| `./gradlew runClient` | Starts the game with the mod, to play it yourself |

## Where things are

- `src/main/java/.../rotation`: the power network. New machines extend `RotationBlockEntity`.
- `src/main/java/.../tech`: the blocks and items of the technology part
- `src/client`: how turning parts are drawn
- `src/main/resources/data`: recipes, drops, tags and ore generation
- `src/main/resources/data/bigfatmod/advancement/technology`: the steps of the advancement tab. Every new machine or part gets one.
- `tools/textures.py`: draws all textures, with one colour palette per material
- `worldgen/src/main/java/.../gen/OverworldLayout.java`: which biome goes where
- `worldgen/tools/data.py`: writes all models, recipes, biomes and terrain files of the world part. Change it and run it again rather than editing the files it writes
- `worldgen/tools/cottage.py`, `worldgen/tools/places.py` and `worldgen/tools/textures.py`: the buildings and the textures of the world part
