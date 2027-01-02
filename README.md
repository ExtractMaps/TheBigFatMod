# The Big Fat Mod

Technology, magic, mobs and world generation that all work together, in one Fabric mod for Minecraft 26.4.1. The only other mod it needs is Fabric API.

## What is in it so far

- Tin ore, bronze, steel, plates and dusts
- Power, measured in NV: the fuel generator, and the steam turbine on a boiler built from casings. It passes through all machines, frames and hull blocks that touch
- Batteries that join when they are stacked, and keep their power when they are moved
- Machines with a screen: crusher, plate press, alloy smelter and electric furnace. Each can wait for redstone and push its items into a chest
- Pipes, valves, pumps and tanks, and the tapper, which collects sap for rubber
- The far end: wormholes, wireless terminals, quantum gates, space cells, chunk anchors, the Starforge, and a pocket realm for each player
- Tools, a drone that mends cables, building blocks, an engineer villager, and the wiki inside the game
- "Progression", the game's advancements with a tab of our own. Every step says how to make the next part and gives a tip
- Pages for our machines in Roughly Enough Items, if the player has it
- A Technology tab in the settings of the quality of life mod, if the player has it

Novium and circuits come from meteorites and crashed spacecraft, which this mod generates itself. With the world generation mod installed, its own are used instead, and the built-in pack `with_world_mod` adds our seed blocks and templates to them.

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
| `./gradlew runClientGameTest -Pwith=<jar>,<jar>` | The same, together with other mods, such as our world generation and quality of life mods |
| `./gradlew runClient` | Starts the game with the mod, to play it yourself |

## The wiki

`wiki/` makes the wiki's pages from the mod's own recipes, names, models and Progression steps. The words are in `wiki/content.py` (one entry for each block and item) and `wiki/src/guides.js`. The 3D layouts are in `src/gametest/resources/wiki_layouts.json`, and the game tests build each of them and check that it works.

1. `./gradlew runGameTest` tests the layouts and saves how their blocks look.
2. `CLIENT_TEST=wiki ./gradlew runClientGameTest` takes the pictures of the screens.
3. `cd wiki && python3 build.py <vanilla assets> <folder with those pictures>` writes `wiki/site/`, which isn't in the repository because it holds pictures of Minecraft's own blocks.

## Where things are

- `src/main/java/.../power`: what holds power, and how it gets from one block to another
- `src/main/java/.../machine`: every block that runs on power and has a screen. A new one is an entry in `Device`
- `src/main/java/.../tech`: the tapper
- `src/main/java/.../fluid`: pipes and what belongs to them. Pipes hold nothing: `FluidPipes` finds everything a fluid can reach
- `src/main/java/.../steam`: the firebox and the boiler
- `src/main/java/.../network`: cables, the core, channels and what is on a network
- `src/main/java/.../storage`: cells, drives and everything else that holds items or fluids
- `src/main/java/.../terminal`: the screens that show a whole store, and crafting from it
- `src/main/java/.../far` and `realm`: the far end and the pocket realm
- `src/main/java/.../tool` and `building`: tools, the drone dock, building blocks and the engineer
- `src/client`: how screens and fluids are drawn
- `src/main/java/.../progression` and `settings`: the tips, and what each player can choose
- `src/main/resources/data`: recipes, drops, tags and ore generation
- `tools/resources.py`: writes all models, recipes, drops, tags, texts and Progression steps, apart from the tin ore ones. Every new item gets a step in `progression()`
- `tools/network.py`: the same for everything of the network, called by the other two
- `tools/logistics.py`: the same for moving items, upgrade cards and autocrafting
- `tools/far.py`, `tools/gear.py`: the same for the far end, and for tools and building blocks
- `tools/guide.py`: turns the words of the wiki into the guide in the game. Run `tools/resources.py` after changing the wiki
- `tools/textures.py`: draws all textures, with one colour palette per material
