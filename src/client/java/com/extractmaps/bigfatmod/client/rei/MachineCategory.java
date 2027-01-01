package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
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
import net.minecraft.world.item.ItemStack;

/** Laid out like the machine's own screen. */
class MachineCategory implements DisplayCategory<MachineDisplay> {
	private static final int SLOT_SIZE = 18;
	private static final int MILLISECONDS_PER_TICK = 50;

	private final MachineRecipe.Kind kind;
	private final ItemStack icon;
	private final Component title;

	/** @param icon what does the work. It stands above the arrow. */
	MachineCategory(MachineRecipe.Kind kind, ItemStack icon, Component title) {
		this.kind = kind;
		this.icon = icon;
		this.title = title;
	}

	@Override
	public CategoryIdentifier<MachineDisplay> getCategoryIdentifier() {
		return ReiPlugin.category(this.kind);
	}

	@Override
	public Component getTitle() {
		return this.title;
	}

	@Override
	public Renderer getIcon() {
		return EntryStacks.of(this.icon);
	}

	@Override
	public int getDisplayHeight() {
		return 50;
	}

	@Override
	public List<Widget> setupDisplay(MachineDisplay display, Rectangle bounds) {
		int centerX = bounds.getCenterX();
		int slotY = bounds.y + 25;
		int arrowX = centerX - ScreenParts.ARROW_WIDTH / 2;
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
			ScreenParts.drawArrow(graphics, arrowX, slotY + 1, progress);
			ScreenParts.drawIcon(graphics, this.icon, centerX, bounds.y + 2);
		}));
		return widgets;
	}
}
