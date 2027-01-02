// The guides. [[crusher]] is a link with an icon, {{layout:first-power}} a 3D layout, {{recipe:crusher}} its recipes.
const GUIDES = [
{id: 'getting-started', n: 'Getting started', i: 'fuel_generator', line: 'From an empty world to your first chip, in order.', body: `
<p class="lead">You need iron, copper, a little redstone and some flint. Everything else in the mod grows from four small machines.</p>
<h2>1. Build the first four machines</h2>
<p>Each of them starts with a [[basic_frame]]. Build the [[fuel_generator]] and [[crusher]] first, then the [[alloy_smelter]] and the [[plate_press]].</p>
<div class="note"><p><b>For all four you need</b> 39 iron, 28 copper, 6 redstone and 4 flint, and wood and cobblestone for two pistons.</p></div>
{{recipe:basic_frame}}
{{layout:first-power}}
<p>One fuel generator runs two crushers, or a crusher and a press. Add a second generator when you build more.</p>
<h2>2. Crush every ore</h2>
<p>An ore in the crusher gives 2 dust, and each dust smelts into an ingot. Do this from now on with iron, copper, gold and tin, and you get twice as much from every ore.</p>
<h2>3. Make bronze and steel</h2>
<p>Find [[tin_ore]] underground, most of it around height 30. Three copper and one tin in the alloy smelter make four [[bronze_ingot]]. One iron and two [[coal_dust]] make a [[steel_ingot]].</p>
<p>Press both into plates. Bronze plates lead to <a href="#steam">steam power</a>, and steel plates to the white hull that later machines need.</p>
<h2>4. Find a meteorite</h2>
<p>Make a [[meteor_compass]] and follow it to a crater. Bring an iron pickaxe, and one with silk touch if you have it. Take the [[novium_ore]], and every [[fine_seed_block]] and [[perfect_seed_block]] you can find. <a href="#finding-things">More on finding things.</a></p>
<h2>5. Build a machine hull</h2>
<p>One [[novium_ingot]] and four steel plates make 4 [[hull_plating]]. Four of those, four more steel plates and a block of redstone make a [[machine_hull]]. In all that is 8 steel and 1 novium for each hull.</p>
<p>Your first hull is best spent on an [[etcher]] for chips, or an [[electric_furnace]] if you have a lot to smelt.</p>
<h2>6. Grow crystals and make chips</h2>
<p>Put your seed blocks up at home and let <a href="#crystals">crystals</a> grow. Then look for a crashed spacecraft, which holds the templates for <a href="#chips">chips</a>.</p>
<p>The <a href="#progression">Progression</a> page lists every step with a tip, and you can tick them off.</p>`},

{id: 'how-it-fits', n: 'How it all fits together', i: 'machine_hull', line: 'Nine lines from raw material to finished part.', body: `
<p class="lead">Almost everything belongs to one of these lines. Click anything to see how it is made and what it is for.</p>
{{chains}}
<h2>Where the lines meet</h2>
<ul>
<li><b>Power</b> runs all of them. You start with fuel generators and move on to steam and solar panels.</li>
<li><b>Steel and novium</b> meet in the [[machine_hull]], which the etcher, electric furnace, matter compactor, large battery, solar panels and laser drill need.</li>
<li><b>Crystals and chips</b> meet in the etcher: novium crystals become memory circuits, and novium dust becomes silicon.</li>
<li><b>Nexite</b> becomes cable and the Nexus core, so it carries the whole <a href="#network">network</a>.</li>
</ul>`},

{id: 'power', n: 'Power', i: 'small_battery', line: 'How it moves, how much you need, and where to put things.', body: `
<p class="lead">Power is measured in NV. Blocks that touch share it, and network cable carries it further.</p>
<h2>The rules</h2>
<ul>
<li>A generator gives power to everything it touches, and to everything that touches that, and so on.</li>
<li>Power passes through generators, machines, batteries, pumps, [[basic_frame]], [[hull_plating]] and [[machine_hull]]. Other blocks stop it.</li>
<li>[[network_cable]] carries it too, wherever the cable joins. See <a href="#network">the network</a>.</li>
<li>It works in all six directions, so you can also stack machines.</li>
<li>Machines get power first. Batteries take what is left.</li>
<li>One group can have up to 4,096 blocks.</li>
</ul>
{{layout:power-around-corners}}
{{layout:cable-power}}
<h2>What makes it and what uses it</h2>
{{powerbars}}
<h2>Power for nothing</h2>
<p>[[solar_panel]] need open sky and a battery for the night. Over a whole day and night, an array makes about a third of what it makes at noon.</p>
{{layout:solar-field}}
<p>A [[resonance_generator]] works day and night, but only one in each group of connected blocks. To use a second one, keep a gap between the two groups.</p>
<h2>Good to know</h2>
<p>A machine only uses power while it works. The electric furnace uses 10 NV/t for each of its four lanes that is busy.</p>
<h2>How much do I need?</h2>
{{calculator}}
<h2>Batteries</h2>
<p>A battery helps when your machines work now and then. The generator keeps filling it, and the battery helps out when many machines run at once.</p>
{{layout:battery-tower}}
<p>A [[large_battery]] holds 2 million NV, as much as 20 small ones. Keep each tower to one kind, because small and large ones don’t join.</p>`},

{id: 'steam', n: 'Steam power', i: 'boiler_casing', line: 'Build a boiler, and get six times as much from your coal.', body: `
<p class="lead">A boiler with turbines takes more building than fuel generators, but one coal gives 384,000 NV instead of 64,000.</p>
<h2>Build it</h2>
{{layout:small-boiler}}
<h2>How big should it be?</h2>
<p>Each lit [[firebox]] makes steam for one [[steam_turbine]]. A taller boiler can use more fireboxes. This is the most that each size can do:</p>
<div class="scroll"><table><thead><tr><th>Height</th><th>Casings</th><th>Fireboxes</th><th>Turbines</th><th>Power</th></tr></thead><tbody>
<tr><td>2</td><td>18</td><td>2</td><td>2</td><td>240 NV/t</td></tr>
<tr><td>3</td><td>27</td><td>4</td><td>4</td><td>480 NV/t</td></tr>
<tr><td>4</td><td>36</td><td>6</td><td>6</td><td>720 NV/t</td></tr>
<tr><td>5</td><td>45</td><td>8</td><td>8</td><td>960 NV/t</td></tr></tbody></table></div>
<p>More fireboxes than that only waste fuel. For more power, build a second boiler with at least one block between the two, because casings that touch count as one boiler.</p>
<h2>Water</h2>
<p>One bucket of water becomes 20 buckets of steam, which keeps one turbine going for 50 seconds. Click the boiler with a water bucket, or let a [[pump]] do it.</p>
<div class="note"><p><b>The first start:</b> a pump needs power, and the turbines need steam. So pour in the first bucket by hand, or put a fuel generator or battery beside the pump.</p></div>
<h2>Good to know</h2>
<ul>
<li>Fireboxes only work directly under a casing. One in the middle of the 3 by 3 is hard to reach, so use the outer ones first.</li>
<li>When steam isn’t used, the fireboxes stop lighting new fuel. Nothing is wasted.</li>
<li>A turbine can be anywhere if you lead the steam there with [[fluid_pipe]].</li>
<li>The boiler itself doesn’t carry power. Connect turbines on two sides with frames.</li>
</ul>`},

{id: 'fluids', n: 'Pipes, pumps and tanks', i: 'pump', line: 'Move water and steam around.', body: `
<p class="lead">Pipes are only the way. Something has to push: a pump, or a boiler for its own steam.</p>
{{layout:pump-to-tank}}
<h2>The rules</h2>
<ul>
<li>A [[pump]] takes from the block behind it, and from everything that pipes behind it reach.</li>
<li>One block of still water is enough. It never runs dry, and the water stays where it is.</li>
<li>If a pump’s pipes lead to several places, they share the water evenly.</li>
<li>A pump moves 2 buckets a second. That is plenty for any boiler.</li>
<li>Pipes join everything beside them by themselves. Leave a block of space between two lines that should stay apart.</li>
<li>A [[valve]] sits in the line like a pipe. It turns to face the pipes beside it by itself, and so does a pump.</li>
</ul>
<h2>Tanks</h2>
<p>Each [[tank]] block holds 8 buckets, and a stack of them counts as one. Click with a bucket to fill or empty it. A comparator beside it tells you how full it is, so you can switch a pump off when it is full.</p>`},

{id: 'automation', n: 'Lines that run themselves', i: 'mc-hopper', line: 'Use hoppers to go from ore to ingot without you.', body: `
<p class="lead">Hoppers can feed a machine from any side, and a hopper underneath takes out what is finished.</p>
{{layout:ore-line}}
<h2>Two ways to get items out</h2>
<ul>
<li><b>A hopper under the machine.</b> It only takes finished items, never what is still waiting. This always works.</li>
<li><b>The chest button</b> on the left of the screen. The machine then pushes finished items into any chest, barrel or machine that touches it.</li>
</ul>
<p>A hopper or dropper that points into the machine is left alone, so finished items never go back into the line that feeds it.</p>
<h2>Machines side by side</h2>
<p>With the chest button on, a [[crusher]] right beside an [[electric_furnace]] hands its dust straight over. You don’t need anything in between, as long as you fill the crusher by hand.</p>
<h2>Turn it on and off</h2>
<p>The redstone button on the left of the screen has three settings: always work, only with a signal, or only without one. A comparator on a [[small_battery]] gives a stronger signal the fuller it is, so you can start a generator when the battery runs low.</p>`},

{id: 'network', n: 'The Nexus network', i: 'nexus_core', line: 'Cables, channels and the core.', body: `
<p class="lead">A network joins everything you own into one store. Cables link it, an inlet powers it, and a core lets it grow.</p>
<h2>Start small</h2>
<p>You need four things: a [[power_inlet]] against a generator, [[network_cable]], a [[drive_bay]] with a cell in it, and a [[nexus_terminal]].</p>
{{layout:first-network}}
<h2>Channels</h2>
<p>Every drive, terminal, display and port uses one channel. Inlets, lights and plain machines use none.</p>
<ul>
<li>Without a core, a network has 8 channels, and it doesn’t matter how the cables run.</li>
<li>With a [[nexus_core]], every cable that leaves the core has its own: 8 in normal and [[smart_cable]], and 32 in [[dense_cable]].</li>
<li>When a cable is full, the devices furthest down the line switch off. Their screen says “No channel free”.</li>
</ul>
<p>Don’t like counting? A <a href="#options">game rule</a> raises the limit or takes it away.</p>
<h2>The core</h2>
<p>One core block is enough. A solid cube of 3, 5 or 7 blocks each way turns into one reactor. It uses more power, and gives you more sides to run cables from.</p>
{{layout:large-network}}
<h2>Keeping cables apart</h2>
<ul>
<li><b>Colours:</b> cables of two different colours never join. Plain cable joins every colour.</li>
<li><b>[[cable_anchor]]:</b> click one side of a cable, and that side stays closed.</li>
<li><b>[[power_link]]:</b> joins two networks for power only.</li>
<li><b>[[cover_panel]]:</b> hides a cable in the wall.</li>
</ul>
{{layout:coloured-branches}}
<h2>See how it is doing</h2>
<figure><img class="screen" src="img/screen-network.png" alt="The power inlet’s screen with the power, channels, core size and devices of the network"><figcaption>Any power inlet or Nexus core shows the whole network.</figcaption></figure>`},

{id: 'storage-guide', n: 'Cells, drives and terminals', i: 'drive_bay', line: 'Put everything in one place, and find it again.', body: `
<p class="lead">Cells hold your things, drives hold the cells, and terminals show what is inside.</p>
<h2>Cells</h2>
<p>Each cell has two limits: how much it holds, and 63 kinds. So put tools and armour, which don’t stack, in a [[hull_chest]].</p>
<div class="scroll"><table class="stack"><thead><tr><th>Cell</th><th>Items</th><th>Or buckets</th></tr></thead><tbody>
<tr><td>[[item_cell_1k]]</td><td>8,192</td><td>1,024</td></tr>
<tr><td>[[item_cell_4k]]</td><td>32,768</td><td>4,096</td></tr>
<tr><td>[[item_cell_16k]]</td><td>131,072</td><td>16,384</td></tr>
<tr><td>[[item_cell_64k]]</td><td>524,288</td><td>65,536</td></tr>
<tr><td>[[item_cell_256k]]</td><td>2,097,152</td><td>262,144</td></tr></tbody></table></div>
<p>Three storage cores make one of the next size, so you never waste the small ones. Use a [[transfer_port]] to empty a cell before you replace it.</p>
<h2>Drives</h2>
<figure><img class="screen" src="img/screen-drive.png" alt="The drive bay’s screen with ten cells and how full each one is"><figcaption>How full each cell is, and how many kinds are in it.</figcaption></figure>
<p>Set the priority with the buttons on the left. To sort your things, make a list for a cell in the [[cell_workbench]], and give its drive a higher priority.</p>
<h2>Terminals</h2>
<figure><img class="screen" src="img/screen-crafting.png" alt="The crafting terminal with the list of stored items above a crafting grid"><figcaption>The crafting terminal. Its grid refills itself from the network.</figcaption></figure>
<table class="stack"><thead><tr><th>Do this</th><th>To get</th></tr></thead><tbody>
<tr><td>Click an item</td><td>A stack in your hand</td></tr>
<tr><td>Right-click an item</td><td>Half a stack</td></tr>
<tr><td>Shift-click an item</td><td>A stack in your pockets</td></tr>
<tr><td>Click the list with something in your hand</td><td>All of it stored, or one with a right-click</td></tr>
<tr><td>Right-click the list with a full bucket</td><td>The fluid stored</td></tr>
<tr><td>Click a fluid with an empty bucket</td><td>A full bucket</td></tr></tbody></table>
<h2>On the go</h2>
<p>A [[portable_cell_1k]] is a cell with its own screen. It runs on its own power, so charge it now and then. A [[cell_chest]] is the same for a small base, and needs no power at all.</p>`},

{id: 'moving-items', n: 'Moving items', i: 'importer', line: 'Importers, exporters, links and panels.', body: `
<p class="lead">A network only knows what is in its drives. These parts let it reach chests, machines and the world.</p>
<h2>Which one do I need?</h2>
<table class="stack"><thead><tr><th>I want to</th><th>Use</th></tr></thead><tbody>
<tr><td>Empty a chest or machine into the network</td><td>[[importer]]</td></tr>
<tr><td>Keep a chest or machine filled</td><td>[[exporter]]</td></tr>
<tr><td>See what is in a chest without moving it</td><td>[[storage_link]]</td></tr>
<tr><td>Give hoppers something to take from</td><td>[[interface]]</td></tr>
<tr><td>Break or place blocks</td><td>[[breaker_panel]] and [[placer_panel]]</td></tr>
<tr><td>Get a signal when something runs low</td><td>[[level_sensor]]</td></tr>
<tr><td>Switch off a part of the network</td><td>[[switch_cable]]</td></tr></tbody></table>
<p>All of these except the block interface go on the side of a cable. The flat end goes against the cable, and the front faces what it works on.</p>
<h2>A furnace that never stops</h2>
{{layout:furnace-loop}}
<p>The exporter keeps the furnace full, and the importer brings the ingots back. This works with every machine.</p>
<h2>The list</h2>
<figure><img class="screen" src="img/screen-importer.png" alt="The importer’s screen with iron and gold ingots in its list and four cards on the right"><figcaption>This importer only takes iron and gold ingots. The cards on the right make it faster.</figcaption></figure>
<ul>
<li>Click a place in the list with an item in your hand. The item stays in your hand.</li>
<li>An empty list means everything for an importer, storage link and breaker. An exporter and a placer do nothing until you list something.</li>
<li>The slots on the right are for <a href="#cards">upgrade cards</a>.</li>
</ul>
<h2>Keep an eye on your stock</h2>
<figure><img class="screen" src="img/screen-sensor.png" alt="The level sensor’s screen set to at least 64 coal dust"><figcaption>With a crafting card, this sensor always keeps 64 coal dust in stock.</figcaption></figure>`},

{id: 'autocrafting', n: 'Autocrafting', i: 'fabricator', line: 'Order something, and the network makes it.', body: `
<p class="lead">You write recipes down once. After that, you order the finished thing, and the network makes every part of it on the way.</p>
<h2>What you need</h2>
<ol>
<li>A [[blueprint_terminal]] to write <a href="#blueprint">blueprints</a>.</li>
<li>A [[dispatcher]] to hold them, with at least one [[fabricator]] against it.</li>
<li>A mainframe to keep track. One block of [[mainframe_memory_1k]] is enough.</li>
</ol>
{{layout:first-crafting}}
<h2>Write a blueprint</h2>
<figure><img class="screen" src="img/screen-blueprints.png" alt="The blueprint terminal with an axe in its grid and a stack of blank blueprints"><figcaption>Put blank blueprints at the top right, lay out the recipe and press Write.</figcaption></figure>
<p>Write one for each step. For a chest from logs, you need one for planks and one for the chest. Then put them all in the dispatcher.</p>
<h2>Order something</h2>
<p>Everything the network can make has a + in the terminal. Click it, or middle-click if you already have some, and say how many. You can type a sum, such as 3*64.</p>
<figure><img class="screen" src="img/screen-plan.png" alt="The crafting plan for 24 iron pickaxes as a tree of ingots, sticks, planks and logs"><figcaption>The plan shows every step. Green is in stock, blue will be made, and red is missing.</figcaption></figure>
<p>Press Start. The button with a monitor on the left of a terminal shows all jobs, and how long they still take.</p>
<h2>Use your machines</h2>
<p>A machine blueprint says what goes in and what comes out. Put the dispatcher against the machine, and switch on the machine’s chest button so that the result comes back.</p>
{{layout:machine-crafting}}
<h2>A larger mainframe</h2>
<ul>
<li>Build a solid box of mainframe blocks, in any size. It needs at least one block of memory.</li>
<li><b>Memory</b> decides how large a job can be.</li>
<li><b>[[mainframe_processor]]</b> lets it send out more at once.</li>
<li>Each mainframe does one job at a time. For two jobs, build two that don’t touch.</li>
</ul>
{{layout:large-mainframe}}
<h2>Always have some</h2>
<p>A [[level_sensor]] with a [[crafting_card]] orders by itself when you run low. That keeps a mainframe busy, so build a small one just for it, and set it to take jobs of crafting cards only.</p>`},

{id: 'cards', n: 'Upgrade cards', i: 'speed_card', line: 'What each card does, and where it fits.', body: `
<p class="lead">Cards go in the slots on the right of a screen. Cards for cells go in with the [[cell_workbench]].</p>
<table class="stack"><thead><tr><th>Card</th><th>What it does</th></tr></thead><tbody>
<tr><td>[[speed_card]]</td><td>Works faster</td></tr>
<tr><td>[[power_card]]</td><td>Uses less power</td></tr>
<tr><td>[[redstone_card]]</td><td>Lets redstone switch it</td></tr>
<tr><td>[[filter_size_card]]</td><td>Nine more places in the list</td></tr>
<tr><td>[[invert_card]]</td><td>Takes everything except what is listed</td></tr>
<tr><td>[[match_any_card]]</td><td>Ignores damage, enchantments and names</td></tr>
<tr><td>[[crafting_card]]</td><td>Orders what has run out</td></tr>
<tr><td>[[even_split_card]]</td><td>The same room for every kind in a cell</td></tr>
<tr><td>[[overflow_card]]</td><td>Deletes what no longer fits</td></tr></tbody></table>
<figure><img class="screen" src="img/screen-machine_cards.png" alt="The crusher’s screen with a speed card and a power card in the slots on the right"><figcaption>Machines take 3 cards.</figcaption></figure>
<h2>In a machine</h2>
<p>Three speed cards make a machine 4 times as fast. It then uses 7 times as much power each tick, so check your generators first. A power card saves a fifth.</p>
<h2>Two more</h2>
<ul>
<li><b>[[terminal_filter_card]]</b> goes beside a terminal, which then only shows what is on the card.</li>
<li><b>[[settings_card]]</b> copies the list and buttons from one device to the next.</li>
</ul>`},

{id: 'far-end', n: 'The far end', i: 'quantum_gate', line: 'Wormholes, gates, wireless terminals and folded rooms.', body: `
<p class="lead">Once you can make quantum chips, distance stops being a problem. Everything here needs a network with power.</p>
<h2>Through a wall: wormholes</h2>
<p>A pair of [[wormhole_link]] carries 32 channels, and items, fluid, power, redstone or light if you like. Put both on one network, copy one with a [[settings_card]] and use the card on the other.</p>
{{layout:wormhole}}
<h2>From your pocket: wireless terminals</h2>
<p>Put a [[wireless_beacon]] on a cable, and use a [[wireless_nexus_terminal]] on it once. It now opens anywhere within 16 blocks. Every [[wireless_booster]] in the beacon adds 8.</p>
<h2>Into another dimension: quantum gates</h2>
<p>Build two rings of 16 [[quantum_gate]] blocks. A [[linked_singularity]] comes as a pair: put one in each ring.</p>
{{layout:gate}}
<p>Each side needs its own power, and the other side has to be loaded. A [[chunk_anchor]] beside it takes care of that.</p>
<h2>A room in your hand: space cells</h2>
<p>The [[space_port]] swaps everything between 8 pylons with what is in a [[space_cell_4]] or a bigger cell. Use it to move a machine hall, or to have two rooms in the same place.</p>
{{layout:space-folder}}`},

{id: 'pocket-realm', n: 'The pocket realm', i: 'quantum_ring', line: 'A small world of your own that you carry with you.', body: `
<p class="lead">A [[quantum_ring]] takes you to a white room that only you can enter. Build your power in there, and take it with you.</p>
<h2>Getting in and out</h2>
<ol>
<li>Use the ring. You are in your realm, 9 blocks wide.</li>
<li>Use it again, and you are back where you stood. The [[return_pad]] does the same.</li>
<li>Sneak and use it to choose the realm of a friend who invited you.</li>
</ol>
<h2>Make it bigger</h2>
<p>Put a [[realm_expansion_17]] in the [[realm_console]], then a [[realm_expansion_33]], then a [[realm_expansion_65]]. What you built stays where it is.</p>
<figure><img class="screen" src="img/screen-realm.png" alt="The realm console with its size, wall colours, light and guests"><figcaption>The console also changes the walls and the light, and lets friends in.</figcaption></figure>
<h2>Power anywhere</h2>
<p>A pair of [[quantum_connector]] is expensive, and worth it. Put one against a battery in your realm. Carry the other one, and place it beside whatever needs power, in any dimension.</p>
<p>A pair carries 2,000 NV/t. Every [[connector_upgrade]] adds 2,000.</p>`},

{id: 'starforge-guide', n: 'Running a Starforge', i: 'starforge', line: 'Build a star, light it, and keep it calm.', body: `
<p class="lead">One [[starforge]] makes as much power as 160 steam turbines. It is the last machine of the mod.</p>
<h2>Build it</h2>
<ol>
<li>Place the Starforge with a lot of room behind it. The ring is 15 blocks across and lies flat.</li>
<li>Open it and press the button on the left. Sparks show where the 39 [[star_ring]] blocks go.</li>
<li>Keep the middle free, 5 blocks each way.</li>
<li>Put batteries against it. They charge it for the start, and take the power afterwards.</li>
</ol>
<h2>Light it</h2>
<p>It needs 1,000,000 NV and one [[singularity]]. Put fuel in first, or the star cools down and goes out.</p>
<table class="stack"><thead><tr><th>Fuel</th><th>Lasts, with feed 3</th></tr></thead><tbody>
<tr><td>[[dense_matter]]</td><td>50 seconds</td></tr>
<tr><td>[[nexite_crystal]]</td><td>12 seconds</td></tr>
<tr><td>[[charged_crystal]]</td><td>6 seconds</td></tr>
<tr><td>[[novium_crystal]]</td><td>3 seconds</td></tr></tbody></table>
<h2>Keep it calm</h2>
<p>More feed means more heat, and more heat means more power. Above 15,000 heat the ring field gets weaker. Below 20% field the star goes out.</p>
<ul>
<li><b>Feed 3</b> is steady: about 12,000 heat and 19,000 NV/t.</li>
<li><b>Feed 4</b> makes about 25,000 NV/t, and the field stays at 80%.</li>
<li><b>Feed 5</b> is only for a short time. Turn it down before the field fails.</li>
</ul>
<p>Above 10,000 heat the star makes new dense matter, about half of what it burns.</p>
<figure><img class="screen" src="img/screen-starforge.png" alt="The screen of the Starforge with heat, ring field and feed"><figcaption>Heat and ring field are the two bars to watch.</figcaption></figure>
<p>Normally a star that fails only goes out. With the game rule <code>bigfatmod:starforge_accidents</code> it explodes.</p>`},

{id: 'tools-guide', n: 'Tools and drones', i: 'wrench', line: 'What to carry, and what flies for you.', body: `
<p class="lead">Two tools help from the first day: the [[wrench]] and the [[guide_tablet]]. The rest make life easier later.</p>
<h2>For your network</h2>
<ul>
<li><b>[[wrench]]:</b> turns our blocks. Sneak to pick one up at once.</li>
<li><b>[[network_scanner]]:</b> use it on a cable when something doesn’t work. What is off lights up red through walls.</li>
<li><b>[[color_sprayer]]:</b> colours cables that are already there.</li>
<li><b>[[engraver]]:</b> makes a [[name_plate]], so you know which machine is which.</li>
</ul>
<figure><img class="screen" src="img/screen-scanner.png" alt="The network scanner showing a network without power"><figcaption>This network has no power, so both of its devices are off.</figcaption></figure>
<h2>For everything else</h2>
<p>The [[heat_tool]] and the [[charged_staff]] need power. Fill them in a [[charger]]. The [[rail_cannon]] only needs something to shoot.</p>
<h2>The drone</h2>
<p>A [[drone_dock]] sends out a drone when a cable is blown up, and puts it back with a cable from your network. It also brings you what is in its list, such as torches or food.</p>
{{layout:drone-dock}}`},

{id: 'building', n: 'Building blocks and the engineer', i: 'hull_bricks', line: 'Make your base look the part, and trade for parts.', body: `
<p class="lead">Three sets of bricks go with the machines: pale hull, blue novium and purple nexite.</p>
<h2>Bricks</h2>
<p>[[hull_bricks]], [[novium_bricks]] and [[nexite_bricks]] each have stairs, a slab, a wall and a pillar. A stonecutter cuts them all.</p>
<h2>Glass and light</h2>
<p>[[clear_glass]] and [[glowing_glass]] join into one big window. A [[light_fixture]] goes on any surface, and a [[sensor_light]] turns itself on at night.</p>
<h2>The engineer</h2>
<p>Put a [[cell_workbench]] near a villager without a job, and it becomes an engineer. It buys plates, steel, rubber and crystals, and sells dusts, silicon and crystals.</p>
<p>At the higher levels it sells chips. A master can have a [[quantum_chip]] or a [[worn_seed_block]], for a lot of emeralds.</p>
<h2>Small explosions</h2>
<p>A [[tiny_explosive]] breaks only what is right beside it.</p>`},

{id: 'crystals', n: 'Growing crystals', i: 'novium_crystal', line: 'Seed blocks, charging, and mixing in water.', body: `
<p class="lead">Novium crystals grow by themselves on seed blocks. They are the start of nexite and chips.</p>
{{layout:crystal-garden}}
<h2>Seed blocks wear out</h2>
<p>A seed block grows a step about once a minute, on a random side. About once in 24 steps it wears down. That is 6 full crystals, or 24 [[novium_crystal]], before you need to mend it.</p>
<div class="chain"><a class="slot" href="#perfect-seed-block" data-s="perfect_seed_block"></a> <span>never wears out</span></div>
<div class="chain"><a class="slot" data-s="fine_seed_block"></a><span class="arrow"></span><a class="slot" data-s="worn_seed_block"></a><span class="arrow"></span><a class="slot" data-s="spent_seed_block"></a> <span>grows nothing</span></div>
<p>More seed blocks side by side give you more crystals, but keep a gap so that they have room.</p>
<h2>Make them grow faster</h2>
<p>A [[growth_accelerator]] against a seed block makes its crystals grow about 8 times as fast. Every further one adds as much again. It takes up one side of the seed block, so leave some sides free for crystals.</p>
{{layout:fast-crystals}}
<p>It works the same way on crops and saplings. A single [[resonance_generator]] is enough to run one.</p>
<h2>Mix things in water</h2>
<p>A [[charged_crystal]] reacts with other items when they float together. It makes [[nexite_crystal]], and it mends seed blocks one step, up to fine.</p>
{{layout:water-mixing}}
{{recipe:nexite_crystal}}
{{recipe:fine_seed_block}}`},

{id: 'chips', n: 'Making chips', i: 'signal_chip', line: 'Templates, circuits, wafers, and a line that does it all.', body: `
<p class="lead">A chip is a circuit and a silicon wafer, joined with redstone. The etcher does every step.</p>
<h2>What goes into one chip</h2>
<ol>
<li><b>Silicon.</b> Crush novium crystals or nether quartz, and smelt the dust into [[silicon]].</li>
<li><b>Wafer.</b> Etch the silicon with the [[wafer_template]].</li>
<li><b>Circuit.</b> Etch the chip’s own material with its template.</li>
<li><b>Chip.</b> Etch the circuit, the wafer and redstone together.</li>
</ol>
<div class="scroll"><table class="stack"><thead><tr><th>Chip</th><th>Template</th><th>Material</th><th>For</th></tr></thead><tbody>
<tr><td>[[signal_chip]]</td><td>[[signal_template]]</td><td>[[gold_plate]]</td><td>Cores, drives, terminals and most network devices</td></tr>
<tr><td>[[memory_chip]]</td><td>[[memory_template]]</td><td>[[novium_crystal]]</td><td>Storage cores, crafting terminals</td></tr>
<tr><td>[[quantum_chip]]</td><td>[[quantum_template]]</td><td>[[mc-diamond]]</td><td>The [[nexus_core]], large storage cores, the [[laser_drill]]</td></tr></tbody></table></div>
<h2>Getting templates</h2>
<p>Wrecks sometimes hold one. If you are missing one, put a [[strange_circuit]] and a [[steel_block]] in the etcher, and click the third button on the left until it shows the template you want. Once you have one, you can copy it with another block of steel.</p>
<p>Templates are never used up, so one of each is enough for one etcher. Make copies when you build more.</p>
<h2>Let it run by itself</h2>
{{layout:chip-line}}
<p>For the other chips, change the template and put novium crystals or diamonds in the first hopper.</p>`},

{id: 'dense-matter-guide', n: 'Dense matter and singularities', i: 'singularity', line: 'What to do with all that cobblestone.', body: `
<p class="lead">The [[matter_compactor]] turns things you don’t want into the most expensive material in the mod.</p>
<div class="scroll"><table class="stack"><thead><tr><th>To get</th><th>You need</th><th>Items in all</th><th>Power in all</th></tr></thead><tbody>
<tr><td>[[dense_matter]]</td><td>256 of anything</td><td>256</td><td>2,560 NV</td></tr>
<tr><td>[[singularity]]</td><td>64 dense matter</td><td>16,384</td><td>About 164,000 NV</td></tr>
<tr><td>[[linked_singularity]], a pair</td><td>2 singularities and a [[nexite_pearl]]</td><td>32,768</td><td>About 349,000 NV, without the pearl</td></tr></tbody></table></div>
<p>It takes 4 items a tick, much faster than one hopper can bring. Put several hoppers on it if you have a big quarry or cobblestone farm.</p>
<h2>Linked singularities</h2>
<p>The [[charger]] makes them two at a time. Each pair gets its own number, and only those two belong together. Keep them in one place.</p>
{{recipe:linked_singularity}}
<p>Nothing uses them yet. They are for quantum gates, the Quantum Connector and the Quantum Ring, which are still planned.</p>`},

{id: 'finding-things', n: 'Finding tin, meteorites and wrecks', i: 'novium_ore', line: 'Where to look, and what to bring.', body: `
<p class="lead">New things only appear in parts of the world you haven’t visited yet, so start a new world or travel far.</p>
<h2>Tin</h2>
<p>[[tin_ore]] is in every part of the Overworld, between heights -20 and 80. Dig around height 30, where there is most of it.</p>
<h2>Let a laser drill do it</h2>
<p>A [[laser_drill]] brings up every ore below it, from your base. Each ore costs 400 NV. Move it when its screen says that all is mined.</p>
{{layout:drill-site}}
<h2>Meteorites</h2>
<figure><img class="screen" src="img/meteorite.jpg" alt="A dark crater in the snow with a ball of rock and blue crystals in the middle"><figcaption>A meteorite in a snowy field, seen from above.</figcaption></figure>
<ul>
<li>A [[meteor_compass]] points to the nearest one. Use it to see how far it is, and sneak and use it to find another.</li>
<li>They are rare: never closer than 1000 blocks to each other, and usually one or two within 1000 blocks of you. They only land on dry, flat ground. The crater is 10 to 18 blocks wide.</li>
<li>Bring an iron pickaxe for [[novium_ore]], and silk touch for a [[perfect_seed_block]].</li>
<li>About one in three has a perfect seed block in the very middle. The others have a fine one there.</li>
<li>Some of the ground is magma, so watch your feet.</li>
</ul>
<h2>Crashed spacecraft</h2>
<figure><img class="screen" src="img/wreck.jpg" alt="A white spacecraft with its nose in a wooded hill"><figcaption>A wreck in the woods. The white hull stands out from far away.</figcaption></figure>
<ul>
<li>They are about 500 blocks apart, in plains, forests, taiga, savanna, deserts, badlands and meadows.</li>
<li>Look for the chest and the barrel. Each has 1 to 3 [[strange_circuit]], some novium, and two times out of three a template.</li>
<li>The [[hull_plating]] is free. Take it, and you need less novium for machine hulls.</li>
<li>With cheats on, <code>/locate structure bigfatmod:spacecraft</code> finds the nearest one.</li>
</ul>`},

{id: 'what-works-with-what', n: 'What works with what', i: 'basic_frame', line: 'One table for power, hoppers, pipes and redstone.', body: `
<p class="lead">Look here when you plan a base and wonder whether two things can connect.</p>
<div class="scroll"><table class="stack"><thead><tr><th>Block</th><th>Power</th><th>Hoppers</th><th>Pipes</th><th>Redstone signal</th><th>Comparator</th></tr></thead><tbody>
{{matrix}}
</tbody></table></div>
<h2>Which blocks touch which</h2>
<ul>
<li><b>Power</b> needs blocks that touch with a full side. Corners don’t count.</li>
<li><b>Any side</b> of a machine works for power, hoppers and pipes. The front only matters for looks.</li>
<li><b>A pump</b> is the one block where the direction matters. Its back takes in and its front pushes out.</li>
<li><b>A firebox</b> has to be directly under a boiler casing.</li>
</ul>`},

{id: 'screens', n: 'Screens and buttons', i: 'crusher', line: 'What everything on a machine’s screen means.', body: `
<p class="lead">All machines share one layout: what goes in, an arrow that fills up, and what comes out.</p>
<figure><img class="screen" src="img/screen-crusher.png" alt="The crusher’s screen with raw iron going in and iron dust coming out"><figcaption>The crusher at work.</figcaption></figure>
<ul>
<li><b>The tall bar on the left</b> is the machine’s own power. Point at it to see the number.</li>
<li><b>The arrow</b> shows how far the current item is.</li>
<li><b>The line under the arrow</b> says what it is doing, or what it needs. Point at it for a hint.</li>
</ul>
<h3>The buttons on the left</h3>
<ul>
<li><b>Redstone:</b> always work, work with a signal, or work without one.</li>
<li><b>Chest:</b> push finished items into chests and machines that touch it.</li>
<li><b>Map,</b> only on the laser drill: how large the area is.</li>
<li><b>Block,</b> only on the laser drill: take only ores, or everything.</li>
<li><b>Template,</b> only on the etcher: which template to make. It shows up when a strange circuit and a block of steel are inside.</li>
</ul>
<figure><img class="screen" src="img/screen-battery.png" alt="The large battery’s screen with power in, power out and the time until it is full"><figcaption>Batteries show what goes in and out, and how long until they are full or empty.</figcaption></figure>
<figure><img class="screen" src="img/screen-boiler.png" alt="The boiler’s screen with water on the left and steam on the right"><figcaption>The boiler shows its water on the left and its steam on the right.</figcaption></figure>`},

{id: 'when-it-stops', n: 'When something stops', i: 'mc-redstone', line: 'What each message means, and how to fix it.', body: `
<p class="lead">Open the machine and read the line under the arrow. It always says why it isn’t working.</p>
<table class="stack"><thead><tr><th>It says</th><th>What to do</th></tr></thead><tbody>
<tr><td>Needs power</td><td>Put a generator or a battery against it, or connect it with cable. If it has one already, you use more than you make: <a href="#power">work out what you need</a>.</td></tr>
<tr><td>No power, in a network</td><td>A network needs a [[power_inlet]] that is joined to a generator or battery.</td></tr>
<tr><td>Needs a core</td><td>Without a [[nexus_core]], a network supports 8 devices. Add one.</td></tr>
<tr><td>Two cores</td><td>All core blocks have to touch. Take one of the cores away, or split the network with a [[power_link]].</td></tr>
<tr><td>Core too large</td><td>7 blocks each way is the limit.</td></tr>
<tr><td>No channel free</td><td>The cable to this block is full. Use [[dense_cable]] near the core, or a second cable.</td></tr>
<tr><td>There is no mainframe in this network</td><td>Add a [[mainframe_memory_1k]]. A larger one has to be a solid box without holes.</td></tr>
<tr><td>Every mainframe is busy</td><td>Each does one job at a time. Wait, cancel a job in a terminal, or build another mainframe.</td></tr>
<tr><td>No mainframe has enough memory</td><td>Add memory to it, or order fewer at once.</td></tr>
<tr><td>No machine beside it</td><td>A dispatcher needs a fabricator or a machine against one of its sides.</td></tr>
<tr><td>Output is full</td><td>Take the items out. To stop it from happening, put a hopper underneath.</td></tr>
<tr><td>Nothing to do</td><td>The items don’t make anything in this machine, or one is missing. Look them up with the search above.</td></tr>
<tr><td>Switched off</td><td>Click the redstone button until it says “Always works”.</td></tr>
<tr><td>Needs fuel</td><td>Anything that burns in a furnace works.</td></tr>
<tr><td>Full of power</td><td>That is fine. Nothing needs power right now, and no fuel is wasted.</td></tr>
<tr><td>Needs steam</td><td>Put the turbine against a boiler that is running, or bring steam with pipes.</td></tr>
<tr><td>No sunlight</td><td>It is night, or something is above the solar panels. Glass is fine.</td></tr>
<tr><td>Only one can work here</td><td>Two resonance generators are in the same group of connected blocks. Take one away, or leave a gap.</td></tr>
<tr><td>Nothing grows here</td><td>A growth accelerator has to touch a seed block or a plant that isn’t full-grown.</td></tr>
<tr><td>All mined</td><td>The laser drill has reached the bottom. Move it, or choose a larger area with the map button.</td></tr>
<tr><td>Not a full boiler yet</td><td>It has to be a solid box, 3 by 3 and 2 to 5 tall. Check the middle for a hole, and the outside for an extra casing.</td></tr>
<tr><td>Needs lit fireboxes</td><td>Put fuel in the fireboxes, and check that they are right under the casings.</td></tr>
<tr><td>Needs water</td><td>Use a water bucket on the boiler, or a pump.</td></tr>
<tr><td>Nothing above needs heat</td><td>The boiler above isn’t complete, has no water, or has plenty of steam already.</td></tr>
<tr><td>Has nothing to pump or nowhere to put it</td><td>The pump may face the wrong way. Its back goes against the water. Or what it fills is full.</td></tr></tbody></table>
<h3>Water items don’t react</h3>
<p>Drop all of them in the same block of water, and wait two seconds. One of them has to be a charged crystal.</p>
<h3>An order stops halfway</h3>
<p>When a machine made the thing but it never came back, its chest button is off. The dispatcher only gets results that are pushed into it.</p>
<h3>Crystals don’t grow</h3>
<p>Seed blocks only work while you are near, like crops. Check that it isn’t a spent one, and that there is air or water on its sides.</p>`},

{id: 'progression', n: 'Progression', i: 'quantum_chip', line: 'Every step in the game, with a tip. Tick them off here.', body: `
<p class="lead">These are the same steps as in the game, where Progression replaces Advancements in the pause menu. What you tick here is only saved in your browser.</p>
{{progression}}`},

{id: 'options', n: 'Options', i: 'mc-comparator', line: 'What you can change, and where.', body: `
<p class="lead">With the quality of life mod installed, its settings screen has a Technology tab for this mod.</p>
<table class="stack"><thead><tr><th>Setting</th><th>What it does</th></tr></thead><tbody>
<tr><td>Machine sounds</td><td>How loud working machines are</td></tr>
<tr><td>Machine effects</td><td>Smoke and sparks: all, fewer or none</td></tr>
<tr><td>Numbers</td><td>Short, such as 42k, or in full, such as 42,000</td></tr>
<tr><td>Progression tips</td><td>Shows a tip when you finish a step</td></tr>
<tr><td>Warn when power is out</td><td>Tells you when a machine near you has no power left</td></tr>
<tr><td>Type right away</td><td>Terminals open with the search box ready</td></tr>
<tr><td>Remember the search</td><td>A terminal opens with what you searched for last</td></tr>
<tr><td>Terminal size</td><td>How many rows a terminal shows at most</td></tr>
<tr><td>Pin what I ordered</td><td>What you ordered stays at the top of the list until it is done</td></tr>
<tr><td>Close after ordering</td><td>The terminal closes when an order starts</td></tr></tbody></table>
<h2>For the whole world</h2>
<p>The game rule <code>bigfatmod:power_made</code> sets how much all generators make, in percent. Normal is 100. For twice as much power, use <code>/gamerule bigfatmod:power_made 200</code>.</p>
<p>The game rule <code>bigfatmod:channels</code> sets how much cables carry. It can be <code>normal</code>, <code>loose</code> for 4 times as many channels, or <code>off</code> for no limit at all.</p>
<p>The game rule <code>bigfatmod:chunk_anchors</code> sets how many [[chunk_anchor]] blocks each player can have. Normal is 4. With <code>bigfatmod:starforge_accidents</code>, a star that fails explodes. It is off at first.</p>
<h2>Other mods</h2>
<ul>
<li><b>Roughly Enough Items</b> shows all machine recipes in the game. The plus button fills the machine, the crafting terminal or a blueprint for you.</li>
<li><b>Our world generation mod</b> brings its own meteorites and wrecks. With both installed, only its own appear.</li>
</ul>`},

{id: 'coming-next', n: 'What is still to come', i: 'nexite_pearl', line: 'Planned, and not in the game yet.', body: `
<p class="lead">All five batches of the technology plan are in version ${WIKI.version}. What is left is small, and may still change.</p>
<ul>
<li><b>Settings:</b> lights on cables and connected textures, each with its own switch.</li>
<li><b>Names on machines</b> that stay when you move the machine.</li>
</ul>
<p>After technology come magic, mobs, items and the world itself.</p>
<p><a href="https://claude.ai/artifact/VhW2TkhuCQerycfwXrQ6NS">Open the technology plan</a> to see all of it, with a tick next to everything that is done.</p>`},
];

