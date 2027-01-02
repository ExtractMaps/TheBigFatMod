package com.extractmaps.bigfatmod.registry;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import com.extractmaps.bigfatmod.tool.NamePlateItem;
import com.extractmaps.bigfatmod.tool.EngraverItem;
import com.extractmaps.bigfatmod.tool.StaffItem;
import com.extractmaps.bigfatmod.tool.RailCannonItem;
import com.extractmaps.bigfatmod.tool.HeatToolItem;
import com.extractmaps.bigfatmod.tool.SprayerItem;
import com.extractmaps.bigfatmod.tool.ScannerItem;
import com.extractmaps.bigfatmod.tool.WrenchItem;
import com.extractmaps.bigfatmod.tool.GuideTabletItem;
import net.minecraft.world.item.Rarity;
import com.extractmaps.bigfatmod.terminal.WirelessTerminalItem;
import com.extractmaps.bigfatmod.terminal.TerminalKind;
import com.extractmaps.bigfatmod.realm.QuantumRingItem;
import com.extractmaps.bigfatmod.far.ConnectorItem;
import com.extractmaps.bigfatmod.far.RealmExpansionItem;
import com.extractmaps.bigfatmod.far.SpaceCellItem;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardItem;
import com.extractmaps.bigfatmod.card.SettingsCardItem;
import com.extractmaps.bigfatmod.crafting.BlueprintItem;
import com.extractmaps.bigfatmod.crystal.LinkedSingularityItem;
import com.extractmaps.bigfatmod.gen.MeteorCompassItem;
import com.extractmaps.bigfatmod.machine.BatteryItem;
import com.extractmaps.bigfatmod.network.CoverPanelItem;
import com.extractmaps.bigfatmod.storage.CellItem;
import com.extractmaps.bigfatmod.terminal.PortableCellItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntFunction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

public final class ModItems {
	/** Every item of the mod, in the order the creative tab shows them. */
	private static final List<Item> ALL = new ArrayList<>();

	public static final Item FUEL_GENERATOR = block("fuel_generator", ModBlocks.FUEL_GENERATOR);
	public static final Item STEAM_TURBINE = block("steam_turbine", ModBlocks.STEAM_TURBINE);
	public static final Item SOLAR_PANEL = block("solar_panel", ModBlocks.SOLAR_PANEL);
	public static final Item RESONANCE_GENERATOR = block("resonance_generator", ModBlocks.RESONANCE_GENERATOR);
	public static final Item SMALL_BATTERY = register("small_battery", p -> new BatteryItem(ModBlocks.SMALL_BATTERY, p), new Item.Properties().useBlockDescriptionPrefix());
	public static final Item LARGE_BATTERY = register("large_battery", p -> new BatteryItem(ModBlocks.LARGE_BATTERY, p), new Item.Properties().useBlockDescriptionPrefix());
	public static final Item CREATIVE_BATTERY = register("creative_battery", p -> new BatteryItem(ModBlocks.CREATIVE_BATTERY, p), new Item.Properties().useBlockDescriptionPrefix());
	public static final Item CRUSHER = block("crusher", ModBlocks.CRUSHER);
	public static final Item PLATE_PRESS = block("plate_press", ModBlocks.PLATE_PRESS);
	public static final Item ALLOY_SMELTER = block("alloy_smelter", ModBlocks.ALLOY_SMELTER);
	public static final Item ELECTRIC_FURNACE = block("electric_furnace", ModBlocks.ELECTRIC_FURNACE);

	public static final Item CHARGER = block("charger", ModBlocks.CHARGER);
	public static final Item ETCHER = block("etcher", ModBlocks.ETCHER);
	public static final Item MATTER_COMPACTOR = block("matter_compactor", ModBlocks.MATTER_COMPACTOR);

	public static final Item GROWTH_ACCELERATOR = block("growth_accelerator", ModBlocks.GROWTH_ACCELERATOR);
	public static final Item LASER_DRILL = block("laser_drill", ModBlocks.LASER_DRILL);
	public static final Item METEOR_COMPASS = register("meteor_compass", MeteorCompassItem::new, new Item.Properties().stacksTo(1));

