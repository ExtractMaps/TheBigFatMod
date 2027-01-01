package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.tooltip.ItemCategory;
import com.extractmaps.bigfatmod.tooltip.ItemTier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class TooltipTests {
	/** A tag with one wrong name in it is left out by the game, so look for empty ones. */
	@GameTest
	public void everyTagIsLoaded(GameTestHelper helper) {
		for (ItemCategory category : ItemCategory.values()) {
			if (category.hasTag()) {
				helper.assertTrue(BuiltInRegistries.ITEM.getTagOrEmpty(category.tag()).iterator().hasNext(), "no items in the category " + category);
			}
		}
		for (ItemTier tier : ItemTier.values()) {
			if (tier != ItemTier.COMMON) {
				helper.assertTrue(BuiltInRegistries.ITEM.getTagOrEmpty(tier.tag()).iterator().hasNext(), "no items in the tier " + tier);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void everyItemOfTheModHasACategory(GameTestHelper helper) {
		for (Item item : ModItems.all()) {
			ItemCategory category = ItemCategory.of(new ItemStack(item));
			helper.assertTrue(category != ItemCategory.ITEM, item + " is in no category. Add it to a tag in data/bigfatmod/tags/item/category");
		}
		helper.succeed();
	}

	@GameTest
	public void itemsGetTheRightTags(GameTestHelper helper) {
		check(helper, new ItemStack(Items.STICK), ItemTier.COMMON, ItemCategory.MATERIAL);
		check(helper, new ItemStack(Items.STONE), ItemTier.COMMON, ItemCategory.BLOCK);
		check(helper, new ItemStack(Items.BREAD), ItemTier.COMMON, ItemCategory.FOOD);
		check(helper, new ItemStack(Items.CARVED_PUMPKIN), ItemTier.COMMON, ItemCategory.HAT);
		check(helper, new ItemStack(ModItems.MILLSTONE), ItemTier.UNCOMMON, ItemCategory.MACHINE);
		check(helper, new ItemStack(Items.DIAMOND_CHESTPLATE), ItemTier.RARE, ItemCategory.ARMOR);
		check(helper, new ItemStack(Items.NETHERITE_SWORD), ItemTier.LEGENDARY, ItemCategory.WEAPON);
		check(helper, new ItemStack(Items.DRAGON_EGG), ItemTier.ARTIFACT, ItemCategory.MAGIC);

		ItemStack enchanted = new ItemStack(Items.DIAMOND_PICKAXE);
		enchanted.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 5);
		check(helper, enchanted, ItemTier.EPIC, ItemCategory.TOOL);
		helper.succeed();
	}

	private static void check(GameTestHelper helper, ItemStack stack, ItemTier tier, ItemCategory category) {
		helper.assertValueEqual(ItemTier.of(stack), tier, "tier of " + stack);
		helper.assertValueEqual(ItemCategory.of(stack), category, "category of " + stack);
	}
}
