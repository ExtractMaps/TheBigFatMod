"""What the wiki says about each block and item. Recipes, uses, names and pictures come from the mod itself."""

# Sections of the list on the left, and of the overview.
GROUPS = ['Power', 'Machines', 'Steam and fluids', 'Frames and hull', 'Crystals', 'Templates and circuits', 'Chips and cores', 'Dense matter', 'Metals and plates', 'Dusts', 'Parts', 'Sap and food', 'Found in the world']

# id: (group, what it is in one line, paragraphs, facts, layouts, guides)
P = {}


def add(group, name, line, text=(), facts=(), layouts=(), guides=()):
    P[name] = (group, line, list(text), list(facts), list(layouts), list(guides))


add('Power', 'fuel_generator', 'Burns fuel to make power. It is the first thing to build.',
    ['Put anything in it that burns in a furnace. It gives power to every machine and battery it reaches, with no cable.',
     'When nothing needs power it fills up and the fire waits, so no fuel is wasted. Lava buckets work too, and a hopper underneath takes the empty bucket out.'],
    [('Makes', '40 NV/t'), ('Holds', '20,000 NV'), ('One coal', '64,000 NV, over 80 seconds'), ('Enough for', 'Two crushers')],
    ['first-power'], ['power', 'getting-started'])
add('Power', 'steam_turbine', 'Turns steam into power, three times as much as a fuel generator.',
    ['Put it against any side of a boiler, or bring steam to it through fluid pipes. It takes 10 seconds to reach full speed, and makes more the faster it turns.',
     'Each lit firebox under the boiler makes enough steam for one turbine.'],
    [('Makes', '120 NV/t at full speed'), ('Uses', '20 mB of steam a tick'), ('Holds', '20,000 NV and 4 buckets of steam'), ('Enough for', 'Six crushers')],
    ['small-boiler'], ['steam', 'power'])
add('Power', 'solar_panel', 'Makes power from sunlight, for nothing.',
    ['One recipe gives 4 panels. Put them side by side and they join into one array of up to 256, with one screen for all of them.',
     'Each panel needs open sky above it. It makes the most at noon, less in the morning, evening and rain, and nothing at night. So give an array a battery.'],
    [('Makes', '8 NV/t in full sun'), ('Holds', '4,000 NV a panel'), ('Five panels', 'As much as one fuel generator at noon')],
    ['solar-field'], ['power'])
add('Power', 'resonance_generator', 'Makes a little power forever, from nothing.',
    ['It needs no fuel, no water and no sun. Only one works in every group of connected blocks, so building more of them in one base doesn’t help.',
     'It is just enough for a growth accelerator, or to keep a pump going.'],
    [('Makes', '10 NV/t'), ('Holds', '20,000 NV'), ('In one group', 'Only one works')],
    [], ['power'])
add('Power', 'small_battery', 'Stores power for later. Stack them to make one tall battery.',
    ['Batteries fill with what the machines leave over, and give it back when generators can’t keep up. The bars on the side show how full it is.',
     'Batteries of the same kind on top of each other join up, fill from the bottom and share one screen. They keep their power when you break and move them.',
     'A comparator reads how full each block is. Batteries don’t charge other batteries, so a battery only fills from a generator.'],
    [('Holds', '100,000 NV'), ('In and out', '400 NV/t each way'), ('Tallest stack', '64 blocks')],
    ['battery-tower'], ['power'])
add('Power', 'large_battery', 'Holds as much as 20 small batteries.',
    ['It works just like the small battery and stacks the same way, but only with other large batteries.'],
    [('Holds', '2,000,000 NV'), ('In and out', '4,000 NV/t each way'), ('Tallest stack', '64 blocks')],
    ['battery-tower'], ['power'])
add('Power', 'creative_battery', 'Endless power, for testing. Only in creative mode.',
    ['Put it against a machine to try something out without building generators.'], [('Gives', 'As much as you need')], [], ['power'])

