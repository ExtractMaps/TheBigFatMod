package com.extractmaps.bigfatmod.qol.item;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import com.extractmaps.bigfatmod.qol.trinket.TrinketItem;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class QolItems {
	/** In the order of the creative tab. */
	private static final List<Item> ALL = new ArrayList<>();
	/** These are made from parts of the technology mod, so they only show up together with it. */
	private static final List<Item> WITH_TECHNOLOGY = new ArrayList<>();

	public static final Item BACKPACK = backpack("backpack", 2);
	public static final Item BRONZE_BACKPACK = backpack("bronze_backpack", 3);
	public static final Item STEEL_BACKPACK = backpack("steel_backpack", 5);

	public static final Item COPPER_RING = trinket("copper_ring", TrinketSlot.Kind.RING, Attributes.BLOCK_BREAK_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE);
	public static final Item GOLD_RING = trinket("gold_ring", TrinketSlot.Kind.RING, Attributes.MOVEMENT_SPEED, 0.05, Operation.ADD_MULTIPLIED_BASE);
	public static final Item DIAMOND_RING = trinket("diamond_ring", TrinketSlot.Kind.RING, Attributes.ATTACK_DAMAGE, 1, Operation.ADD_VALUE);
	public static final Item BRONZE_RING = technology(trinket("bronze_ring", TrinketSlot.Kind.RING, Attributes.ATTACK_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE));
	public static final Item AMETHYST_NECKLACE = trinket("amethyst_necklace", TrinketSlot.Kind.NECKLACE, Attributes.MAX_HEALTH, 2, Operation.ADD_VALUE);
	public static final Item EMERALD_NECKLACE = trinket("emerald_necklace", TrinketSlot.Kind.NECKLACE, Attributes.LUCK, 1, Operation.ADD_VALUE);
	public static final Item CLIMBING_BELT = trinket("climbing_belt", TrinketSlot.Kind.BELT, Attributes.STEP_HEIGHT, 0.5, Operation.ADD_VALUE);
	public static final Item BUILDERS_BELT = trinket("builders_belt", TrinketSlot.Kind.BELT, Attributes.BLOCK_INTERACTION_RANGE, 1, Operation.ADD_VALUE);
	public static final Item STEEL_BELT = technology(trinket("steel_belt", TrinketSlot.Kind.BELT, Attributes.ARMOR, 2, Operation.ADD_VALUE));

	public static final Item WAYSTONE = block("waystone", QolBlocks.WAYSTONE);
	public static final Item GRAVESTONE = block("gravestone", QolBlocks.GRAVESTONE);

	private QolItems() {
	}

	public static void init() {
		boolean technology = FabricLoader.getInstance().isModLoaded(QualityOfLife.NAMESPACE);
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			QualityOfLife.id("quality_of_life"),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.bigfatmod.quality_of_life"))
				.icon(() -> new ItemStack(BACKPACK))
				.displayItems((parameters, output) -> ALL.stream().filter(item -> technology || !WITH_TECHNOLOGY.contains(item)).forEach(output::accept))
				.build()
		);
	}

	private static Item backpack(String name, int rows) {
		return register(name, properties -> new BackpackItem(rows, properties), new Item.Properties().stacksTo(1));
	}

	private static Item trinket(String name, TrinketSlot.Kind kind, Holder<Attribute> attribute, double amount, Operation operation) {
		return register(name, properties -> new TrinketItem(kind, attribute, amount, operation, properties), new Item.Properties().stacksTo(1));
	}

	private static Item technology(Item item) {
		WITH_TECHNOLOGY.add(item);
		return item;
	}

	private static Item block(String name, Block block) {
		return register(name, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, QualityOfLife.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		ALL.add(item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