	public static final Item FIREBOX = block("firebox", ModBlocks.FIREBOX);
	public static final Item BOILER_CASING = block("boiler_casing", ModBlocks.BOILER_CASING);
	public static final Item FLUID_PIPE = block("fluid_pipe", ModBlocks.FLUID_PIPE);
	public static final Item VALVE = block("valve", ModBlocks.VALVE);
	public static final Item PUMP = block("pump", ModBlocks.PUMP);
	public static final Item TANK = block("tank", ModBlocks.TANK);
	public static final Item TAPPER = block("tapper", ModBlocks.TAPPER);

	public static final Item BASIC_FRAME = block("basic_frame", ModBlocks.BASIC_FRAME);
	/** Null when the world generation mod is there, which brings the same items. */
	public static final @Nullable Item HULL_PLATING = BigFatMod.HAS_WORLD_MOD ? null : block("hull_plating", ModBlocks.HULL_PLATING);
	public static final Item MACHINE_HULL = block("machine_hull", ModBlocks.MACHINE_HULL);
	public static final Item GRINDING_WHEEL = item("grinding_wheel");
	public static final Item HEATING_COIL = item("heating_coil");
	public static final Item MOTOR = item("motor");

	public static final Item TIN_ORE = block("tin_ore", ModBlocks.TIN_ORE);
	public static final Item DEEPSLATE_TIN_ORE = block("deepslate_tin_ore", ModBlocks.DEEPSLATE_TIN_ORE);
	public static final Item RAW_TIN = item("raw_tin");
	public static final Item TIN_INGOT = item("tin_ingot");
	public static final Item BRONZE_INGOT = item("bronze_ingot");
	public static final Item STEEL_INGOT = item("steel_ingot");
	public static final @Nullable Item RAW_NOVIUM = BigFatMod.HAS_WORLD_MOD ? null : item("raw_novium");
	public static final @Nullable Item NOVIUM_INGOT = BigFatMod.HAS_WORLD_MOD ? null : item("novium_ingot");
	public static final Item IRON_PLATE = item("iron_plate");
	public static final Item COPPER_PLATE = item("copper_plate");
	public static final Item GOLD_PLATE = item("gold_plate");
	public static final Item BRONZE_PLATE = item("bronze_plate");
	public static final Item STEEL_PLATE = item("steel_plate");
	public static final Item IRON_DUST = item("iron_dust");
	public static final Item COPPER_DUST = item("copper_dust");
	public static final Item GOLD_DUST = item("gold_dust");
	public static final Item TIN_DUST = item("tin_dust");
	public static final Item COAL_DUST = item("coal_dust");
	public static final Item FLOUR = item("flour");
	public static final Item DOUGH = item("dough");
	public static final Item SAP = item("sap");
	public static final Item RUBBER = item("rubber");


	public static final Item PERFECT_SEED_BLOCK = block("perfect_seed_block", ModBlocks.PERFECT_SEED_BLOCK);
	public static final Item FINE_SEED_BLOCK = block("fine_seed_block", ModBlocks.FINE_SEED_BLOCK);
	public static final Item WORN_SEED_BLOCK = block("worn_seed_block", ModBlocks.WORN_SEED_BLOCK);
	public static final Item SPENT_SEED_BLOCK = block("spent_seed_block", ModBlocks.SPENT_SEED_BLOCK);
	public static final Item NOVIUM_CRYSTAL = item("novium_crystal");
	public static final Item CHARGED_CRYSTAL = item("charged_crystal");
	public static final Item NEXITE_CRYSTAL = item("nexite_crystal");
	public static final Item NEXITE_PEARL = item("nexite_pearl");
	public static final Item NOVIUM_DUST = item("novium_dust");
	public static final Item NEXITE_DUST = item("nexite_dust");
	public static final Item QUARTZ_DUST = item("quartz_dust");