add('Machines', 'crusher', 'Doubles your ore, and grinds things into dust.',
    ['Every ore and every raw metal gives 2 dust, and each dust smelts into an ingot. So crush first, then smelt.',
     'It also makes coal dust for steel, flour from wheat, and dust from crystals and nether quartz.'],
    [('Uses', '20 NV/t'), ('Time', '5 seconds an item'), ('Power for one', '2,000 NV'), ('Holds', '4,000 NV')],
    ['first-power', 'ore-line'], ['automation', 'getting-started'])
add('Machines', 'plate_press', 'Presses ingots into plates, and packs things into blocks.',
    ['One ingot makes one plate. It also packs 9 coal, redstone, ingots of steel and many other things into their block, which a crafting table can’t do by itself in an automatic line.'],
    [('Uses', '20 NV/t'), ('Time', '5 seconds an item'), ('Power for one', '2,000 NV'), ('Holds', '4,000 NV')],
    ['first-power'], ['getting-started'])
add('Machines', 'alloy_smelter', 'Melts two things together. It makes bronze and steel.',
    ['It has two input slots, and the order doesn’t matter. Ingots and dusts both work, so crush your ore first to get twice as much.'],
    [('Uses', '30 NV/t'), ('Time', '5 seconds'), ('Power for one', '3,000 NV'), ('Holds', '6,000 NV')],
    ['small-boiler'], ['getting-started'])
add('Machines', 'electric_furnace', 'Smelts four stacks side by side, each twice as fast as a furnace.',
    ['It does everything a normal furnace does. The four lanes work on their own, so you can smelt four different things at once. It only uses power for the lanes that are working.'],
    [('Uses', '10 NV/t for each lane'), ('Time', '5 seconds an item'), ('Power for one', '1,000 NV'), ('Holds', '8,000 NV')],
    ['ore-line'], ['automation'])
add('Machines', 'charger', 'Puts power into crystals.',
    ['It charges novium crystals, which you need for nexite and for mending seed blocks. Later it joins two singularities into a linked pair.'],
    [('Uses', '50 NV/t'), ('Time', '3 seconds a crystal'), ('Power for one', '3,000 NV'), ('Holds', '20,000 NV')],
    [], ['crystals', 'dense-matter-guide'])
add('Machines', 'etcher', 'Makes silicon wafers, circuits and chips.',
    ['It has three input slots. To make a circuit or a wafer, put in a template and the material. The template is kept, so leave it there. To make a chip, put in a circuit, a wafer and redstone.',
     'It also makes templates. Put in a strange circuit and a block of steel, then click the button on the left until it shows the template you want. A template with a block of steel makes a copy.'],
    [('Uses', '30 NV/t'), ('Time', '5 seconds, or 10 for a template'), ('Power for one', '3,000 NV, or 6,000 for a template'), ('Holds', '8,000 NV')],
    ['chip-line'], ['chips'])
add('Machines', 'matter_compactor', 'Squeezes 256 items of anything into dense matter.',
    ['Any items will do, also mixed. What you put in is gone, so use things you have too much of, such as cobblestone.',
     'If you put in dense matter, it makes a singularity instead. It counts the two apart, so switching never loses what was already squeezed.'],
    [('Uses', '40 NV/t'), ('Speed', '4 items a tick'), ('One dense matter', '256 items and 2,560 NV'), ('One singularity', '64 dense matter')],
    [], ['dense-matter-guide'])
add('Machines', 'growth_accelerator', 'Makes crystals and plants beside it grow about 8 times as fast.',
    ['It helps every seed block and plant that touches one of its six sides. Put several against the same seed block to make it faster still.',
     'It works on crops, saplings, sugar cane, cactus, bamboo, nether wart, cocoa, berries and kelp too. It rests when nothing beside it can grow.',
     'Seed blocks also wear down sooner, because they do the same work in less time. A perfect seed block never does.'],
    [('Uses', '10 NV/t'), ('Speed', 'About 8 times with one'), ('Holds', '4,000 NV')],
    ['fast-crystals'], ['crystals'])
