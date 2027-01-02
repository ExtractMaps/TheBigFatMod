# The Big Fat Mod: Quality of Life

A separate mod for now. It will be merged into The Big Fat Mod at the end. It runs on its own or next to the technology mod, and needs only Fabric API.

## What is in it so far

- Animated tooltips: every item shows its tier (common, uncommon, rare, epic, legendary, artifact) and its category, and enchantment levels sit on coloured plates
- Look-at panel: names the block or mob you look at, with the health of mobs, the growth of crops and the speed, load and progress of machines. Also what is in a chest, the tool a block needs, how far you are with mining it, redstone signals, honey and bees, and how fast a horse is
- Inventory sorting: small buttons sort a chest or the inventory by category and tier, or move matching items into the chest. The hotbar is never touched
- Pick-up list: what you just picked up, at the right side of the screen, in the colour of its tier
- Tier sparkle: small stars in the colour of the tier around dropped items that are rare or better
- Shulker preview: the slots of a shulker box in its tooltip. It works for every item with the `container` component, so also for backpacks
- Zoom: hold Z, and turn the wheel to zoom further
- Freecam: F6 flies the camera around while the player stays. Damage ends it
- More falling leaves, chat messages that glide in, and an advancements screen as large as the window
- Favourite worlds: a star keeps a world at the top of the list and protects it from being deleted
- XP clusters: orbs close to each other join into one, which is taken at once
- Easy harvest: a right click harvests a ripe crop and plants it again
- Tree and vein mining: one log cut with an axe takes the whole tree, and one ore the whole vein. Switched on or off in the settings or with the key under Escape (`). Sneak to take one block. Logs without leaves that grew there, such as a log house, are left alone. Costs the normal durability and more hunger, takes at most 128 blocks, and stops before the tool breaks
- Trinkets: five more slots in the inventory for a necklace, two rings, a belt and a backpack, and nine trinkets for them. A shift click or a right click puts one on. V uses a worn trinket that can do something
- Backpacks: 18, 27 and 45 slots, opened with B or a right click, and seen on the back of players who wear one. An upgrade keeps the items
- Gravestone: keeps the items of a player who died, each with its old slot. Only that player can open it. Experience drops as usual
- Waystones: travel between the ones you have found, for 1 to 5 levels. A name tag renames one
- Durability in tooltips: a bar, numbers or both
- Minimap: square or round, with animals, villagers, hostile mobs, found waystones, your gravestone and your saved places. Shows the cave around you when you are underground
- World map: M opens everything you have seen, in every dimension. N saves a place, which also shows in the world. The map never lets you travel: waystones only work when you stand next to one
- Inventory (H), armour and tools, and effects on the screen, with the time and durability left
- Move the Parts, in the settings: drag each part of the screen to another place and scroll to change its size
- Villager names: every villager has one, shown from close by and in the trade screen
- Settings screen: search and categories on the left, and the options on the right. Mod Menu opens it, from this mod and from the main mod. Without Mod Menu, a gear button in the pause menu and the options does

The settings are kept in `config/bigfatmod-quality-of-life.properties`. What happens in the world is a game rule instead: `bigfatmod:xp_clusters`, `bigfatmod:easy_harvest`, `bigfatmod:vein_mining`, `bigfatmod:gravestones`, `bigfatmod:villager_names` and `bigfatmod:monsters_on_map`. The map and its places are kept with the world, or for a server in the folder `bigfatmod-map`.

The items and blocks, sorting, those rules, what is in chests and machines, and waystones and graves on the map, need this mod on the server too. Everything else also works on servers without it.

## Building and testing

Needs Java 25. Run these in this folder.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Makes `build/libs/thebigfatmod-quality-of-life-<version>.jar` and runs the server tests |
| `./gradlew runClientGameTest` | Uses every feature in the real game and takes pictures in `build/run/clientGameTest/screenshots` |

`CLIENT_TEST=tooltip`, `feature`, `view`, `item`, `hud` or `map` in front of the second one runs only that part.

Add `-PwithRei` to test with Roughly Enough Items, whose item list gets our frames too. Add `-Ptechnology=<path to the technology jar>` to either one to test both mods together. Then a test also checks that every item of the technology mod has a category.

Add `-PmodMenu=<path to its jar>,<path to the Placeholder API jar>` to test with Mod Menu. `src/stubs` has the few lines of its interface that the compiler needs.

## Where things are

- `src/main/resources/data/bigfatmod/tags/item/tier` and `.../category`: which tooltip an item gets. Other parts of The Big Fat Mod can have files with the same names, and the game puts them together.
- `src/client/java/.../client/tooltip`: the tags, the running lights and the specks
- `src/main/java/.../look/MachineInfo.java`: reads machines. A block entity of The Big Fat Mod shows up in the panel by itself if it has a public `Component status()`, `float progress()` (0 to 1, or less than 0 without work), or both
- `src/main/java/.../sort/Sorting.java`: the order, and which screens count as storage
- `src/main/java/.../world`: harvesting, vein mining and the game rules. Vein mining knows ores by their `c:ores/...` tag and wood by a tag that ends in `_logs` or `_stems`
- `src/client/java/.../client/Setting.java`, `Choice.java` and `Amount.java`: add a line here (and its texts) for a new switch, choice or slider
- `src/client/java/.../client/hud/HudPart.java`: add a line here for a new part of the screen that players can move
- `src/client/java/.../client/map`: `WorldMapper` draws the land a few milliseconds at a time, `MapStore` keeps it on disk, `CaveView` is the view underground
- `src/main/java/.../map`: tells each player which waystones and graves are theirs
- `src/main/java/.../trinket`: the extra slots. An item of another mod fits in one if it is in the item tag `bigfatmod:trinket/ring`, `necklace`, `belt` or `back`. The key for using a worn trinket calls `public void useWorn(ServerPlayer player, ItemStack stack)` on the server, if the class of the item has it and the item is not on cooldown
- `src/main/java/.../item/QolItems.java`: all items, with what the trinkets do
- `src/client/java/.../client/OtherSettings.java`: how the other parts add their own categories to the settings screen, through the entry point `bigfatmod:settings`
- `tools/items.py`: draws the items and blocks and writes their models, recipes, loot tables, tags and names. Edit that and not the files it writes
- `tools/tooltips.py`: draws the frames, the letters of the tags, the small buttons and the icon

## Merging it later

Textures, names and tags already use `bigfatmod`, so the folders can be moved into the main mod as they are. Then the Java package, the entry points and the mixin files need to be added to the main `fabric.mod.json`.
