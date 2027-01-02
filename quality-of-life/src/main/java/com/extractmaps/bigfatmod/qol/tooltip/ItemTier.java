package com.extractmaps.bigfatmod.qol.tooltip;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** How special an item is. The tags in data/bigfatmod/tags/item/tier raise items above what the game itself says about them. */
public enum ItemTier {
	COMMON(0xC3CBD3),
	UNCOMMON(0x86E070),
	RARE(0x6FBEFF),
	EPIC(0xC592FF),
	LEGENDARY(0xFFC74A),
	ARTIFACT(0xFF6A50);

	private final int color;
	private final TagKey<Item> tag = TagKey.create(Registries.ITEM, QualityOfLife.id("tier/" + this.key()));
	private final Identifier style = QualityOfLife.id(this.key());

	ItemTier(int color) {
		this.color = color;
	}

	public static ItemTier of(ItemStack stack) {
		ItemTier tier = switch (stack.getRarity()) {
			case COMMON -> COMMON;
			case UNCOMMON -> UNCOMMON;
			case RARE -> RARE;
			case EPIC -> EPIC;
		};
		ItemTier tagged = COMMON;
		for (ItemTier candidate : values()) {
			if (candidate != COMMON && stack.is(candidate.tag)) {
				tagged = candidate;
			}
		}

		// Enchanting lifts an item by one step, the way it does in the normal game, but never makes an artifact.
		if (stack.isEnchanted() && tagged != COMMON && tagged.compareTo(LEGENDARY) < 0) {
			tagged = values()[tagged.ordinal() + 1];
		}

		return tagged.compareTo(tier) > 0 ? tagged : tier;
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

	/** The name of the tooltip frame, which the game turns into textures/gui/sprites/tooltip/(name)_frame.png and _background.png. */
	public Identifier style() {
		return this.style;
	}
}
