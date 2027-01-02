"""What the wiki says about each block and item. Recipes, uses, names and pictures come from the mod itself."""

# Sections of the list on the left, and of the overview.
GROUPS = ['Power', 'Machines', 'Network', 'Storage', 'Terminals', 'Moving items', 'Autocrafting', 'Upgrade cards', 'The far end', 'Pocket realm', 'Tools', 'Building blocks', 'Steam and fluids', 'Frames and hull', 'Crystals', 'Templates and circuits', 'Chips and cores', 'Dense matter', 'Metals and plates', 'Dusts', 'Parts', 'Sap and food', 'Found in the world']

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
     'Placed in the world it passes power on, so a row of frames is an early cable. Network cable does the same and is thinner.'],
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
add('Crystals', 'nexite_crystal', 'Made in water. It carries the network.',
    ['Drop a charged crystal, redstone and an amethyst shard into water together. You get 2.'], [], ['water-mixing'], ['crystals'])
add('Crystals', 'nexite_pearl', 'An ender pearl grown over with nexite.', ['It links singularities into pairs. Save a few, because the far end of the mod will need them.'], [], [], ['crystals', 'dense-matter-guide'])

add('Templates and circuits', 'strange_circuit', 'Alien electronics from a crashed spacecraft.',
    ['Each chest and barrel in a wreck has 1 to 3. With a block of steel in the etcher it becomes any template you pick.'], [('Found in', 'Crashed spacecraft')], [], ['chips', 'finding-things'])
