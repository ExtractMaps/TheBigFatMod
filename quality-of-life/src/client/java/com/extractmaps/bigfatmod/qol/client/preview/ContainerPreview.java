package com.extractmaps.bigfatmod.qol.client.preview;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.jspecify.annotations.Nullable;

/**
 * Shows the slots of a shulker box, or of any other item that carries items in the same way, in its tooltip.
 *
 * @param color of the slots
 */
public record ContainerPreview(NonNullList<ItemStack> items, int color) implements TooltipComponent {
	private static final int COLUMNS = 9;
	private static final int SLOT = 18;
	private static final int SHULKER_SLOTS = 27;
	private static final int PLAIN = 0x8A929B;

	public static void init() {
		ClientTooltipComponentCallback.EVENT.register(component -> component instanceof ContainerPreview preview ? new Picture(preview) : null);
	}

	/** Null if there is nothing in it, or nothing that could hold items. */
	@Nullable
	public static ContainerPreview of(ItemStack stack) {
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (!Setting.CONTAINER_PREVIEW.isOn() || contents == null || contents.nonEmptyItemCopyStream().findAny().isEmpty()) {
			return null;
		}

		int slots = contents.size();
		int color = PLAIN;
		if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock shulker) {
			slots = Math.max(slots, SHULKER_SLOTS);
			color = shulker.defaultMapColor().col;
		}
		NonNullList<ItemStack> items = NonNullList.withSize(slots, ItemStack.EMPTY);
		contents.copyInto(items);
		return new ContainerPreview(items, color);
	}

	private record Picture(ContainerPreview preview) implements ClientTooltipComponent {
		private int columns() {
			return Math.min(COLUMNS, this.preview.items.size());
		}

		@Override
		public int getWidth(Font font) {
			return this.columns() * SLOT;
		}

		@Override
		public int getHeight(Font font) {
			return (this.preview.items.size() + COLUMNS - 1) / COLUMNS * SLOT + 4;
		}

		@Override
		public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
			int edge = 0x90000000 | this.preview.color;
			int inside = 0x38000000 | this.preview.color;
			for (int i = 0; i < this.preview.items.size(); i++) {
				int left = x + i % COLUMNS * SLOT;
				int top = y + 1 + i / COLUMNS * SLOT;
				graphics.fill(left, top, left + SLOT - 1, top + SLOT - 1, edge);
				graphics.fill(left + 1, top + 1, left + SLOT - 2, top + SLOT - 2, 0xFF14161A);
				graphics.fill(left + 1, top + 1, left + SLOT - 2, top + SLOT - 2, inside);
				ItemStack item = this.preview.items.get(i);
				if (!item.isEmpty()) {
					graphics.fakeItem(item, left + 1, top + 1);
					graphics.itemDecorations(font, item, left + 1, top + 1);
				}
			}
		}
	}
}
