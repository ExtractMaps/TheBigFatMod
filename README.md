# The Big Fat Mod

Technology, magic, mobs and world generation that all work together, in one Fabric mod for Minecraft 26.4.1. The only other mod it needs is Fabric API.

## What is in it so far

- Tin ore, bronze, plates, gears and dusts
- A rotation network: shafts carry the turning of a hand crank to machines, and stop when too much hangs on one source
- Advancement tabs that show your progress and tell you how to make each next part
- Power from a hand crank, the water wheel and the windmill, passed on by shafts, cogs, gearboxes and clutches. Cogs trade speed for load
- Machines with a screen: millstone, press, mixer and saw
- The drill, belts, hatches that move items, and the tapper, which collects sap for rubber
- Steam: fireboxes, a boiler built from casings, pipes, valves, pumps and tanks, the steam engine and the steam hammer
- Molten metal: the crucible melts metal and makes steel and bronze, and the casting table pours ingots, plates and gears
- Pages for our machines in Roughly Enough Items, if the player has it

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
- `src/main/java/.../machine`: machines that work on items, with their recipes and screen. A new one is an entry in `Machine`.
- `src/main/java/.../tech`: the blocks and items of the technology part
- `src/main/java/.../fluid`: pipes and what belongs to them. Pipes hold nothing: `FluidPipes` finds everything a fluid can reach
- `src/main/java/.../steam`: the steam age. A block with a screen is an entry in `Station`
- `src/client`: how turning parts, fluids and screens are drawn
- `src/main/resources/data`: recipes, drops, tags and ore generation
- `src/main/resources/data/bigfatmod/advancement`: one folder for each advancement tab, with its steps. Every new machine or part gets one.
- `tools/resources.py`: writes the models, recipes, drops and advancement steps of everything after the gearbox
- `tools/textures.py`: draws all textures, with one colour palette per material
- `worldgen/src/main/java/.../gen/OverworldLayout.java`: which biome goes where
- `worldgen/tools/data.py`: writes all models, recipes, biomes and terrain files of the world part. Change it and run it again rather than editing the files it writes
- `worldgen/tools/cottage.py`, `worldgen/tools/places.py` and `worldgen/tools/textures.py`: the buildings and the textures of the world part
- `worldgen/tools/sounds.py` and `worldgen/tools/guide.py`: the ambient sounds, and the Exploration tab of advancements
