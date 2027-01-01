package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.BlueprintItem;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** A blueprint with a small picture of what it makes, for screens where there are many of them. */
final class BlueprintLook {
	private static final float SIZE = 0.6F;

	private BlueprintLook() {
	}

	static void draw(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		graphics.fakeItem(stack, x, y);
		drawResult(graphics, stack, x, y);
	}

	static void drawResult(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		Blueprint blueprint = BlueprintItem.read(stack);
		if (blueprint != null) {
			graphics.nextStratum();
			graphics.pose().pushMatrix();
			graphics.pose().translate(x + 16 - 16 * SIZE, y + 16 - 16 * SIZE);
			graphics.pose().scale(SIZE, SIZE);
			graphics.fakeItem(Ghosts.show(blueprint.main()).copyWithCount(1), 0, 0);
			graphics.pose().popMatrix();
		}
	}
}
