package com.extractmaps.bigfatmod.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class WorldItems {
	/** Every item of the world part, in the order the creative tab shows them. */
	private static final List<Item> ALL = new ArrayList<>();

	static {
		WorldBlocks.WOODS.forEach(WorldItems::wood);
		WorldBlocks.STONES.forEach(set -> set.blocks().forEach(block -> block(BuiltInRegistries.BLOCK.getKey(block).getPath(), block)));
		plant("willow_leaves", WorldBlocks.WILLOW_LEAVES);
		plant("willow_strands", WorldBlocks.WILLOW_STRANDS);
		plant("willow_sapling", WorldBlocks.WILLOW_SAPLING);
		plant("red_maple_leaves", WorldBlocks.RED_MAPLE_LEAVES);
		plant("orange_maple_leaves", WorldBlocks.ORANGE_MAPLE_LEAVES);
		plant("maple_sapling", WorldBlocks.MAPLE_SAPLING);
		plant("larch_leaves", WorldBlocks.LARCH_LEAVES);
		plant("larch_sapling", WorldBlocks.LARCH_SAPLING);
		plant("hoarfrost_leaves", WorldBlocks.HOARFROST_LEAVES);
		plant("palm_leaves", WorldBlocks.PALM_LEAVES);
		plant("palm_sapling", WorldBlocks.PALM_SAPLING);
		plant("rubberwood_leaves", WorldBlocks.RUBBERWOOD_LEAVES);
		plant("rubberwood_sapling", WorldBlocks.RUBBERWOOD_SAPLING);
		plant("juniper_leaves", WorldBlocks.JUNIPER_LEAVES);
		plant("juniper_sapling", WorldBlocks.JUNIPER_SAPLING);
		plant("wisteria_leaves", WorldBlocks.WISTERIA_LEAVES);
		plant("wisteria_strands", WorldBlocks.WISTERIA_STRANDS);
		plant("wisteria_sapling", WorldBlocks.WISTERIA_SAPLING);
		plant("lumen_leaves", WorldBlocks.LUMEN_LEAVES);
		plant("lumen_strands", WorldBlocks.LUMEN_STRANDS);
		plant("lumen_sapling", WorldBlocks.LUMEN_SAPLING);
		plant("apple_leaves", WorldBlocks.APPLE_LEAVES);
		plant("pear_leaves", WorldBlocks.PEAR_LEAVES);
		plant("plum_leaves", WorldBlocks.PLUM_LEAVES);
		plant("apple_sapling", WorldBlocks.APPLE_SAPLING);
		plant("pear_sapling", WorldBlocks.PEAR_SAPLING);
		plant("plum_sapling", WorldBlocks.PLUM_SAPLING);
	}

	public static final Item PEAR = register("pear", Item::new, new Item.Properties().food(Foods.APPLE).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item PLUM = register("plum", Item::new, new Item.Properties().food(Foods.APPLE).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	/** A metal that only comes from the sky. */
	public static final Item RAW_NOVIUM = register("raw_novium", Item::new, new Item.Properties());
	public static final Item NOVIUM_INGOT = register("novium_ingot", Item::new, new Item.Properties());
	/** Salvaged from a crashed spacecraft. */
	public static final Item STRANGE_CIRCUIT = register("strange_circuit", Item::new, new Item.Properties());
	/** Planting the berries grows a new mat. */
	public static final Item CRANBERRIES = block(
		"cranberries", WorldBlocks.CRANBERRY_MAT, BlockItem::new, new Item.Properties().food(Foods.SWEET_BERRIES).compostable(ContextIntProviders.COMPOSTABLE_LOW)
	);
	public static final Item HEDGE = plant("hedge", WorldBlocks.HEDGE);

	static {
		plant("flowering_hedge", WorldBlocks.FLOWERING_HEDGE);
		block("low_stone_wall", WorldBlocks.LOW_STONE_WALL);
		plant("bluebells", WorldBlocks.BLUEBELLS);
		plant("heather", WorldBlocks.HEATHER);
		plant("clover", WorldBlocks.CLOVER);
		plant("reeds", WorldBlocks.REEDS);
		plant("thatch_grass", WorldBlocks.THATCH_GRASS);
		plant("frostfern", WorldBlocks.FROSTFERN);
		plant("giant_fern", WorldBlocks.GIANT_FERN);
		block("lotus", WorldBlocks.LOTUS, PlaceOnFluidBlockItem::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
		block("glimmer_lily", WorldBlocks.GLIMMER_LILY, PlaceOnFluidBlockItem::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
		plant("glowcap", WorldBlocks.GLOWCAP);
		plant("glowcap_block", WorldBlocks.GLOWCAP_BLOCK);
		plant("glowcap_stem", WorldBlocks.GLOWCAP_STEM);
		plant("pale_sprout", WorldBlocks.PALE_SPROUT);
		block("hollow_stone", WorldBlocks.HOLLOW_STONE);
		block("rich_tin_ore", WorldBlocks.RICH_TIN_ORE);
		block("novium_ore", WorldBlocks.NOVIUM_ORE);
		block("novium_block", WorldBlocks.NOVIUM_BLOCK);
		block("hull_plating", WorldBlocks.HULL_PLATING);
		block("scorched_hull", WorldBlocks.SCORCHED_HULL);
		block("hull_light", WorldBlocks.HULL_LIGHT);
		block("ash", WorldBlocks.ASH);
		block("sky_crystal", WorldBlocks.SKY_CRYSTAL);
		block("sky_shards", WorldBlocks.SKY_SHARDS);
		plant("lumen_moss", WorldBlocks.LUMEN_MOSS);
		plant("lumen_bulb", WorldBlocks.LUMEN_BULB);
		plant("lumen_grass", WorldBlocks.LUMEN_GRASS);
		block("salt_crust", WorldBlocks.SALT_CRUST);
		block("steam_vent", WorldBlocks.STEAM_VENT);
		block("hot_spring_stone", WorldBlocks.HOT_SPRING_STONE);
		block("driftwood", WorldBlocks.DRIFTWOOD);
		block("pebbles", WorldBlocks.PEBBLES);
		block("starfish", WorldBlocks.STARFISH);
		block("thatch", WorldBlocks.THATCH);
		block("thatch_stairs", WorldBlocks.THATCH_STAIRS);
		block("thatch_slab", WorldBlocks.THATCH_SLAB);
	}

	private WorldItems() {
	}

	public static void init() {
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			BigFatWorld.id("world"),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.bigfatmod.world"))
				.icon(() -> new ItemStack(HEDGE))
				.displayItems((parameters, output) -> ALL.forEach(output::accept))
				.build()
		);
	}

	public static List<Item> all() {
		return Collections.unmodifiableList(ALL);
	}

	private static void wood(WoodSet set) {
		set.simpleBlocks().forEach(block -> block(BuiltInRegistries.BLOCK.getKey(block).getPath(), block));
		block(set.name + "_door", set.door, DoubleHighBlockItem::new, new Item.Properties());
		block(set.name + "_shelf", set.shelf, BlockItem::new, new Item.Properties().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
		block(
			set.name + "_sign", set.sign,
			(b, p) -> new StandingAndWallBlockItem(b, set.wallSign, Direction.DOWN, p), new Item.Properties().stacksTo(16).signText()
		);
		block(set.name + "_hanging_sign", set.hangingSign, (b, p) -> new HangingSignItem(b, set.wallHangingSign, p), new Item.Properties().stacksTo(16).signText());
	}

	private static Item block(String name, Block block) {
		return block(name, block, BlockItem::new, new Item.Properties());
	}

	private static Item plant(String name, Block block) {
		return block(name, block, BlockItem::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	}

	private static Item block(String name, Block block, BiFunction<Block, Item.Properties, Item> factory, Item.Properties properties) {
		return register(name, p -> factory.apply(block, p), properties.useBlockDescriptionPrefix());
	}

	private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BigFatWorld.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}

		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