add('Machines', 'laser_drill', 'Mines all the ore below it, down to the bottom of the world.',
    ['Put it on the ground above the place you want to mine. It starts right under itself and works down one layer at a time. You get the same as a netherite pickaxe without enchantments.',
     'At first it takes only ores and puts plain rock in their place, so the ground stays safe to walk on. The button with the block switches to everything, which leaves a pit. It never touches chests, machines, fluids or bedrock.',
     'The button with the map makes the area larger. Put a chest against it and turn on the chest button, or put a hopper underneath, so that it never fills up.'],
    [('Uses', '100 NV/t'), ('Area', '9 by 9, 17 by 17 or 33 by 33'), ('Speed', 'Up to 5 blocks a second'), ('Power for one block', '400 NV'), ('Holds', '40,000 NV and 9 stacks')],
    ['drill-site'], ['finding-things', 'power'])

add('Steam and fluids', 'firebox', 'Burns fuel under a boiler.',
    ['It has to be directly under a boiler casing of a finished boiler. Fuel burns twice as long as in a furnace, and it only lights new fuel while the boiler needs heat.',
     'Hoppers can feed it from any side.'],
    [('Makes', '20 mB of steam a tick'), ('One coal', '160 seconds, worth 384,000 NV'), ('Feeds', 'One steam turbine')], ['small-boiler'], ['steam'])
add('Steam and fluids', 'boiler_casing', 'The blocks a boiler is built from.',
    ['Build a solid box, 3 by 3 and 2 to 5 blocks tall, with no gaps and no other casings touching it. The casings change their look when the boiler is complete.',
     'Click the boiler with a water bucket to fill it, or pump water in. Steam goes by itself into turbines and pipes that touch any side.'],
    [('Water', '4 buckets for each layer'), ('Steam', '8 buckets for each layer'), ('One bucket of water', '20 buckets of steam')], ['small-boiler'], ['steam'])
add('Steam and fluids', 'fluid_pipe', 'Carries water, steam and other fluids.',
    ['Pipes join up by themselves. They hold nothing, so what goes in at one end is at the other end right away.',
     'A boiler pushes its steam into pipes. Anything else, such as a tank, needs a pump.'],
    [('Longest line', '256 pipes')], ['pump-to-tank'], ['fluids'])
add('Steam and fluids', 'valve', 'A pipe you can close.',
    ['Right-click it to open or close it. A redstone signal closes it, and it opens again when the signal stops.'], [], ['pump-to-tank'], ['fluids'])
add('Steam and fluids', 'pump', 'Takes fluid from behind it and pushes it out in front.',
    ['Against still water it never runs dry, and one water block is enough. It also pumps out of tanks.',
     'It pushes away from you when you place it. Sneak while placing to turn it around. A redstone signal stops it.'],
    [('Moves', '2 buckets a second'), ('Uses', '5 NV/t while pumping')], ['pump-to-tank', 'small-boiler'], ['fluids'])
add('Steam and fluids', 'tank', 'Holds 8 buckets of one fluid.',
    ['Tanks on top of each other become one tall tank. Fill and empty it with buckets or pipes, and click it with an empty hand to see what is inside. A comparator reads how full it is.',
     'A tank loses what is in it when you break it, so pump it empty first.'],
    [('Holds', '8 buckets a block'), ('Tallest stack', '64 blocks')], ['pump-to-tank'], ['fluids'])

add('Frames and hull', 'basic_frame', 'The start of every early machine. It also carries power.',
    ['You need one for each fuel generator, crusher, alloy smelter, plate press, small battery and steam turbine.',
     'Placed in the world it passes power on, so a row of frames works as a cable until real cables are in the game.'],
    [('Carries power', 'Yes')], ['power-around-corners'], ['power'])
