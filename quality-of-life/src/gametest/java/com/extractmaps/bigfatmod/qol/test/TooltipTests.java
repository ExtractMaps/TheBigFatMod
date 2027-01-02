package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.tooltip.ItemCategory;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class TooltipTests {
	/** A tag with one wrong name in it is left out by the game, so look for empty ones. Machines come with the technology mod. */
	@GameTest
	public void everyTagIsLoaded(GameTestHelper helper) {
		for (ItemCategory category : ItemCategory.values()) {
			if (category.hasTag() && category != ItemCategory.MACHINE) {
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

	/** Only has something to look at when the tests run together with the technology mod. */
	@GameTest
	public void everyItemOfTheBigFatModHasACategory(GameTestHelper helper) {
		for (Item item : BuiltInRegistries.ITEM) {
			if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(QualityOfLife.NAMESPACE)) {
				ItemCategory category = ItemCategory.of(new ItemStack(item));
				helper.assertTrue(category != ItemCategory.ITEM, item + " is in no category. Add it to a tag in data/bigfatmod/tags/item/category");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void itemsGetTheRightTags(GameTestHelper helper) {
		check(helper, new ItemStack(Items.STICK), ItemTier.COMMON, ItemCategory.MATERIAL);
		check(helper, new ItemStack(Items.STONE), ItemTier.COMMON, ItemCategory.BLOCK);
		check(helper, new ItemStack(Items.BREAD), ItemTier.COMMON, ItemCategory.FOOD);
		check(helper, new ItemStack(Items.CARVED_PUMPKIN), ItemTier.COMMON, ItemCategory.HAT);
		check(helper, new ItemStack(Items.GOLD_INGOT), ItemTier.UNCOMMON, ItemCategory.MATERIAL);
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