	public static final @Nullable Item STRANGE_CIRCUIT = BigFatMod.HAS_WORLD_MOD ? null : item("strange_circuit");
	public static final Item WAFER_TEMPLATE = item("wafer_template");
	public static final Item SIGNAL_TEMPLATE = item("signal_template");
	public static final Item MEMORY_TEMPLATE = item("memory_template");
	public static final Item QUANTUM_TEMPLATE = item("quantum_template");
	public static final Item SILICON = item("silicon");
	public static final Item SILICON_WAFER = item("silicon_wafer");
	public static final Item SIGNAL_CIRCUIT = item("signal_circuit");
	public static final Item MEMORY_CIRCUIT = item("memory_circuit");
	public static final Item QUANTUM_CIRCUIT = item("quantum_circuit");
	public static final Item SIGNAL_CHIP = item("signal_chip");
	public static final Item MEMORY_CHIP = item("memory_chip");
	public static final Item QUANTUM_CHIP = item("quantum_chip");
	public static final Item SENDER_CORE = item("sender_core");
	public static final Item RECEIVER_CORE = item("receiver_core");
	public static final Item DENSE_MATTER = item("dense_matter");
	public static final Item SINGULARITY = item("singularity");
	public static final Item LINKED_SINGULARITY = register("linked_singularity", LinkedSingularityItem::new, new Item.Properties());

	public static final Item STEEL_BLOCK = block("steel_block", ModBlocks.STEEL_BLOCK);
	public static final @Nullable Item NOVIUM_ORE = unlessWorldMod("novium_ore", ModBlocks.NOVIUM_ORE);
	public static final @Nullable Item METEOR_ROCK = unlessWorldMod("meteor_rock", ModBlocks.METEOR_ROCK);
	public static final @Nullable Item SCORCHED_HULL = unlessWorldMod("scorched_hull", ModBlocks.SCORCHED_HULL);
	public static final @Nullable Item HULL_LIGHT = unlessWorldMod("hull_light", ModBlocks.HULL_LIGHT);
	public static final @Nullable Item ASH = unlessWorldMod("ash", ModBlocks.ASH);

	public static final Item NEXUS_CORE = block("nexus_core", ModBlocks.NEXUS_CORE);
	public static final Item NETWORK_CABLE = block("network_cable", ModBlocks.NETWORK_CABLE);
	public static final Item SMART_CABLE = block("smart_cable", ModBlocks.SMART_CABLE);
	public static final Item DENSE_CABLE = block("dense_cable", ModBlocks.DENSE_CABLE);
	public static final Item POWER_LINK = block("power_link", ModBlocks.POWER_LINK);
	public static final Item CABLE_ANCHOR = item("cable_anchor");
	public static final Item COVER_PANEL = register("cover_panel", CoverPanelItem::new, new Item.Properties().component(ModComponents.COVER, Blocks.STONE_BRICKS.defaultBlockState()));
	public static final Item POWER_INLET = block("power_inlet", ModBlocks.POWER_INLET);
	public static final Item DRIVE_BAY = block("drive_bay", ModBlocks.DRIVE_BAY);
	public static final Item CELL_CHEST = block("cell_chest", ModBlocks.CELL_CHEST);
	public static final Item CELL_WORKBENCH = block("cell_workbench", ModBlocks.CELL_WORKBENCH);
	public static final Item TRANSFER_PORT = block("transfer_port", ModBlocks.TRANSFER_PORT);
	public static final Item NEXUS_TERMINAL = block("nexus_terminal", ModBlocks.NEXUS_TERMINAL);
	public static final Item CRAFTING_TERMINAL = block("crafting_terminal", ModBlocks.CRAFTING_TERMINAL);
	public static final Item STOCK_DISPLAY = block("stock_display", ModBlocks.STOCK_DISPLAY);
	public static final Item LIGHT_PANEL = block("light_panel", ModBlocks.LIGHT_PANEL);
	public static final Item HULL_CHEST = block("hull_chest", ModBlocks.HULL_CHEST);
	public static final Item HULL_TANK = block("hull_tank", ModBlocks.HULL_TANK);

