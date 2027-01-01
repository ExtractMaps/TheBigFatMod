package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.CellItem;
import com.extractmaps.bigfatmod.storage.CellStock;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** How full a cell is, as a bar with a few words above it. */
final class CellBar {
	private static final float SCALE = 0.75F;

	private CellBar() {
	}

	static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y, int width) {
		if (!(stack.getItem() instanceof CellItem cell)) {
			return;
		}

		CellContents contents = stack.getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY);
		float fill = (float)((double)contents.entries().stream().mapToLong(CellContents.Entry::amount).sum() / cell.capacity());
		int kinds = contents.entries().size();
		Component text = kinds >= CellStock.MAX_KINDS
			? Component.translatable("gui.bigfatmod.cell.no_kinds")
			: Component.translatable(kinds == 1 ? "gui.bigfatmod.cell.fill_one" : "gui.bigfatmod.cell.fill", fill > 0.0F && fill < 0.01F ? "<1" : (int)(fill * 100), kinds);
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y + 1);
		graphics.pose().scale(SCALE, SCALE);
		graphics.text(font, text, 0, 0, ScreenParts.TEXT_COLOR, false);
		graphics.pose().popMatrix();
		ScreenParts.drawFill(graphics, x, y + 10, width, 4, fill);
	}
}
