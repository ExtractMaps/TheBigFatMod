package com.extractmaps.bigfatmod.qol.trinket;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** The five extra slots, with their places in the inventory and in the one of creative mode. */
public enum TrinketSlot {
	NECKLACE(Kind.NECKLACE, 77, 8, 127, 6),
	LEFT_RING(Kind.RING, 77, 26, 145, 6),
	RIGHT_RING(Kind.RING, 77, 44, 127, 33),
	BELT(Kind.BELT, 134, 62, 145, 33),
	BACK(Kind.BACK, 152, 62, 163, 33);

	public enum Kind {
		NECKLACE,
		RING,
		BELT,
		BACK;

		public String key() {
			return this.name().toLowerCase(Locale.ROOT);
		}

		/** The grey picture of an empty slot. */
		Identifier icon() {
			return QualityOfLife.id("container/slot/" + this.key());
		}

		/** Items of other mods fit if they are in the tag bigfatmod:trinket/ring, necklace, belt or back, so they don't need this mod. */
		public boolean fits(ItemStack stack) {
			if (stack.getItem() instanceof TrinketItem trinket) {
				return trinket.kind() == this;
			}
			return this == BACK && stack.getItem() instanceof BackpackItem || stack.is(TagKey.create(Registries.ITEM, QualityOfLife.id("trinket/" + this.key())));
		}
	}

	public final Kind kind;
	public final int x;
	public final int y;
	public final int creativeX;
	public final int creativeY;

	TrinketSlot(Kind kind, int x, int y, int creativeX, int creativeY) {
		this.kind = kind;
		this.x = x;
		this.y = y;
		this.creativeX = creativeX;
		this.creativeY = creativeY;
	}

	public boolean fits(ItemStack stack) {
		return this.kind.fits(stack);
	}
}