	/** How many kilobytes the sizes of cells have. */
	public static final List<Integer> CELL_SIZES = List.of(1, 4, 16, 64, 256);
	public static final Item CELL_SHELL = item("cell_shell");
	public static final Item FLUID_CELL_SHELL = item("fluid_cell_shell");
	public static final Map<Integer, Item> STORAGE_CORES = sizes("storage_core_", size -> Item::new, 64);
	public static final Map<Integer, Item> ITEM_CELLS = sizes("item_cell_", size -> p -> new CellItem(size, false, List.of(() -> ModItems.CELL_SHELL, () -> ModItems.STORAGE_CORES.get(size)), p), 1);
	public static final Map<Integer, Item> FLUID_CELLS = sizes("fluid_cell_", size -> p -> new CellItem(size, true, List.of(() -> ModItems.FLUID_CELL_SHELL, () -> ModItems.STORAGE_CORES.get(size)), p), 1);
	public static final Map<Integer, Item> PORTABLE_CELLS = sizes("portable_cell_", size -> p -> new PortableCellItem(size, p), 1);

	public static final Item IMPORTER = block("importer", ModBlocks.IMPORTER);
	public static final Item EXPORTER = block("exporter", ModBlocks.EXPORTER);
	public static final Item STORAGE_LINK = block("storage_link", ModBlocks.STORAGE_LINK);
	public static final Item INTERFACE = block("interface", ModBlocks.INTERFACE);
	public static final Item INTERFACE_PANEL = block("interface_panel", ModBlocks.INTERFACE_PANEL);
	/** Its enchantments do what they do on a pickaxe. */
	public static final Item BREAKER_PANEL = register(
		"breaker_panel", p -> new BlockItem(ModBlocks.BREAKER_PANEL, p), new Item.Properties().useBlockDescriptionPrefix().enchantable(10)
	);
	public static final Item PLACER_PANEL = block("placer_panel", ModBlocks.PLACER_PANEL);
	public static final Item LEVEL_SENSOR = block("level_sensor", ModBlocks.LEVEL_SENSOR);
	public static final Item SWITCH_CABLE = block("switch_cable", ModBlocks.SWITCH_CABLE);
	public static final Item BLUEPRINT = register("blueprint", BlueprintItem::new, new Item.Properties());
	public static final Item BLUEPRINT_TERMINAL = block("blueprint_terminal", ModBlocks.BLUEPRINT_TERMINAL);
	public static final Item DISPATCHER = block("dispatcher", ModBlocks.DISPATCHER);
	public static final Item FABRICATOR = block("fabricator", ModBlocks.FABRICATOR);
	public static final Item MACHINE_TERMINAL = block("machine_terminal", ModBlocks.MACHINE_TERMINAL);
	public static final Item MAINFRAME_UNIT = block("mainframe_unit", ModBlocks.MAINFRAME_UNIT);
	public static final Map<Integer, Item> MAINFRAME_MEMORIES = new LinkedHashMap<>();

	static {
		ModBlocks.MAINFRAME_MEMORIES.forEach((size, block) -> MAINFRAME_MEMORIES.put(size, block("mainframe_memory_" + size + "k", block)));
	}

	public static final Item MAINFRAME_PROCESSOR = block("mainframe_processor", ModBlocks.MAINFRAME_PROCESSOR);
	public static final Item MAINFRAME_MONITOR = block("mainframe_monitor", ModBlocks.MAINFRAME_MONITOR);
	public static final Item BLANK_CARD = item("blank_card");
	public static final Map<Card, Item> CARDS = new EnumMap<>(Card.class);

	static {
		for (Card card : Card.values()) {
			CARDS.put(card, register(card.getSerializedName() + "_card", p -> new CardItem(card, p), new Item.Properties()));
		}
	}

	public static final Item TERMINAL_FILTER_CARD = register("terminal_filter_card", Item::new, new Item.Properties().stacksTo(1));
	public static final Item SETTINGS_CARD = register("settings_card", SettingsCardItem::new, new Item.Properties().stacksTo(1));