// [what goes in, how, what comes out]. Each line reads from left to right.
const CHAINS = [
  ['The steel line', 'For every later machine.', ['raw_iron>mc'], 'crusher', ['iron_dust', 'coal_dust'], 'alloy_smelter', ['steel_ingot'], 'plate_press', ['steel_plate', 'novium_ingot'], 0, ['hull_plating', 'steel_plate'], 0, ['machine_hull']],
  ['The bronze line', 'For steam, pumps and everything that turns.', ['raw_copper>mc', 'raw_tin'], 'crusher', ['copper_dust', 'tin_dust'], 'alloy_smelter', ['bronze_ingot'], 'plate_press', ['bronze_plate', 'copper_plate'], 0, ['motor'], 0, ['steam_turbine']],
  ['The crystal line', 'For nexite, which carries the network.', ['fine_seed_block'], 0, ['novium_crystal'], 'charger', ['charged_crystal', 'redstone>mc', 'amethyst_shard>mc'], 'water_bucket>mc', ['nexite_crystal'], 0, ['nexite_pearl']],
  ['The network line', 'From one crystal to a terminal on the wall.', ['nexite_crystal', 'glass>mc'], 0, ['network_cable', 'machine_hull', 'signal_chip'], 0, ['drive_bay', 'light_panel', 'sender_core', 'receiver_core'], 0, ['nexus_terminal', 'memory_chip', 'crafting_table>mc'], 0, ['crafting_terminal']],
  ['The storage line', 'Three of a size make one of the next.', ['novium_crystal', 'redstone>mc', 'memory_chip'], 0, ['storage_core_1k', 'cell_shell'], 0, ['item_cell_1k']],
  ['The crafting line', 'From a chip to a network that works for you.', ['machine_hull', 'signal_chip', 'crafting_table>mc'], 0, ['dispatcher', 'sender_core', 'receiver_core'], 0, ['fabricator', 'memory_chip', 'network_cable'], 0, ['mainframe_unit', 'storage_core_1k'], 0, ['mainframe_memory_1k']],
  ['The silicon line', 'One wafer for every chip.', ['novium_crystal'], 'crusher', ['novium_dust'], 'furnace>mc', ['silicon', 'wafer_template'], 'etcher', ['silicon_wafer']],
  ['The chip line', 'Here for signal chips. The other two work the same way.', ['strange_circuit', 'steel_block'], 'etcher', ['signal_template', 'gold_plate'], 'etcher', ['signal_circuit', 'silicon_wafer', 'redstone>mc'], 'etcher', ['signal_chip', 'nexite_dust'], 0, ['sender_core']],
  ['The matter line', 'For the far end of the mod.', ['cobblestone>mc'], 'matter_compactor', ['dense_matter'], 'matter_compactor', ['singularity', 'nexite_pearl'], 'charger', ['linked_singularity']],
].map(([n, line, ...rest]) => [n, line, rest.map(x => Array.isArray(x) ? x.map(mc) : x && mc(x))]);
function mc(x) { return x.endsWith('>mc') ? 'mc-' + x.slice(0, -3) : x; }