add('Frames and hull', 'hull_plating', 'White plating from novium and steel. It carries power.',
    ['One novium ingot makes 4. Wrecks are built from it, so you can also just mine it there.'], [('Carries power', 'Yes')], [], ['power'])
add('Frames and hull', 'machine_hull', 'The start of every later machine.',
    ['The electric furnace, etcher, matter compactor, large battery, solar panels, resonance generator and laser drill all need one. It carries power too.'], [('Carries power', 'Yes')], [], ['getting-started'])
add('Frames and hull', 'steel_block', 'Nine steel ingots. The etcher turns it into templates.', ['Mine it with a stone pickaxe or better.'], [('Carries power', 'No')], [], ['chips'])

for name, line, facts in (
        ('perfect_seed_block', 'Grows novium crystals forever.', [('Wears out', 'Never'), ('To move it', 'Mine it with silk touch')]),
        ('fine_seed_block', 'Grows novium crystals, and slowly wears down.', [('Turns into', 'Worn seed block'), ('Lasts', 'About 24 growth steps')]),
        ('worn_seed_block', 'Still grows novium crystals, but the next step is the last.', [('Turns into', 'Spent seed block'), ('Lasts', 'About 24 growth steps')]),
        ('spent_seed_block', 'Grows nothing any more. Mend it in water.', [('Mend it with', '1 charged crystal')])):
    add('Crystals', name, line, {
        'perfect_seed_block': ['Look for one in the middle of a meteorite. Without silk touch it turns into a fine seed block when you mine it.'],
        'fine_seed_block': ['Crystals grow on all six sides that have air or water. Each crystal takes four steps, so this block gives about 6 full crystals before it wears down one step.'],
        'worn_seed_block': ['Drop it in water with a charged crystal to make it fine again.'],
        'spent_seed_block': ['Drop it in water with a charged crystal to make it worn, and once more to make it fine. A perfect one can’t be made.']}[name],
        facts, ['crystal-garden'] + ([] if name == 'perfect_seed_block' else ['water-mixing']), ['crystals'])
add('Crystals', 'novium_crystal', 'Grows on seed blocks. The start of all chips and nexite.',
    ['A full-grown crystal gives 4, and more with fortune. Break it too early and you only get a little novium dust.'], [('From one full crystal', '4')], ['crystal-garden'], ['crystals'])
add('Crystals', 'charged_crystal', 'A novium crystal full of power.', ['It reacts with other things in water, to make nexite and to mend seed blocks.'], [], ['water-mixing'], ['crystals'])
add('Crystals', 'nexite_crystal', 'Made in water. It will carry the network later.',
    ['Drop a charged crystal, redstone and an amethyst shard into water together. You get 2.'], [], ['water-mixing'], ['crystals'])
add('Crystals', 'nexite_pearl', 'An ender pearl grown over with nexite.', ['It links singularities into pairs. Save a few, because the far end of the mod will need them.'], [], [], ['crystals', 'dense-matter-guide'])

add('Templates and circuits', 'strange_circuit', 'Alien electronics from a crashed spacecraft.',
    ['Each chest and barrel in a wreck has 1 to 3. With a block of steel in the etcher it becomes any template you pick.'], [('Found in', 'Crashed spacecraft')], [], ['chips', 'finding-things'])