	public static final Item WORMHOLE_LINK = block("wormhole_link", ModBlocks.WORMHOLE_LINK);
	public static final Item WIRELESS_RECEIVER = item("wireless_receiver");
	public static final Item WIRELESS_BOOSTER = item("wireless_booster");
	public static final Item WIRELESS_BEACON = block("wireless_beacon", ModBlocks.WIRELESS_BEACON);
	public static final Item WIRELESS_NEXUS_TERMINAL = wireless("wireless_nexus_terminal", TerminalKind.TERMINAL);
	public static final Item WIRELESS_CRAFTING_TERMINAL = wireless("wireless_crafting_terminal", TerminalKind.CRAFTING);
	public static final Item WIRELESS_BLUEPRINT_TERMINAL = wireless("wireless_blueprint_terminal", TerminalKind.BLUEPRINT);
	public static final Item WIRELESS_MACHINE_TERMINAL = wireless("wireless_machine_terminal", null);
	public static final Item SPACE_PORT = block("space_port", ModBlocks.SPACE_PORT);
	public static final Item SPACE_PYLON = block("space_pylon", ModBlocks.SPACE_PYLON);
	/** By the longest side of a room that fits. */
	public static final Map<Integer, Item> SPACE_CELLS = new LinkedHashMap<>();

	static {
		for (int size : List.of(4, 16, 32)) {
			SPACE_CELLS.put(size, register("space_cell_" + size, p -> new SpaceCellItem(size, p), new Item.Properties().stacksTo(1)));
		}
	}

