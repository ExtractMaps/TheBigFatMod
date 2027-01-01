package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.steam.Station;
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

/** Laid out like the page of a turning machine, with the amount of metal below the arrow. */
class StationCategory implements DisplayCategory<StationDisplay> {
	private static final int SLOT_SIZE = 18;
	private static final int MILLISECONDS_PER_TICK = 50;

	private final Station station;

	StationCategory(Station station) {
		this.station = station;
	}

	@Override
	public CategoryIdentifier<StationDisplay> getCategoryIdentifier() {
		return ReiPlugin.category(this.station);
	}

	@Override
	public Component getTitle() {
		return this.station.block().getName();
	}

	@Override
	public Renderer getIcon() {
		return EntryStacks.of(this.station.block());
	}

	@Override
	public int getDisplayHeight() {
		return 62;
	}

	@Override
	public List<Widget> setupDisplay(StationDisplay display, Rectangle bounds) {
		int centerX = bounds.getCenterX();
		int slotY = bounds.y + 25;
		int arrowX = centerX - ProcessingScreen.ARROW_WIDTH / 2;
		long duration = (long)display.time * MILLISECONDS_PER_TICK;

		List<Widget> widgets = new ArrayList<>();
		widgets.add(Widgets.createRecipeBase(bounds));
		for (int i = 0; i < display.getInputEntries().size(); i++) {
			widgets.add(Widgets.createSlot(new Point(centerX - 54 - i * SLOT_SIZE, slotY)).entries(display.getInputEntries().get(i)).markInput());
		}

		widgets.add(Widgets.createSlot(new Point(centerX + 38, slotY)).entries(display.getOutputEntries().getFirst()).markOutput());
		widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
			ProcessingScreen.drawArrow(graphics, arrowX, slotY + 1, (float)(Util.getMillis() % duration) / duration);
			ProcessingScreen.drawIcon(graphics, this.station.block(), centerX, bounds.y + 2);
		}));
		Component amount = Component.translatable("gui.bigfatmod.metal_amount", display.ingots);
		widgets.add(Widgets.createLabel(new Point(centerX, bounds.y + 48), amount).centered().noShadow().color(0xFF404040, 0xFFBBBBBB));
		return widgets;
	}
}
