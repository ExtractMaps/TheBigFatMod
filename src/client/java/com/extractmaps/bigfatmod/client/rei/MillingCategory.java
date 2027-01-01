package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.client.MillstoneScreen;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Laid out like the millstone's own screen. */
class MillingCategory implements DisplayCategory<MillingDisplay> {
	private static final int MILLISECONDS_PER_TICK = 50;

	@Override
	public CategoryIdentifier<MillingDisplay> getCategoryIdentifier() {
		return ReiPlugin.MILLING;
	}

	@Override
	public Component getTitle() {
		return ModBlocks.MILLSTONE.getName();
	}

	@Override
	public Renderer getIcon() {
		return EntryStacks.of(ModBlocks.MILLSTONE);
	}

	@Override
	public int getDisplayHeight() {
		return 62;
	}

	@Override
	public List<Widget> setupDisplay(MillingDisplay display, Rectangle bounds) {
		int centerX = bounds.getCenterX();
		int slotY = bounds.y + 25;
		int arrowX = centerX - MillstoneScreen.ARROW_WIDTH / 2;
		long duration = (long)display.time * MILLISECONDS_PER_TICK;

		List<Widget> widgets = new ArrayList<>();
		widgets.add(Widgets.createRecipeBase(bounds));
		widgets.add(Widgets.createSlot(new Point(centerX - 54, slotY)).entries(display.getInputEntries().getFirst()).markInput());
		widgets.add(Widgets.createSlot(new Point(centerX + 38, slotY)).entries(display.getOutputEntries().getFirst()).markOutput());
		widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
			float progress = (float)(Util.getMillis() % duration) / duration;
			MillstoneScreen.drawArrow(graphics, arrowX, slotY + 1, progress);
			MillstoneScreen.drawIcon(graphics, centerX, bounds.y + 2);
		}));
		if (display.bonusChance > 0.0F) {
			Component bonus = Component.translatable("gui.bigfatmod.bonus_chance", Math.round(display.bonusChance * 100.0F));
			widgets.add(Widgets.createLabel(new Point(centerX, bounds.y + 48), bonus).centered().noShadow().color(0xFF404040, 0xFFBBBBBB));
		}

		return widgets;
	}
}
