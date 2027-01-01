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
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class WorldItems {
	/** Every item of the world part, in the order the creative tab shows them. */
	private static final List<Item> ALL = new ArrayList<>();

	static {
		block("willow_log", WorldBlocks.WILLOW_LOG);
		block("willow_wood", WorldBlocks.WILLOW_WOOD);
		block("stripped_willow_log", WorldBlocks.STRIPPED_WILLOW_LOG);
		block("stripped_willow_wood", WorldBlocks.STRIPPED_WILLOW_WOOD);
		block("willow_planks", WorldBlocks.WILLOW_PLANKS);
		block("willow_stairs", WorldBlocks.WILLOW_STAIRS);
		block("willow_slab", WorldBlocks.WILLOW_SLAB);
		block("willow_fence", WorldBlocks.WILLOW_FENCE);
		block("willow_fence_gate", WorldBlocks.WILLOW_FENCE_GATE);
		block("willow_door", WorldBlocks.WILLOW_DOOR, DoubleHighBlockItem::new, new Item.Properties());
		block("willow_trapdoor", WorldBlocks.WILLOW_TRAPDOOR);
		block("willow_pressure_plate", WorldBlocks.WILLOW_PRESSURE_PLATE);
		block("willow_button", WorldBlocks.WILLOW_BUTTON);
		block("willow_shelf", WorldBlocks.WILLOW_SHELF, BlockItem::new, new Item.Properties().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
		block(
			"willow_sign", WorldBlocks.WILLOW_SIGN,
			(b, p) -> new StandingAndWallBlockItem(b, WorldBlocks.WILLOW_WALL_SIGN, Direction.DOWN, p), new Item.Properties().stacksTo(16).signText()
		);
		block(
			"willow_hanging_sign", WorldBlocks.WILLOW_HANGING_SIGN,
			(b, p) -> new HangingSignItem(b, WorldBlocks.WILLOW_WALL_HANGING_SIGN, p), new Item.Properties().stacksTo(16).signText()
		);
		plant("willow_leaves", WorldBlocks.WILLOW_LEAVES);
		plant("willow_strands", WorldBlocks.WILLOW_STRANDS);
		plant("willow_sapling", WorldBlocks.WILLOW_SAPLING);
		plant("apple_leaves", WorldBlocks.APPLE_LEAVES);
		plant("pear_leaves", WorldBlocks.PEAR_LEAVES);
		plant("plum_leaves", WorldBlocks.PLUM_LEAVES);
		plant("apple_sapling", WorldBlocks.APPLE_SAPLING);
		plant("pear_sapling", WorldBlocks.PEAR_SAPLING);
		plant("plum_sapling", WorldBlocks.PLUM_SAPLING);
	}

	public static final Item PEAR = register("pear", Item::new, new Item.Properties().food(Foods.APPLE).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item PLUM = register("plum", Item::new, new Item.Properties().food(Foods.APPLE).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item HEDGE = plant("hedge", WorldBlocks.HEDGE);

	static {
		plant("flowering_hedge", WorldBlocks.FLOWERING_HEDGE);
		block("low_stone_wall", WorldBlocks.LOW_STONE_WALL);
		plant("bluebells", WorldBlocks.BLUEBELLS);
		plant("clover", WorldBlocks.CLOVER);
		plant("reeds", WorldBlocks.REEDS);
		plant("thatch_grass", WorldBlocks.THATCH_GRASS);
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
