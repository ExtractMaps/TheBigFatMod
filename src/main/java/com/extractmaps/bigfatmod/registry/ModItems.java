package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.crystal.LinkedSingularityItem;
import com.extractmaps.bigfatmod.gen.MeteorCompassItem;
import com.extractmaps.bigfatmod.machine.BatteryItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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

	private ModItems() {
	}

	public static void init() {
	}

	public static List<Item> all() {
		return Collections.unmodifiableList(ALL);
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
