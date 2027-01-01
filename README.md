# The Big Fat Mod

Technology, magic, mobs and world generation that all work together, in one Fabric mod for Minecraft 26.4.1. The only other mod it needs is Fabric API.

## What is in it so far

- Tin ore, bronze, plates, gears and dusts
- A rotation network: shafts carry the turning of a hand crank to machines, and stop when too much hangs on one source
- An advancement tab that shows your progress and tells you how to make each next part
- The water wheel, which turns by itself in flowing water, and the gearbox, which takes rotation around corners
- Pages for our machines in Roughly Enough Items, if the player has it
- The millstone, with its own screen: 25% chance of an extra dust from each raw ore, coal dust and flour
- Animated tooltips: every item shows its tier (common, uncommon, rare, epic, legendary, artifact) and its category, and enchantment levels sit on coloured plates

## Building

Needs Java 25.

```
./gradlew build
```

The mod is `build/libs/thebigfatmod-<version>.jar`.

## Testing

| Command | What it does |
| --- | --- |
| `./gradlew runGameTest` | Checks machines and recipes on a server, in about 15 seconds |
| `./gradlew runClientGameTest` | Plays the mod in a real game window and saves pictures to `build/run/clientGameTest/screenshots` |
| `./gradlew runClientGameTest -PwithoutRei` | The same, without Roughly Enough Items installed |
| `./gradlew runClient` | Starts the game with the mod, to play it yourself |

## Where things are

- `src/main/java/.../rotation`: the power network. New machines extend `RotationBlockEntity`.
- `src/main/java/.../tech`: the blocks and items of the technology part
- `src/client`: how turning parts are drawn
- `src/main/resources/data`: recipes, drops, tags and ore generation
- `src/main/resources/data/bigfatmod/advancement/technology`: the steps of the advancement tab. Every new machine or part gets one.
- `tools/textures.py`: draws all textures, with one colour palette per material
- `src/main/resources/data/bigfatmod/tags/item/tier` and `.../category`: which tooltip an item gets. Every new item needs a category, or a test fails. Blocks get "Block" by themselves.
- `src/client/java/.../client/tooltip`: the tags, the running lights and the specks of the tooltips
- `tools/tooltips.py`: draws the tooltip frames and the letters of the tags

Players can switch the tooltips or only their movement off in `config/bigfatmod-client.properties`.
