package com.extractmaps.bigfatmod.qol.tooltip;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What an item is for. The first category whose tag in data/bigfatmod/tags/item/category holds the item wins. */
public enum ItemCategory {
	MACHINE(0xE8A04C),
	WEAPON(0xF07C6C),
	TOOL(0x8FC7D9),
	HAT(0xD9A6E8),
	ARMOR(0x93A9F0),
	ACCESSORY(0xE8C86A),
	PET(0xF2A7B8),
	CREATURE(0xB5D86A),
	POTION(0xE07BD0),
	FOOD(0xF0B070),
	MAGIC(0xB08CFF),
	MUSIC(0x70D8C0),
	TRAVEL(0x78C0F0),
	CURRENCY(0x6CE08C),
	COSMETIC(0xF09CD8),
	REDSTONE(0xF06060),
	FURNITURE(0xC9A072),
	DECORATION(0xE0C0A0),
	NATURE(0x8CCB6C),
	MATERIAL(0xB8C4CC),
	BLOCK(0xA8A8A8),
	ITEM(0xA8A8A8);

	private final int color;
	private final TagKey<Item> tag = TagKey.create(Registries.ITEM, QualityOfLife.id("category/" + this.key()));

	ItemCategory(int color) {
		this.color = color;
	}

	public static ItemCategory of(ItemStack stack) {
		for (ItemCategory category : values()) {
			if (category.hasTag() && stack.is(category.tag)) {
				return category;
			}
		}

		// Items of other mods are in none of the tags, so look at what they can do.
		if (stack.has(DataComponents.FOOD)) {
			return FOOD;
		}
		if (stack.has(DataComponents.TOOL)) {
			return TOOL;
		}
		if (stack.has(DataComponents.WEAPON)) {
			return WEAPON;
		}
		if (stack.has(DataComponents.EQUIPPABLE)) {
			return stack.isDamageableItem() ? ARMOR : ACCESSORY;
		}
		return stack.getItem() instanceof BlockItem ? BLOCK : ITEM;
	}

	/** Block and item are what is left over, so they have no tag. */
	public boolean hasTag() {
		return this != BLOCK && this != ITEM;
	}

	public String key() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public int color() {
		return this.color;
	}

	public TagKey<Item> tag() {
		return this.tag;
	}
}
