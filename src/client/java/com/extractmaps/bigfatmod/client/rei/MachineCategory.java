package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.machine.Machine;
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

/** Laid out like the machine's own screen. */
class MachineCategory implements DisplayCategory<MachineDisplay> {
	private static final int SLOT_SIZE = 18;
	private static final int MILLISECONDS_PER_TICK = 50;

	private final Machine machine;

	MachineCategory(Machine machine) {
		this.machine = machine;
	}

	@Override
	public CategoryIdentifier<MachineDisplay> getCategoryIdentifier() {
		return ReiPlugin.category(this.machine);
	}

	@Override
	public Component getTitle() {
		return this.machine.block().getName();
	}

	@Override
	public Renderer getIcon() {
		return EntryStacks.of(this.machine.block());
	}

	@Override
	public int getDisplayHeight() {
		return 62;
	}

	@Override
	public List<Widget> setupDisplay(MachineDisplay display, Rectangle bounds) {
		int centerX = bounds.getCenterX();
		int slotY = bounds.y + 25;
		int arrowX = centerX - ProcessingScreen.ARROW_WIDTH / 2;
		long duration = (long)display.time * MILLISECONDS_PER_TICK;

		List<Widget> widgets = new ArrayList<>();
		widgets.add(Widgets.createRecipeBase(bounds));
		for (int i = 0; i < display.getInputEntries().size(); i++) {
			// Filled from the slot next to the arrow.
			Point place = new Point(centerX - 54 - i % 2 * SLOT_SIZE, slotY - i / 2 * SLOT_SIZE);
			widgets.add(Widgets.createSlot(place).entries(display.getInputEntries().get(i)).markInput());
		}

		widgets.add(Widgets.createSlot(new Point(centerX + 38, slotY)).entries(display.getOutputEntries().getFirst()).markOutput());
		widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
			float progress = (float)(Util.getMillis() % duration) / duration;
			ProcessingScreen.drawArrow(graphics, arrowX, slotY + 1, progress);
			ProcessingScreen.drawIcon(graphics, this.machine.block(), centerX, bounds.y + 2);
		}));
		if (display.bonusChance > 0.0F) {
			Component bonus = Component.translatable("gui.bigfatmod.bonus_chance", Math.round(display.bonusChance * 100.0F));
			widgets.add(Widgets.createLabel(new Point(centerX, bounds.y + 48), bonus).centered().noShadow().color(0xFF404040, 0xFFBBBBBB));
		}

		return widgets;
	}
}