	public static final Item CHUNK_ANCHOR = block("chunk_anchor", ModBlocks.CHUNK_ANCHOR);
	public static final Item QUANTUM_GATE = block("quantum_gate", ModBlocks.QUANTUM_GATE);
	public static final Item QUANTUM_RING = register("quantum_ring", QuantumRingItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	/** By how wide they make a realm. */
	public static final Map<Integer, Item> REALM_EXPANSIONS = new LinkedHashMap<>();

	static {
		for (int size : List.of(17, 33, 65)) {
			REALM_EXPANSIONS.put(size, register("realm_expansion_" + size, p -> new RealmExpansionItem(size, p), new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
		}
	}

	public static final Item QUANTUM_CONNECTOR = register(
		"quantum_connector", p -> new ConnectorItem(ModBlocks.QUANTUM_CONNECTOR, p), new Item.Properties().useBlockDescriptionPrefix().stacksTo(2).rarity(Rarity.EPIC)
	);
	public static final Item CONNECTOR_UPGRADE = item("connector_upgrade");
	public static final Item STARFORGE = block("starforge", ModBlocks.STARFORGE);
	public static final Item STAR_RING = block("star_ring", ModBlocks.STAR_RING);

	public static final Item DRONE_DOCK = block("drone_dock", ModBlocks.DRONE_DOCK);

	public static final Item GUIDE_TABLET = register("guide_tablet", GuideTabletItem::new, new Item.Properties().stacksTo(1));
	public static final Item WRENCH = register("wrench", WrenchItem::new, new Item.Properties().stacksTo(1));
	public static final Item NETWORK_SCANNER = register("network_scanner", ScannerItem::new, new Item.Properties().stacksTo(1));
	public static final Item COLOR_SPRAYER = register("color_sprayer", SprayerItem::new, new Item.Properties().stacksTo(1));
	public static final Item HEAT_TOOL = register("heat_tool", HeatToolItem::new, new Item.Properties().stacksTo(1));
	public static final Item RAIL_CANNON = register("rail_cannon", RailCannonItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	public static final Item CHARGED_STAFF = register(
		"charged_staff",
		StaffItem::new,
		new Item.Properties()
			.stacksTo(1)
			.attributes(
				ItemAttributeModifiers.builder()
					.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
					.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
					.build()
			)
	);
	public static final Item ENGRAVER = register("engraver", EngraverItem::new, new Item.Properties().stacksTo(1));
	public static final Item NAME_PLATE = register("name_plate", NamePlateItem::new, new Item.Properties());

	private static final ToolMaterial NOVIUM = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 900, 7.0F, 2.5F, 14, TagKey.create(Registries.ITEM, BigFatMod.id("novium_tool_materials")));
	private static final ToolMaterial NEXITE = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 8.5F, 3.0F, 18, TagKey.create(Registries.ITEM, BigFatMod.id("nexite_tool_materials")));

	static {
		tools("novium", NOVIUM, false);
		tools("nexite", NEXITE, true);
	}

	public static final @Nullable Item NOVIUM_BLOCK = unlessWorldMod("novium_block", ModBlocks.NOVIUM_BLOCK);
	public static final Item NEXITE_BLOCK = block("nexite_block", ModBlocks.NEXITE_BLOCK);

	static {
		ModBlocks.BUILDING.forEach(ModItems::block);
	}

	public static final Item CLEAR_GLASS = block("clear_glass", ModBlocks.CLEAR_GLASS);
	public static final Item GLOWING_GLASS = block("glowing_glass", ModBlocks.GLOWING_GLASS);
	public static final Item LIGHT_FIXTURE = block("light_fixture", ModBlocks.LIGHT_FIXTURE);
	public static final Item SENSOR_LIGHT = block("sensor_light", ModBlocks.SENSOR_LIGHT);
	public static final Item TINY_EXPLOSIVE = block("tiny_explosive", ModBlocks.TINY_EXPLOSIVE);

	/** @param lucky whether they bring more loot from the start */
	private static void tools(String name, ToolMaterial material, boolean lucky) {
		Item.Properties sword = new Item.Properties().sword(material, 3.0F, -2.4F);
		Item.Properties pickaxe = new Item.Properties().pickaxe(material, 1.0F, -2.8F);
		Item.Properties axe = new Item.Properties().axe(material, 5.0F, -3.0F);
		Item.Properties shovel = new Item.Properties().shovel(material, 1.5F, -3.0F);
		Item.Properties hoe = new Item.Properties().hoe(material, -2.0F, -0.5F);
		if (lucky) {
			enchant(sword, Enchantments.LOOTING);
			for (Item.Properties tool : List.of(pickaxe, axe, shovel, hoe)) {
				enchant(tool, Enchantments.FORTUNE);
			}
		}
		register(name + "_sword", Item::new, sword);
		register(name + "_pickaxe", Item::new, pickaxe);
		register(name + "_axe", Item::new, axe);
		register(name + "_shovel", Item::new, shovel);
		register(name + "_hoe", Item::new, hoe);
	}

	private static void enchant(Item.Properties properties, ResourceKey<Enchantment> enchantment) {
		properties.delayedComponent(DataComponents.ENCHANTMENTS, context -> {
			ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			enchantments.set(context.getOrThrow(enchantment), 2);
			return enchantments.toImmutable();
		});
	}

	static {
		ModBlocks.COLORED_CABLES.forEach((color, cable) -> block(color.getName() + "_network_cable", cable));
	}

	private static Map<Integer, Item> sizes(String name, IntFunction<Function<Item.Properties, Item>> factory, int stack) {
		Map<Integer, Item> items = new LinkedHashMap<>();
		for (int size : CELL_SIZES) {
			items.put(size, register(name + size + "k", factory.apply(size), new Item.Properties().stacksTo(stack)));
		}

		return items;
	}

	private ModItems() {
	}

	public static void init() {
	}

	public static List<Item> all() {
		return Collections.unmodifiableList(ALL);
	}

	private static Item wireless(String name, @Nullable TerminalKind kind) {
		return register(name, p -> new WirelessTerminalItem(kind, p), new Item.Properties().stacksTo(1));
	}

	private static Item item(String name) {
		return register(name, Item::new, new Item.Properties());
	}

	private static Item block(String name, Block block) {
		return register(name, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static @Nullable Item unlessWorldMod(String name, @Nullable Block block) {
		return block == null ? null : block(name, block);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BigFatMod.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}

		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
