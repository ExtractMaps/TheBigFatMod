package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.item.QolItems;
import com.extractmaps.bigfatmod.qol.map.MapMarks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Something on the map that stays where it is.
 *
 * @param place the saved place, or null if it is something else
 */
record Mark(Kind kind, GlobalPos pos, Component name, @Nullable Place place) {
	enum Kind {
		PLACE,
		WAYSTONE,
		GRAVE
	}

	/** Everything in a dimension: first the saved places, then the gravestones, and then the waystones with the nearest first. */
	static List<Mark> in(ResourceKey<Level> dimension, BlockPos from) {
		List<Mark> marks = new ArrayList<>();
		Places places = WorldMapper.places();
		if (places != null) {
			for (Place place : places.list()) {
				if (place.pos().dimension() == dimension) {
					marks.add(new Mark(Kind.PLACE, place.pos(), Component.literal(place.name()), place));
				}
			}
		}
		for (GlobalPos grave : WorldMapper.marks().graves()) {
			if (grave.dimension() == dimension) {
				marks.add(new Mark(Kind.GRAVE, grave, Component.translatable("map.bigfatmod.grave"), null));
			}
		}
		List<Mark> waystones = new ArrayList<>();
		for (MapMarks.Named waystone : WorldMapper.marks().waystones()) {
			if (waystone.place().dimension() == dimension) {
				waystones.add(new Mark(Kind.WAYSTONE, waystone.place(), Component.literal(waystone.name()), null));
			}
		}
		waystones.sort(Comparator.comparingInt(mark -> mark.distance(from)));
		marks.addAll(waystones);
		return marks;
	}

	/** In blocks, without the height. */
	int distance(BlockPos from) {
		return Mth.floor(Math.sqrt(Mth.square((double)this.pos.pos().getX() - from.getX()) + Mth.square((double)this.pos.pos().getZ() - from.getZ())));
	}

	/** True unless the player hid it. */
	boolean isVisible() {
		return this.place == null || this.place.visible();
	}

	/** Draws it with its middle at this point. Items are a little bigger than the squares of places. */
	void draw(GuiGraphicsExtractor graphics, float x, float y, float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		if (this.place != null) {
			square(graphics, this.place.letter(), this.place.color());
		} else {
			graphics.fakeItem(new ItemStack(this.kind == Kind.GRAVE ? QolItems.GRAVESTONE : QolItems.WAYSTONE), -8, -8);
		}
		graphics.pose().popMatrix();
	}

	/** Around 0, 0. */
	static void square(GuiGraphicsExtractor graphics, String letter, int color) {
		Font font = Minecraft.getInstance().font;
		graphics.fill(-5, -5, 5, 5, 0xFF000000);
		graphics.fill(-4, -4, 4, 4, 0xFF000000 | color);
		graphics.text(font, letter, -font.width(letter) / 2, -4, 0xFFFFFFFF);
	}
}
