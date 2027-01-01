# The Big Fat Mod: Quality of Life

A separate mod for now. It will be merged into The Big Fat Mod at the end. It runs on its own or next to the technology mod, and needs only Fabric API.

## What is in it so far

- Animated tooltips: every item shows its tier (common, uncommon, rare, epic, legendary, artifact) and its category, and enchantment levels sit on coloured plates

Players can switch the tooltips or only their movement off in `config/bigfatmod-quality-of-life.properties`.

## Building and testing

Needs Java 25. Run these in this folder.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Makes `build/libs/thebigfatmod-quality-of-life-<version>.jar` and runs the server tests |
| `./gradlew runClientGameTest` | Takes a picture of every tier in `build/run/clientGameTest/screenshots` |

Add `-PwithRei` to test with Roughly Enough Items, whose item list gets our frames too. Add `-Ptechnology=<path to the technology jar>` to either one to test both mods together. Then a test also checks that every item of the technology mod has a category.

## Where things are

- `src/main/resources/data/bigfatmod/tags/item/tier` and `.../category`: which tooltip an item gets. Other parts of The Big Fat Mod can have files with the same names, and the game puts them together.
- `src/client/java/.../client/tooltip`: the tags, the running lights and the specks
- `tools/tooltips.py`: draws the frames, the letters of the tags and the icon

## Merging it later

Textures, names and tags already use `bigfatmod`, so the folders can be moved into the main mod as they are. Then the Java package, the entry point and the mixin file need to be added to the main `fabric.mod.json`.
