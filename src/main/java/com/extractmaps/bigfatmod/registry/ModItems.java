package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.tech.ForgeHammerItem;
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

public final class ModItems {
	/** Every item of the mod, in the order the creative tab shows them. */
	private static final List<Item> ALL = new ArrayList<>();

	public static final Item TIN_ORE = block("tin_ore", ModBlocks.TIN_ORE);
	public static final Item DEEPSLATE_TIN_ORE = block("deepslate_tin_ore", ModBlocks.DEEPSLATE_TIN_ORE);
	public static final Item RAW_TIN = item("raw_tin");
	public static final Item TIN_INGOT = item("tin_ingot");
	public static final Item BRONZE_BLEND = item("bronze_blend");
	public static final Item BRONZE_INGOT = item("bronze_ingot");

	public static final Item STEEL_INGOT = item("steel_ingot");

	public static final Item FORGE_HAMMER = register("forge_hammer", ForgeHammerItem::new, new Item.Properties().durability(128));
	public static final Item BRONZE_PLATE = item("bronze_plate");
	public static final Item IRON_PLATE = item("iron_plate");
	public static final Item COPPER_PLATE = item("copper_plate");
	public static final Item GOLD_PLATE = item("gold_plate");
	public static final Item STEEL_PLATE = item("steel_plate");
	public static final Item BRONZE_GEAR = item("bronze_gear");

	public static final Item TIMBER_FRAME = block("timber_frame", ModBlocks.TIMBER_FRAME);
	public static final Item SHAFT = block("shaft", ModBlocks.SHAFT);
	public static final Item SMALL_COG = block("small_cog", ModBlocks.SMALL_COG);
	public static final Item LARGE_COG = block("large_cog", ModBlocks.LARGE_COG);
	public static final Item GEARBOX = block("gearbox", ModBlocks.GEARBOX);
	public static final Item CLUTCH = block("clutch", ModBlocks.CLUTCH);
	public static final Item HAND_CRANK = block("hand_crank", ModBlocks.HAND_CRANK);
	public static final Item WATER_WHEEL = block("water_wheel", ModBlocks.WATER_WHEEL);
	public static final Item WINDMILL_HUB = block("windmill_hub", ModBlocks.WINDMILL_HUB);
	public static final Item WINDMILL_SAIL = block("windmill_sail", ModBlocks.WINDMILL_SAIL);
	public static final Item MILLSTONE = block("millstone", ModBlocks.MILLSTONE);
	public static final Item PRESS = block("press", ModBlocks.PRESS);
	public static final Item MIXER = block("mixer", ModBlocks.MIXER);
	public static final Item SAW = block("saw", ModBlocks.SAW);
	public static final Item DRILL = block("drill", ModBlocks.DRILL);
	public static final Item BELT = block("belt", ModBlocks.BELT);
	public static final Item HATCH = block("hatch", ModBlocks.HATCH);
	public static final Item TAPPER = block("tapper", ModBlocks.TAPPER);

	public static final Item STEEL_FRAME = block("steel_frame", ModBlocks.STEEL_FRAME);
	public static final Item FIREBOX = block("firebox", ModBlocks.FIREBOX);
	public static final Item BOILER_CASING = block("boiler_casing", ModBlocks.BOILER_CASING);
	public static final Item FLUID_PIPE = block("fluid_pipe", ModBlocks.FLUID_PIPE);
	public static final Item VALVE = block("valve", ModBlocks.VALVE);
	public static final Item PUMP = block("pump", ModBlocks.PUMP);
	public static final Item TANK = block("tank", ModBlocks.TANK);
	public static final Item CRUCIBLE = block("crucible", ModBlocks.CRUCIBLE);
	public static final Item CASTING_TABLE = block("casting_table", ModBlocks.CASTING_TABLE);
	public static final Item STEAM_ENGINE = block("steam_engine", ModBlocks.STEAM_ENGINE);
	public static final Item STEAM_HAMMER = block("steam_hammer", ModBlocks.STEAM_HAMMER);

	public static final Item TIN_DUST = item("tin_dust");
	public static final Item IRON_DUST = item("iron_dust");
	public static final Item COPPER_DUST = item("copper_dust");
	public static final Item GOLD_DUST = item("gold_dust");
	public static final Item COAL_DUST = item("coal_dust");
	public static final Item FLOUR = item("flour");
	public static final Item DOUGH = item("dough");
	public static final Item SAP = item("sap");
	public static final Item RUBBER = item("rubber");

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