const POWER = [['steam_turbine', 120, 1], ['fuel_generator', 40, 1], ['resonance_generator', 10, 1], ['solar_panel', 8, 1], ['laser_drill', 100], ['charger', 50], ['matter_compactor', 40], ['electric_furnace', 40], ['alloy_smelter', 30], ['etcher', 30], ['crusher', 20], ['plate_press', 20], ['growth_accelerator', 10], ['pump', 5], ['nexus_core', 3], ['drive_bay', 5], ['transfer_port', 10], ['cell_chest', 3], ['nexus_terminal', 2], ['crafting_terminal', 2], ['stock_display', 1], ['light_panel', 1], ['importer', 2], ['exporter', 2], ['storage_link', 2], ['interface', 3], ['level_sensor', 1], ['blueprint_terminal', 2], ['machine_terminal', 2], ['dispatcher', 3], ['fabricator', 100], ['mainframe_unit', 2], ['quantum_gate', 200], ['chunk_anchor', 60], ['drone_dock', 10], ['wireless_beacon', 5], ['space_port', 5], ['wormhole_link', 4]];

const MATRIX = [
  [['fuel_generator'], 'Gives', 'Fuel in, empty buckets out', 0, 'With the button', 'How much fuel is inside'],
  [['steam_turbine'], 'Gives', 0, 'Steam in', 'With the button', 0],
  [['solar_panel'], 'Gives', 0, 0, 0, 0],
  [['resonance_generator'], 'Gives', 0, 0, 'With the button', 0],
  [['small_battery', 'large_battery'], 'Stores', 0, 0, 'With the button', 'How much power is inside'],
  [['crusher', 'plate_press', 'alloy_smelter', 'electric_furnace', 'charger', 'etcher', 'matter_compactor'], 'Uses', 'In from any side, finished items out', 0, 'With the button', 'How many items are inside'],
  [['growth_accelerator'], 'Uses', 0, 0, 'With the button', 0],
  [['laser_drill'], 'Uses', 'Mined items out', 0, 'With the button', 'How many items are inside'],
  [['network_cable', 'smart_cable', 'dense_cable', 'power_link'], 'Carries, where it joins', 0, 0, 0, 0],
  [['power_inlet'], 'Takes it in for the network', 0, 0, 0, 0],
  [['drive_bay', 'nexus_core', 'nexus_terminal', 'crafting_terminal', 'stock_display', 'light_panel', 'transfer_port'], 'From the network', 0, 0, 0, 0],
  [['interface'], 'From the network', 'In and out', 'In and out', 0, 0],
  [['importer', 'exporter', 'breaker_panel', 'placer_panel'], 'From the network', 0, 0, 'With a redstone card', 0],
  [['storage_link', 'interface_panel', 'machine_terminal', 'blueprint_terminal', 'mainframe_unit'], 'From the network', 0, 0, 0, 0],
  [['level_sensor'], 'From the network', 0, 0, 'Gives one', 0],
  [['switch_cable'], 'Carries while open', 0, 0, 'Opens and closes it', 0],
  [['dispatcher'], 'From the network', 'Results in', 0, 0, 0],
  [['fabricator'], 'From the network', 'In and out', 0, 0, 0],
  [['hull_chest'], 0, 'In and out', 0, 0, 'How many items are inside'],
  [['firebox'], 0, 'Fuel in, empty buckets out', 0, 0, 'How much fuel is inside'],
  [['boiler_casing'], 0, 0, 'Water in, steam out', 0, 0],
  [['pump'], 'Uses', 0, 'In at the back, out at the front', 'Stops it', 0],
  [['fluid_pipe'], 0, 0, 'Carries', 0, 0],
  [['valve'], 0, 0, 'Carries while open', 'Closes it', 0],
  [['tank', 'hull_tank'], 0, 0, 'In and out', 0, 'How full it is'],
  [['tapper'], 0, 'Sap out', 0, 0, 0],
  [['basic_frame', 'hull_plating', 'machine_hull'], 'Carries', 0, 0, 0, 0],
  [['steel_block', 'scorched_hull', 'hull_light'], 0, 0, 0, 0, 0],
];