for kind, use, material in (('signal', 'everyday devices', 'gold plates'), ('memory', 'storage', 'novium crystals'), ('quantum', 'late machines', 'diamonds')):
    add('Templates and circuits', kind + '_template', f'Shapes {material} into {kind} circuits. It is never used up.',
        ['Keep it in the top slot of an etcher. You find templates in wrecks, make them from strange circuits, or copy one you have with a block of steel.'], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
    add('Templates and circuits', kind + '_circuit', f'Half of a {kind} chip.', ['Join it to a silicon wafer with redstone in an etcher.'], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
    add('Chips and cores', kind + '_chip', f'The chip for {use}.',
        {'signal': ['You need it for sender and receiver cores now. Terminals, drives and most other network devices will need it too.'],
         'memory': ['Nothing uses it yet. It is for the storage that comes with the network.'],
         'quantum': ['You need 2 for a laser drill. Later it is also for the core, wormholes and the pocket realm.']}[kind], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
add('Templates and circuits', 'wafer_template', 'Cuts silicon into wafers. It is never used up.', ['You need this one first, because every chip starts with a wafer.'], [], [], ['chips'])
add('Chips and cores', 'silicon', 'Smelted from novium dust or nether quartz dust.', ['Quartz is the easy way if you have been to the Nether.'], [], [], ['chips'])
add('Chips and cores', 'silicon_wafer', 'The base of every chip.', ['One silicon makes one wafer, and every chip takes one.'], [], ['chip-line'], ['chips'])
add('Chips and cores', 'sender_core', 'Sends things out of the network.', ['Nothing uses it yet. Exporters and terminals will.'], [], [], ['chips'])
add('Chips and cores', 'receiver_core', 'Brings things into the network.', ['Nothing uses it yet. Importers and terminals will.'], [], [], ['chips'])

add('Dense matter', 'dense_matter', 'What is left of 256 items.', ['Collect 64 of them for a singularity.'], [('Costs', '256 items and 2,560 NV')], [], ['dense-matter-guide'])
add('Dense matter', 'singularity', 'Everything you threw away, in one point.', ['Two of them and a nexite pearl make a linked pair.'], [('Costs', '16,384 items in all')], [], ['dense-matter-guide'])
add('Dense matter', 'linked_singularity', 'Comes as a pair, and only those two belong together.',
    ['Each pair has its own number, which you can see when you point at it. Nothing uses them yet. They will join quantum gates and power the Quantum Ring.'], [('Costs', '32,768 items for a pair')], [], ['dense-matter-guide'])

add('Found in the world', 'meteor_compass', 'Points to the nearest meteorite.',
    ['Use it to see how far away the meteorite is. When you have emptied a crater, sneak and use it, and it points to the next one.',
     'Sometimes the needle jumps to another place when you get close. Then there was no room for a meteorite at the first one.',
     'It only works in the Overworld, and finds nothing when our world generation mod is installed.'],
    [('Works in', 'The Overworld'), ('Looks', 'About 1,000 blocks around you')], [], ['finding-things'])
add('Found in the world', 'tin_ore', 'Found underground in the Overworld.', ['Mine it with a stone pickaxe or better. It gives raw tin, and more with fortune.'], [('Height', '-20 to 80, most around 30'), ('Tool', 'Stone pickaxe')], [], ['finding-things'])
add('Found in the world', 'deepslate_tin_ore', 'Tin ore in deepslate.', ['It gives the same as normal tin ore.'], [('Height', '-20 to about 8'), ('Tool', 'Stone pickaxe')], [], ['finding-things'])
add('Found in the world', 'novium_ore', 'Glows inside meteorites.', ['Most of it is near the middle. It gives raw novium, and more with fortune.'], [('Found in', 'Meteorites'), ('Tool', 'Iron pickaxe')], [], ['finding-things'])
add('Found in the world', 'meteor_rock', 'The dark rock of meteorites and their craters.', ['It is there for building. No recipe needs it.'], [('Found in', 'Meteorites')], [], ['finding-things'])
add('Found in the world', 'scorched_hull', 'Burnt hull from a crashed spacecraft.', ['It is there for building. It doesn’t carry power.'], [('Found in', 'Crashed spacecraft')], [], ['finding-things'])
add('Found in the world', 'hull_light', 'A lamp from a crashed spacecraft that still works.', ['It gives light without power.'], [('Found in', 'Crashed spacecraft'), ('Light', '13')], [], ['finding-things'])
add('Found in the world', 'ash', 'Lies around crashed spacecraft.', ['Dig it with a shovel. No recipe needs it.'], [('Found in', 'Crashed spacecraft')], [], ['finding-things'])

add('Metals and plates', 'raw_tin', 'Drops from tin ore.', ['Crush it first to get two ingots instead of one.'], [], [], ['finding-things'])
add('Metals and plates', 'tin_ingot', 'You need it for bronze.', ['One tin goes with three copper.'], [], [], ['getting-started'])
add('Metals and plates', 'bronze_ingot', 'Copper and tin. For motors, steam and the tapper.', ['Three copper and one tin make 4 bronze, so you lose nothing.'], [], [], ['getting-started'])
add('Metals and plates', 'steel_ingot', 'Iron and coal dust. It opens the second half of the mod.', ['Each ingot takes 1 iron and 2 coal dust. Iron dust works too, which gives you two steel from one ore.'], [], [], ['getting-started'])
add('Metals and plates', 'raw_novium', 'Drops from novium ore.', ['Smelt it into an ingot. It can’t be crushed, so there is no way to double it.'], [], [], ['finding-things'])
add('Metals and plates', 'novium_ingot', 'The alien metal in hull plating.', ['One ingot makes 4 hull plating, and a machine hull takes 4. So you need one novium ingot for each later machine.'], [], [], ['getting-started'])
for n, t in (('iron', 'Goes into boiler casings.'), ('copper', 'Goes into pipes, tanks, motors and batteries.'), ('gold', 'The etcher turns it into signal circuits.'), ('bronze', 'Goes into motors and everything for steam.'), ('steel', 'Goes into hull plating and machine hulls.')):
    add('Metals and plates', n + '_plate', t, [], [], [], ['getting-started'])
for n, t in (('iron', 'Smelt it into iron, or use it for steel.'), ('copper', 'Smelt it into copper, or use it for bronze.'), ('gold', 'Smelt it into gold.'), ('tin', 'Smelt it into tin, or use it for bronze.')):
    add('Dusts', n + '_dust', t, ['One ore or raw metal gives 2.'], [], ['ore-line'] if n == 'iron' else [], ['automation'])
add('Dusts', 'coal_dust', 'Each steel ingot takes 2.', [], [], [], ['getting-started'])
add('Dusts', 'quartz_dust', 'Smelt it into silicon.', [], [], [], ['chips'])
add('Dusts', 'novium_dust', 'Smelt it into silicon.', ['You also get some when you break a crystal that is not full-grown.'], [], [], ['chips'])
add('Dusts', 'nexite_dust', 'For cores and nexite pearls.', [], [], [], ['chips'])
add('Parts', 'grinding_wheel', 'The part that makes a crusher.', [], [], [], ['getting-started'])
add('Parts', 'heating_coil', 'The hot part of the fuel generator and alloy smelter.', [], [], [], ['getting-started'])
add('Parts', 'motor', 'For everything that moves.', ['You need one for each pump, steam turbine and laser drill.'], [], [], ['steam'])
add('Sap and food', 'tapper', 'Collects sap from spruce trees.',
    ['Hang it on a spruce log or spruce wood. Right-click it to take the sap, or put a hopper underneath.'], [('Speed', 'One sap every 30 seconds'), ('Holds', '16')], ['sap-tap'], ['getting-started'])
add('Sap and food', 'sap', 'Drips into a tapper. Smelt it into rubber.', [], [], ['sap-tap'], [])
add('Sap and food', 'rubber', 'Smelted sap. Cables will need it.', ['Nothing uses it yet, but start collecting. The cables of the network will take a lot of it.'], [], [], ['coming-next'])
add('Sap and food', 'flour', 'Crushed wheat.', ['One wheat makes one flour, and it bakes straight into a bread. That is one wheat for each bread instead of three.'], [], [], [])
add('Sap and food', 'dough', 'Two flour and a sugar make three.', ['Each one bakes into a whole bread, so two wheat and a sugar make three.'], [], [], [])

# Minecraft's own things that stand for a whole group in our recipes.
TAGS = {
    'c:ingots/iron': 'minecraft:iron_ingot', 'c:ingots/copper': 'minecraft:copper_ingot', 'c:ingots/gold': 'minecraft:gold_ingot', 'c:gems/diamond': 'minecraft:diamond',
    'c:silicon': 'bigfatmod:silicon', 'c:storage_blocks/steel': 'bigfatmod:steel_block',
    'c:raw_materials/iron': 'minecraft:raw_iron', 'c:raw_materials/copper': 'minecraft:raw_copper', 'c:raw_materials/gold': 'minecraft:raw_gold',
    'c:ores/iron': 'minecraft:iron_ore', 'c:ores/copper': 'minecraft:copper_ore', 'c:ores/gold': 'minecraft:gold_ore',
}
for n in ('tin', 'bronze', 'steel', 'novium'):
    TAGS[f'c:ingots/{n}'] = f'bigfatmod:{n}_ingot'
for n in ('iron', 'copper', 'gold', 'bronze', 'steel'):
    TAGS[f'c:plates/{n}'] = f'bigfatmod:{n}_plate'
for n in ('iron', 'copper', 'gold', 'tin', 'coal', 'novium', 'nexite', 'quartz'):
    TAGS[f'c:dusts/{n}'] = f'bigfatmod:{n}_dust'
for n in ('tin', 'novium'):
    TAGS[f'c:raw_materials/{n}'] = f'bigfatmod:raw_{n}'
    TAGS[f'c:ores/{n}'] = f'bigfatmod:{n}_ore'

# What you find rather than make: id -> where.
FOUND = {
    'raw_tin': 'Mine tin ore, deepslate tin ore', 'raw_novium': 'Mine novium ore, or open chests and barrels in wrecks',
    'novium_crystal': 'Break a full-grown crystal on a seed block', 'sap': 'Take it out of a tapper on a spruce log',
    'perfect_seed_block': 'In the middle of some meteorites. Mine it with silk touch', 'fine_seed_block': 'In the middle of meteorites',
    'worn_seed_block': 'In meteorites, or from a fine seed block that wore down', 'spent_seed_block': 'In meteorites, or from a worn seed block that wore down',
    'strange_circuit': 'In chests and barrels of crashed spacecraft', 'hull_plating': 'Part of every crashed spacecraft',
    'signal_template': 'Sometimes in the chests and barrels of wrecks', 'memory_template': 'Sometimes in the chests and barrels of wrecks',
    'quantum_template': 'Sometimes in the chests and barrels of wrecks', 'wafer_template': 'Sometimes in the chests and barrels of wrecks',
    'tin_ore': 'Underground in the Overworld, between heights -20 and 80', 'deepslate_tin_ore': 'Underground in the Overworld, in deepslate', 'novium_ore': 'In meteorites',
    'meteor_rock': 'In meteorites', 'scorched_hull': 'In crashed spacecraft', 'hull_light': 'In crashed spacecraft', 'ash': 'Around crashed spacecraft',
    'creative_battery': 'In the creative inventory',
}
SCREENS = {'fuel_generator': 'generator', 'crusher': 'crusher', 'alloy_smelter': 'smelter', 'electric_furnace': 'furnace', 'steam_turbine': 'turbine', 'large_battery': 'battery', 'small_battery': None,
           'boiler_casing': 'boiler', 'firebox': 'firebox', 'charger': 'charger', 'matter_compactor': 'compactor', 'etcher': 'etcher',
           'solar_panel': 'solar', 'resonance_generator': 'resonance', 'growth_accelerator': 'accelerator', 'laser_drill': 'drill'}