for kind, use, material in (('signal', 'everyday devices', 'gold plates'), ('memory', 'storage', 'novium crystals'), ('quantum', 'late machines', 'diamonds')):
    add('Templates and circuits', kind + '_template', f'Shapes {material} into {kind} circuits. It is never used up.',
        ['Keep it in the top slot of an etcher. You find templates in wrecks, make them from strange circuits, or copy one you have with a block of steel.'], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
    add('Templates and circuits', kind + '_circuit', f'Half of a {kind} chip.', ['Join it to a silicon wafer with redstone in an etcher.'], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
    add('Chips and cores', kind + '_chip', f'The chip for {use}.',
        {'signal': ['You need it for drive bays, terminals, stock displays and most other network devices, and for sender and receiver cores.'],
         'memory': ['You need it for storage cores, which go into cells, for the crafting terminal, and for upgrade cards, level sensors and the mainframe.'],
         'quantum': ['You need one for each Nexus core, for the two largest storage cores, the transfer port, the blueprint and machine terminals and mainframe processors, and 2 for a laser drill. Later it is also for wormholes and the pocket realm.']}[kind], [], ['chip-line'] if kind == 'signal' else [], ['chips'])
add('Templates and circuits', 'wafer_template', 'Cuts silicon into wafers. It is never used up.', ['You need this one first, because every chip starts with a wafer.'], [], [], ['chips'])
add('Chips and cores', 'silicon', 'Smelted from novium dust or nether quartz dust.', ['Quartz is the easy way if you have been to the Nether.'], [], [], ['chips'])
add('Chips and cores', 'silicon_wafer', 'The base of every chip.', ['One silicon makes one wafer, and every chip takes one.'], [], ['chip-line'], ['chips'])
add('Chips and cores', 'sender_core', 'Sends things out of the network.', ['Each terminal, exporter, interface and fabricator takes one.'], [], [], ['chips'])
add('Chips and cores', 'receiver_core', 'Brings things into the network.', ['Each terminal, importer, interface and fabricator takes one.'], [], [], ['chips'])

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
add('Sap and food', 'rubber', 'Smelted sap.', ['Nothing uses it yet. Keep some for later parts of the mod.'], [], [], ['coming-next'])
add('Sap and food', 'flour', 'Crushed wheat.', ['One wheat makes one flour, and it bakes straight into a bread. That is one wheat for each bread instead of three.'], [], [], [])
add('Sap and food', 'dough', 'Two flour and a sugar make three.', ['Each one bakes into a whole bread, so two wheat and a sugar make three.'], [], [], [])

# ---- the network
add('Network', 'network_cable', 'Joins machines, batteries and everything in a network.',
    ['It carries power and items at once, and joins every block of this mod that it touches. So it also works as a plain power cable between machines.',
     'Dye it to keep two cables apart. Two different colours never join, and a plain cable joins all of them.'],
    [('Channels', '8'), ('One recipe', '4 cables')], ['cable-power', 'first-network'], ['network', 'power'])
COLOURS = {c: c.replace('_', ' ') for c in 'white light_gray gray black brown red orange yellow lime green cyan light_blue blue purple magenta pink'.split()}
for c, word in COLOURS.items():
    add('Network', f'{c}_network_cable', f'Network cable in {word}. It joins plain cable and its own colour.',
        ['Run it next to a cable of another colour, and the two stay apart.'], [('Channels', '8'), ('One recipe', '8 cables and a dye')], ['coloured-branches'], ['network'])
add('Network', 'smart_cable', 'Shows with its lights how full it is.',
    ['It does the same as a network cable. The more of its 8 channels are in use, the more lights are on.'], [('Channels', '8')], ['coloured-branches'], ['network'])
add('Network', 'dense_cable', 'A thick cable with 32 channels.',
    ['Run it from the core through your base, and branch off in normal cable. It has lights like the smart cable.'], [('Channels', '32')], ['large-network', 'coloured-branches'], ['network'])
add('Network', 'power_link', 'Shares power between two networks, and nothing else.',
    ['Put it between two cables. Power crosses it, but items, channels and the core don’t.', 'Use it when two bases with a core each run on the same generators.'], [('Channels', 'None')], [], ['network'])
add('Network', 'cable_anchor', 'Keeps one side of a cable from joining.',
    ['Click the side of a cable with it. That side no longer joins what is next to it. Break the cable to get it back.'], [('One recipe', '3 anchors')], [], ['network'])
add('Network', 'cover_panel', 'Hides a cable inside a block of your choice.',
    ['Craft 4 anchors around any full block, and the panels look like that block. Use one on a cable, and it looks and feels like the block.', 'The cable inside still works and still joins what is next to it.'], [('One recipe', '4 panels')], [], ['network'])
add('Network', 'power_inlet', 'Where a network gets its power.',
    ['Put it against a generator, battery or anything that passes power on. Its screen shows the state of the whole network: power, channels, the size of the core and every device.',
     'It keeps enough power for a short break. It also takes power from other Fabric technology mods that share energy.'],
    [('Holds', '50,000 NV'), ('Channel', 'Uses none')], ['first-network'], ['network'])
add('Network', 'nexus_core', 'The heart of a large network.',
    ['A network without a core supports 8 devices. With one it has no limit, only the limits of its cables.',
     'One block is enough to start. Build a solid cube of 3, 5 or 7 blocks each way, and it joins into one reactor with an eye on every side. A larger core has more room for cables around it.',
     'All core blocks of a network have to touch. Two separate cores switch it off.'],
    [('Uses', '3 NV/t for each block'), ('Largest', '7 by 7 by 7'), ('Gives each cable', '8 channels, or 32 when dense')], ['large-network'], ['network'])
add('Network', 'light_panel', 'A flat lamp that runs on the network.',
    ['It goes on any side of a cable. It is also the first part of every terminal.'], [('Uses', '1 NV/t'), ('Channel', 'Uses none')], [], ['network'])

# ---- storage
add('Storage', 'drive_bay', 'Holds 10 cells, and gives the network what is in them.',
    ['Each cell shows a light on the front. Green means there is room, amber that it is filling up, and red that it is full.',
     'Drives side by side join into one rack, and pass the network on to each other.',
     'The number in the corner of its screen is its priority. New items go into the drive with the highest one first.'],
    [('Holds', '10 cells'), ('Uses', '5 NV/t'), ('Channel', 'Uses one')], ['first-network', 'large-network'], ['storage-guide'])
add('Storage', 'cell_chest', 'One cell with its own terminal, for a small base.',
    ['Put a cell in it, and you see what is inside. It works alone without power, or as part of a network.'], [('Holds', '1 cell'), ('Uses', '3 NV/t in a network')], [], ['storage-guide'])
add('Storage', 'transfer_port', 'Moves everything between cells and the network.',
    ['Put up to 6 cells on the left. It empties them into the network and puts them on the right. The button turns it around, to fill cells instead.',
     'Use it when you move to larger cells, or to carry a whole store to another base.'], [('Speed', '1,024 items a tick'), ('Uses', '10 NV/t')], [], ['storage-guide'])
add('Storage', 'cell_workbench', 'Decides what may go into a cell.',
    ['Put a cell in, and click the list with the items you want. The first button switches between “only these go in” and “these stay out”. The book copies the list from what is in the cell, and the bucket clears it.',
     'Give cobblestone its own cell, and it never fills up the others.'], [('List', '18 items or fluids')], [], ['storage-guide'])
add('Storage', 'hull_chest', 'A chest with twice the room, in white hull.', ['It also becomes the cell chest.'], [('Holds', '54 stacks')], [], ['storage-guide'])
add('Storage', 'hull_tank', 'A tank for four times as much.', ['It stacks and works like the normal tank, but the two kinds don’t join.'], [('Holds', '32 buckets')], [], ['fluids'])
add('Storage', 'cell_shell', 'The case of an item cell.', ['Put a storage core in it to make a cell. Sneak and right-click with an empty cell to get both parts back.'] , [], [], ['storage-guide'])
add('Storage', 'fluid_cell_shell', 'The case of a fluid cell.', ['Put a storage core in it to make a cell for water, lava and other fluids.'], [], [], ['storage-guide'])
SIZES = (1, 4, 16, 64, 256)
for i, size in enumerate(SIZES):
    made = 'Novium crystals, redstone and a memory chip make the first one.' if not i else f'Three {SIZES[i - 1]}k storage cores and a {"quantum" if size > 16 else "signal"} chip make one.'
    add('Storage', f'storage_core_{size}k', 'The part of a cell that remembers.' if not i else f'Remembers four times as much as the {SIZES[i - 1]}k core.', [made], [], [], ['storage-guide'])
    add('Storage', f'item_cell_{size}k', f'Holds {size * 8192:,} items, of up to 63 kinds.',
        ['It works in a drive bay or a cell chest. What is in it stays in it when you take it out.'], [('Holds', f'{size * 8192:,} items'), ('Same as', f'{size * 128:,} stacks of 64'), ('Kinds', '63 at most')], [], ['storage-guide'])
    add('Storage', f'fluid_cell_{size}k', f'Holds {size * 1024:,} buckets of fluids.',
        ['It works in a drive bay or a cell chest. In a terminal, hold a bucket and click to fill or empty it.'], [('Holds', f'{size * 1024:,} buckets'), ('Kinds', '63 at most')], [], ['storage-guide'])
    add('Storage', f'portable_cell_{size}k', f'A {size}k item cell with its own screen, for your pocket.',
        ['Use it in your hand to open it. Every time you move something, it uses a little power. Charge it in a charger.'], [('Holds', f'{size * 8192:,} items'), ('Power', '20,000 NV'), ('Each move', '20 NV')], [], ['storage-guide'])

# ---- terminals
add('Terminals', 'nexus_terminal', 'Shows everything in the network in one list.',
    ['Click an item to take a stack, right-click for half of it, and shift-click to put it straight into your pockets. Click the list with something in your hand to store it.',
     'Type to search. Start with @ to search for a mod. The buttons on the left sort the list and switch between items and fluids.'], [('Uses', '2 NV/t'), ('Channel', 'Uses one')], ['first-network'], ['storage-guide'])
add('Terminals', 'crafting_terminal', 'A terminal with a crafting grid that refills itself.',
    ['After you craft something, the grid takes the same items from the network again. Shift-click the result to make as many as fit.',
     'With Roughly Enough Items, the plus button on a recipe fills the grid from the network. When you close the screen, what is in the grid goes back.'], [('Uses', '2 NV/t'), ('Channel', 'Uses one')], ['large-network'], ['storage-guide'])
add('Terminals', 'stock_display', 'Shows how much you have of one thing, on the wall.',
    ['Use an item on it to choose what it shows. Then use it with an empty hand to take one, or hit it with a stack in your hand to store that.'], [('Uses', '1 NV/t'), ('Channel', 'Uses one')], [], ['storage-guide'])

# ---- moving items
ARM = 'It sits on a cable and works on the block in front of it.'
add('Moving items', 'importer', 'Takes things out of a chest or machine, into the network.',
    [ARM + ' From a machine it only takes what is finished.', 'With an empty list it takes everything. Put things in the list, and it takes only those. An invert card turns that around.', 'It moves fluids too, when it faces a tank.'],
    [('Speed', '16 items a second'), ('With 4 speed cards', '256 a second'), ('Uses', '2 NV/t'), ('Channel', 'Uses one'), ('Cards', '4')], ['furnace-loop'], ['moving-items'])
add('Moving items', 'exporter', 'Puts things from the network into a chest or machine.',
    [ARM + ' It only sends what is in its list, so an empty list does nothing.', 'With a crafting card, it also orders what you have run out of.'],
    [('Speed', '16 items a second'), ('With 4 speed cards', '256 a second'), ('Uses', '2 NV/t'), ('Channel', 'Uses one'), ('Cards', '4')], ['furnace-loop'], ['moving-items'])
add('Moving items', 'storage_link', 'Makes a chest or tank part of the network.',
    [ARM + ' What is in that chest shows up in every terminal, without moving.', 'The button chooses whether the network may store and take, only take, or only store. With a higher priority, the chest fills up before your drives do.'],
    [('Uses', '2 NV/t'), ('Channel', 'Uses one'), ('Cards', '4')], [], ['moving-items'])
add('Moving items', 'interface', 'A block that keeps a small stock for everything around it.',
    ['Put what you want in the upper row, and the network keeps the lower row filled with it. Hoppers and pipes can take it from there.', 'It works the other way too: whatever a hopper puts in goes into the network. Put it in a crafting grid to make it flat, and again to make it a block.'],
    [('Holds', '9 stacks'), ('Uses', '3 NV/t'), ('Channel', 'Uses one'), ('Cards', '1')], [], ['moving-items'])
add('Moving items', 'interface_panel', 'The interface as a flat panel for the side of a cable.', ['It does the same, but only for the block in front of it.'],
    [('Holds', '9 stacks'), ('Uses', '3 NV/t'), ('Channel', 'Uses one')], [], ['moving-items'])
add('Moving items', 'breaker_panel', 'Breaks the block in front of it and keeps what drops.',
    ['Point it at a growing crystal or a cobblestone generator, and the drops go straight into the network. With a list, it breaks only those blocks.'],
    [('Uses', '2 NV/t, and 50 NV for each block'), ('Channel', 'Uses one'), ('Cards', '3')], [], ['moving-items'])
add('Moving items', 'placer_panel', 'Places blocks from the network in front of it.',
    ['List what it may place. The button lets it drop items on the ground instead, for mixing in water.'],
    [('Uses', '2 NV/t, and 20 NV for each block'), ('Channel', 'Uses one'), ('Cards', '3')], [], ['moving-items'])
add('Moving items', 'level_sensor', 'A redstone torch that watches how much you have.',
    ['Choose an item and an amount. It gives a signal when you have at least that much, or less than that. It can also watch stored power.', 'With a crafting card, it orders what is missing by itself, so you always have that amount.'],
    [('Uses', '1 NV/t'), ('Channel', 'Uses one'), ('Cards', '1')], [], ['moving-items', 'autocrafting'])
add('Moving items', 'switch_cable', 'A cable that redstone opens and closes.',
    ['Without a signal it joins. With a signal it is cut, and everything behind it is off. Use an empty hand on it to swap the two.', 'Use it to switch off a part of your base that you don’t need all the time.'], [('Channels', '8')], [], ['moving-items', 'network'])

# ---- autocrafting
add('Autocrafting', 'blueprint', 'One recipe, written down for the network.',
    ['Write it in a blueprint terminal, and put it in a dispatcher. Point at it to see what it makes and needs.', 'Sneak and use a written one to wipe it.'], [('One recipe', '2 blueprints')], ['first-crafting'], ['autocrafting'])
add('Autocrafting', 'blueprint_terminal', 'A crafting terminal where you write blueprints.',
    ['Choose the kind of recipe at the top: crafting, machine, smithing or stonecutting. Click items into the grid, which doesn’t use them up, and press Write.', 'With Roughly Enough Items, the plus button on a recipe fills it in for you. For a machine recipe, middle-click an item to change the amount.'],
    [('Uses', '2 NV/t'), ('Channel', 'Uses one')], ['first-crafting'], ['autocrafting'])
add('Autocrafting', 'dispatcher', 'Holds blueprints, and hands out the ingredients.',
    ['It sends them to the fabricators and machines that touch it, and takes their results back. Put fabricators on all its free sides to work faster.', 'The first button decides when it sends the next ones: when the inputs are empty, when the results are back, or right away.'],
    [('Holds', '9 blueprints'), ('Uses', '3 NV/t'), ('Channel', 'Uses one')], ['first-crafting', 'machine-crafting'], ['autocrafting'])
add('Autocrafting', 'fabricator', 'Puts things together like a crafting table.',
    ['It gets its work from a dispatcher, and you can watch it through the glass. It gets its power from the network, and uses no channel.', 'You can also give it one blueprint of its own and fill it with hoppers. Then it works without any network jobs.'],
    [('One craft', '1 second, or 1 tick with 5 speed cards'), ('Uses', '100 NV for each craft'), ('Cards', '5')], ['first-crafting'], ['autocrafting'])
add('Autocrafting', 'mainframe_unit', 'The plain block of a mainframe.',
    ['It has no memory, so use it to fill up the box. All other mainframe blocks are made from it.'], [('Uses', '2 NV/t')], ['large-mainframe'], ['autocrafting'])
for size in SIZES:
    add('Autocrafting', f'mainframe_memory_{size}k', f'Lets a mainframe take jobs of up to {size * 1024:,} items.',
        ['Everything in a job counts: what goes in, what is made on the way and what comes out. Memory blocks in one mainframe add up.'] + (['One of these alone is already a mainframe.'] if size == 1 else []),
        [('Memory', f'{size * 1024:,} items'), ('Uses', '2 NV/t')], ['first-crafting', 'machine-crafting'] if size == 1 else ['large-mainframe'], ['autocrafting'])
add('Autocrafting', 'mainframe_processor', 'Lets a mainframe send out more at the same time.',
    ['Each one adds one more send. It only helps when you also have more fabricators or machines.'], [('Uses', '2 NV/t')], ['large-mainframe'], ['autocrafting'])
add('Autocrafting', 'mainframe_monitor', 'Shows what the mainframe is making, and how far it is.', ['Put it in the front of the box.'], [('Uses', '2 NV/t')], ['large-mainframe'], ['autocrafting'])
add('Autocrafting', 'machine_terminal', 'Shows every dispatcher in the network, with its blueprints.',
    ['Put new blueprints in from here, and you never have to crawl behind your machines. Type to search for a recipe.'], [('Uses', '2 NV/t'), ('Channel', 'Uses one')], [], ['autocrafting'])

# ---- cards
add('Upgrade cards', 'blank_card', 'Every card starts as this one.', ['Craft it together with one more thing to get the card you want.'], [('One recipe', '2 cards')], [], ['cards'])
for name, line, text, fits in (
    ('redstone_card', 'Lets redstone switch a device.', 'After that, a button in the screen chooses between always, with a signal and without one.', 'Importer, exporter, breaker, placer'),
    ('filter_size_card', 'Adds a row of 9 to a list.', 'A device takes up to two of them, for 27 places in all.', 'Importer, exporter, storage link, breaker, placer'),
    ('speed_card', 'Makes things work faster.', 'In an importer or exporter, each one doubles the speed. In a machine, each one adds the speed of one more machine, and uses more power for each item.', 'Machines, fabricator, importer, exporter, breaker, placer'),
    ('power_card', 'Makes a machine use less power.', 'In a machine, each one saves a fifth of its power.', 'Machines, fabricator'),
    ('match_any_card', 'Ignores damage, enchantments and names.', 'Put one iron sword in the list, and it stands for every iron sword.', 'Importer, exporter, storage link, level sensor, cells'),
    ('invert_card', 'Turns a list around.', 'The device then takes everything except what is in the list.', 'Importer, storage link, breaker'),
    ('crafting_card', 'Orders what has run out.', 'The network has to know a blueprint for it, and needs a free mainframe.', 'Exporter, interface, placer, level sensor'),
    ('even_split_card', 'Gives every kind in a cell the same room.', 'So one kind, such as cobblestone, can’t fill the whole cell. Put it in with a cell workbench.', 'Cells'),
    ('overflow_card', 'Deletes what no longer fits in a cell.', 'Give the cell a list first. Only the kinds that are in it are deleted, so a farm never stops. Put it in with a cell workbench.', 'Cells, storage link')):
    add('Upgrade cards', name, line, [text], [('Fits in', fits)], [], ['cards'])
add('Upgrade cards', 'terminal_filter_card', 'Shows only some things in a terminal.', ['Choose what is on it in a cell workbench, as you would for a cell. Then put it in the slot beside a terminal.'], [('Fits in', 'Terminals')], [], ['cards'])
add('Upgrade cards', 'settings_card', 'Copies the settings of one device to others.', ['Sneak and use it on a device to copy its list and buttons. Use it on others of the same kind to paste them.'], [], [], ['cards'])

# ---- the far end
add('The far end', 'wormhole_link', 'Two of them carry a whole cable through solid walls.',
    ['Put both on the same network, each on a cable. Copy one with a settings card and use the card on the other, and they are linked.',
     'In the screen you choose what goes through: items, fluid, power, redstone, light or the network’s own channels. Redstone and light only go one way, and a button swaps it.'],
    [('Channels', '32 through one pair'), ('Uses', '4 NV/t each'), ('One recipe', '2 links')], ['wormhole'], ['far-end'])
add('The far end', 'wireless_beacon', 'Lets wireless terminals into its network.',
    ['Use a wireless terminal on it once to link them. After that the terminal works anywhere in range.', 'Put wireless boosters in it to reach further.'],
    [('Range', '16 blocks, and 8 more for each booster'), ('Uses', '5 NV/t'), ('Channel', 'Uses one')], [], ['far-end'])
add('The far end', 'wireless_receiver', 'The part that lets things talk without a cable.', ['It goes into the beacon and every wireless terminal.'], [], [], ['far-end'])
add('The far end', 'wireless_booster', 'Makes a wireless beacon reach 8 blocks further.', ['Put them in the beacon’s slot.'], [('One recipe', '2 boosters')], [], ['far-end'])
for name, title in (('nexus', 'nexus terminal'), ('crafting', 'crafting terminal'), ('blueprint', 'blueprint terminal'), ('machine', 'machine terminal')):
    add('The far end', f'wireless_{name}_terminal', f'A {title} that you carry with you.',
        ['Use it on a wireless beacon to link it. Charge it in a charger.'], [('Holds', '100,000 NV'), ('Opening it', '100 NV'), ('Moving something', '20 NV')], [], ['far-end'])
add('The far end', 'space_port', 'Swaps a whole room with what is in a space cell.',
    ['Mark the room with a space pylon in each of its 8 corners, and put the port against one of them. Put a space cell in, and press Swap room.',
     'Everything inside goes into the cell, animals and you included. What was in the cell comes out. A cell with a room in it only fits a place of the same size.'],
    [('Largest room', '32 blocks each way'), ('Uses', '5 NV/t'), ('One swap', '1,000 NV, and 2 NV for each block of space')], ['space-folder'], ['far-end'])
add('The far end', 'space_pylon', 'Marks a corner of the room that a space port swaps.', ['You need 8, one for each corner of a box.'], [('One recipe', '4 pylons')], ['space-folder'], ['far-end'])
for size in (4, 16, 32):
    add('The far end', f'space_cell_{size}', f'Holds a room of up to {size} blocks each way.', ['Put it in a space port. It keeps the room inside when you carry it around.'], [('Room', f'{size} x {size} x {size} at most')], ['space-folder'], ['far-end'])
add('The far end', 'chunk_anchor', 'Keeps your base running while you are away.',
    ['It keeps every chunk running that its network has a cable or device in, also when nobody is near. Its screen shows which ones. A machine in a chunk without any cable still stops.', 'Each player can have 4 of them. A game rule changes that.'],
    [('Reaches', '3 chunks each way from the anchor'), ('Uses', '60 NV/t')], [], ['far-end'])
add('The far end', 'quantum_gate', 'A ring of these joins two networks, even in two dimensions.',
    ['Build an upright ring of 5 by 5 with an empty middle, which takes 16 blocks. Build a second one somewhere else. Then put one half of a pair of linked singularities in each.',
     'While both have power and the other side is loaded, the two networks share everything that is stored. You can walk through too, and a button turns that off.'],
    [('Ring', '16 blocks'), ('Uses', '200 NV/t while open, 2 NV/t while closed'), ('Channel', 'One for the whole ring')], ['gate'], ['far-end'])
add('The far end', 'starforge', 'Lights a small star, and makes more power than anything else.',
    ['It stands in a ring of star rings, 15 blocks across. Press the button on the left of its screen to see where they go. Keep the middle free.',
     'To light it, charge it from your batteries and give it a singularity. Then it burns dense matter and crystals. The Feed buttons set how fast.'],
    [('Makes', 'About 19,000 NV/t with feed 3'), ('To light it', '1,000,000 NV and 1 singularity'), ('Ring', '39 star rings'), ('Hot enough', 'It also makes dense matter')], [], ['starforge-guide'])
add('The far end', 'star_ring', 'The ring that holds a star in place.', ['A Starforge needs 39 of them. If one goes missing, the star goes out.'], [('One recipe', '4 rings')], [], ['starforge-guide'])

# ---- the pocket realm
add('Pocket realm', 'quantum_ring', 'Takes you into your own pocket realm, and back.',
    ['Use it, and you are in a small room that is only yours. Use it again and you are back where you stood.',
     'Sneak and use it to choose a friend’s realm that you may enter. With the quality of life mod you can wear it in the ring slot and press V.'],
    [('Wait between uses', '2 seconds')], [], ['pocket-realm'])
add('Pocket realm', 'realm_console', 'Where you make your realm bigger, and choose who may come in.',
    ['Every realm has one from the start. Put a realm expansion in it and press Expand. You can also change the colour and the light of the walls there, and invite players by name.'],
    [('Guests', 'Up to 16')], [], ['pocket-realm'])
for size, more in ((17, 'The first step up from 9 blocks.'), (33, 'Enough room for a Starforge.'), (65, 'The biggest there is.')):
    add('Pocket realm', f'realm_expansion_{size}', f'Makes your realm {size} blocks wide.', [f'Put it in the realm console. {more} Everything that is already inside stays where it is, and you have to use the sizes in order.'], [('Room', f'{size} blocks wide')], [], ['pocket-realm'])
add('Pocket realm', 'quantum_connector', 'Takes power from one place and gives it out in any other.',
    ['You get two that belong together. Put one against a battery and the other against what needs power, in any dimension.',
     'Keep one in your pocket realm with your generators, and carry the other. Pick it up and place it again, and it stays linked. A button swaps which end takes power in.'],
    [('Carries', '2,000 NV/t, and 2,000 more for each upgrade'), ('Holds', '1,000,000 NV'), ('One recipe', 'A pair')], [], ['pocket-realm'])
add('Pocket realm', 'connector_upgrade', 'Lets a pair of connectors carry 2,000 NV/t more.', ['Put it in either end. Upgrades in both ends count.'], [], [], ['pocket-realm'])
add('Pocket realm', 'realm_wall', 'The walls of every pocket realm.', ['You can’t break or craft it. Change its colour and light at the realm console.'], [], [], ['pocket-realm'])
add('Pocket realm', 'return_pad', 'Takes you home from a pocket realm.', ['There is one in every realm, in case you lose your ring.'], [], [], ['pocket-realm'])
add('The far end', 'gate_surface', 'The shimmer inside an open quantum gate.', ['Walk into it to come out of the other gate. It is there by itself while the gate is open.'], [], [], ['far-end'])

# ---- tools
add('Tools', 'guide_tablet', 'This wiki, inside the game.', ['You get one when you first join a world. Use it on any of our blocks to open that block’s page.'], [], [], ['tools-guide'])
add('Tools', 'wrench', 'Turns our blocks, and picks them up at once.', ['Use it on a block to turn it. Sneak and use it to take the block into your inventory, without breaking anything else.'], [], [], ['tools-guide'])
add('Tools', 'network_scanner', 'Tells you what is wrong with a network.',
    ['Use it on any cable or device. You see the power, the channels and every kind of device, and how many are off.', 'The ones that are off light up red through walls.'], [('Shows', 'Up to 64 broken devices')], [], ['tools-guide', 'when-it-stops'])
add('Tools', 'color_sprayer', 'Colours cables and building blocks.',
    ['It uses dye from your inventory. Sneak and use it to choose the next colour that you have, or to clean.', 'It works on our cables, and on wool, carpet, concrete, terracotta, glass, candles and shulker boxes.'], [('One dye', '8 blocks')], [], ['tools-guide'])
add('Tools', 'heat_tool', 'Melts, smelts, lights and freezes blocks.',
    ['Hot: it smelts the block you point at, melts ice, turns obsidian to lava and lights fires. Cold: it turns water to ice and lava to obsidian.', 'Sneak and use it in the air to swap between the two.'], [('Holds', '100,000 NV'), ('One use', '500 NV')], [], ['tools-guide'])
add('Tools', 'charged_staff', 'Hits much harder while it has power.', ['Charge it in a charger. Without power it is only a stick.'], [('Holds', '100,000 NV'), ('One hit', '1,000 NV'), ('Extra damage', '9')], [], ['tools-guide'])
add('Tools', 'rail_cannon', 'Shoots dense matter a long way.', ['Keep dense matter or metal nuggets in your inventory. Dense matter hits hardest.'], [('Range', '64 blocks'), ('Damage', '24 with dense matter, 9 with a nugget')], [], ['tools-guide'])
add('Tools', 'engraver', 'Writes names on name plates.', ['Use it to open its screen. Put a steel plate in, type a name and take the name plate out.'], [], [], ['tools-guide'])
add('Tools', 'name_plate', 'Gives a machine or an animal a name.', ['Use it on a machine, and its screen and the machine terminal show the name. Use it on an animal like a name tag.', 'A machine forgets its name when you break it.'], [], [], ['tools-guide'])
add('Tools', 'drone_dock', 'Its drone fixes cables and brings you what runs out.',
    ['It remembers every cable of its network. When one is blown up, the drone takes a new one from the network and puts it back. Cables that you break yourself stay gone.',
     'Put things in its list, and the drone keeps that many on the player who placed the dock.'],
    [('Works within', '48 blocks'), ('Uses', '10 NV/t, and 500 NV for each trip'), ('Channel', 'Uses one')], ['drone-dock'], ['tools-guide'])
for kind, made, facts in (('novium', 'novium ingots', [('Uses', '900'), ('Mines like', 'Iron, but faster')]), ('nexite', 'nexite crystals', [('Uses', '1,800'), ('Mines like', 'Diamond, and a little faster')])):
    for tool, what in (('sword', 'A sword'), ('pickaxe', 'A pickaxe'), ('axe', 'An axe'), ('shovel', 'A shovel'), ('hoe', 'A hoe')):
        luck = '' if kind == 'novium' else (' It comes with Looting II.' if tool == 'sword' else ' It comes with Fortune II.')
        add('Tools', f'{kind}_{tool}', f'{what} made of {made}.', [('Between iron and diamond.' if kind == 'novium' else 'A little better than diamond.') + luck], facts, [], ['tools-guide'])

# ---- building blocks
for kind, look, base in (('hull', 'Pale grey', 'hull plating'), ('novium', 'Blue', 'novium blocks'), ('nexite', 'Purple', 'nexite blocks')):
    add('Building blocks', f'{kind}_bricks', f'{look} bricks made of {base}.', ['4 of them make 16 bricks. A stonecutter works too, and cuts every other shape.'], [], [], ['building'])
    add('Building blocks', f'{kind}_brick_stairs', f'{look} brick stairs.', [], [], [], ['building'])
    add('Building blocks', f'{kind}_brick_slab', f'A {look.lower()} brick slab.', [], [], [], ['building'])
    add('Building blocks', f'{kind}_brick_wall', f'A {look.lower()} brick wall.', [], [], [], ['building'])
    add('Building blocks', f'{kind}_pillar', f'A {look.lower()} pillar that you can lay on its side.', [], [], [], ['building'])
add('Building blocks', 'novium_block', '9 novium ingots in one block.', ['It turns back into 9 ingots. Use it to store them, or to make bricks.'], [], [], ['building'])
add('Building blocks', 'nexite_block', '9 nexite crystals in one block.', ['It turns back into 9 crystals. Use it to store them, or to make bricks.'], [], [], ['building'])
add('Building blocks', 'clear_glass', 'Glass without lines between the blocks.', ['Blocks next to each other join into one big window.'], [('One recipe', '8 blocks')], [], ['building'])
add('Building blocks', 'glowing_glass', 'Clear glass that gives light.', ['It joins up like clear glass.'], [('One recipe', '8 blocks')], [], ['building'])
add('Building blocks', 'light_fixture', 'A flat lamp for any wall, floor or ceiling.', ['A redstone signal turns it off.'], [('One recipe', '4 lamps')], [], ['building'])
add('Building blocks', 'sensor_light', 'A lamp that turns itself on when it gets dark.', ['It is on at night, and always where there is no sky. A redstone signal turns it off.'], [], [], ['building'])
add('Building blocks', 'tiny_explosive', 'A small charge that only breaks what is right beside it.', ['Light it with flint and steel or redstone. It stays where it is, so it is good for mining without a big hole.'], [('Fuse', '2 seconds'), ('One recipe', '4')], [], ['building'])

# Minecraft's own things that stand for a whole group in our recipes.
TAGS = {
    'bigfatmod:network_cables': 'bigfatmod:network_cable', 'minecraft:wool': 'minecraft:white_wool', 'c:player_workstations/crafting_tables': 'minecraft:crafting_table', 'c:chests/wooden': 'minecraft:chest',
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
    'realm_console': 'In every pocket realm', 'realm_wall': 'Around every pocket realm', 'return_pad': 'In every pocket realm', 'gate_surface': 'Inside an open quantum gate',
    'name_plate': 'Made in the screen of an engraver, from a steel plate',
}
SCREENS = {'fuel_generator': 'generator', 'crusher': 'crusher', 'alloy_smelter': 'smelter', 'electric_furnace': 'furnace', 'steam_turbine': 'turbine', 'large_battery': 'battery', 'small_battery': None,
           'boiler_casing': 'boiler', 'firebox': 'firebox', 'charger': 'charger', 'matter_compactor': 'compactor', 'etcher': 'etcher',
           'solar_panel': 'solar', 'resonance_generator': 'resonance', 'growth_accelerator': 'accelerator', 'laser_drill': 'drill',
           'nexus_terminal': 'terminal', 'crafting_terminal': 'crafting', 'cell_chest': 'cell_chest', 'drive_bay': 'drive', 'transfer_port': 'port', 'cell_workbench': 'workbench', 'power_inlet': 'network',
           'importer': 'importer', 'storage_link': 'storage_link', 'interface': 'interface', 'placer_panel': 'placer', 'level_sensor': 'sensor', 'blueprint_terminal': 'blueprints',
           'dispatcher': 'dispatcher', 'fabricator': 'fabricator', 'mainframe_unit': 'mainframe', 'machine_terminal': 'machine_terminal',
           'wormhole_link': 'wormhole', 'wireless_beacon': 'beacon', 'chunk_anchor': 'anchor', 'space_port': 'folder', 'quantum_gate': 'gate', 'starforge': 'starforge', 'quantum_connector': 'connector', 'realm_console': 'realm',
           'drone_dock': 'dock', 'network_scanner': 'scanner', 'engraver': 'engraver', 'guide_tablet': 'guide'}
# Screens that only the guides show.
MORE_SCREENS = ['plan', 'amount', 'jobs', 'machine_cards']
