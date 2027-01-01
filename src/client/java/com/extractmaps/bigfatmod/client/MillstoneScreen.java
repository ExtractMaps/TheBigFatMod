package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.tech.MillstoneMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Input, a long arrow that fills up with the millstone above it, and output. */
public class MillstoneScreen extends AbstractContainerScreen<MillstoneMenu> {
	private static final Identifier TEXTURE = BigFatMod.id("textures/gui/container/millstone.png");
	public static final int ARROW_X = 57;
	public static final int ARROW_Y = 43;
	public static final int ARROW_WIDTH = 62;
	public static final int ARROW_HEIGHT = 15;
	private static final int FULL_ARROW_U = 176;
	private static final int STATUS_Y = 62;
	private static final int TEXT_COLOR = 0xFF404040;
	private static final int WARNING_COLOR = 0xFFA32222;

	public MillstoneScreen(MillstoneMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	public void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

		drawArrow(graphics, x + ARROW_X, y + ARROW_Y, (float)this.menu.progress() / MillstoneMenu.PROGRESS_STEPS);
		drawIcon(graphics, x + this.imageWidth / 2, y + 17);
	}

	/** The long arrow, filled from the left. Progress goes from 0 to 1. */
	public static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, float progress) {
		graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, FULL_ARROW_U, 0.0F, Mth.ceil(progress * ARROW_WIDTH), ARROW_HEIGHT, 256, 256);
	}

	/** The millstone at one and a half times its usual size. */
	public static void drawIcon(GuiGraphicsExtractor graphics, int centerX, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX - 12, y);
		graphics.pose().scale(1.5F, 1.5F);
		graphics.fakeItem(new ItemStack(ModBlocks.MILLSTONE), 0, 0);
		graphics.pose().popMatrix();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component status = this.status();
		int width = this.font.width(status);
		int x = (this.imageWidth - width) / 2;
		graphics.text(this.font, status, x, STATUS_Y, this.menu.isOverloaded() ? WARNING_COLOR : TEXT_COLOR, false);

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= STATUS_Y && mouseY < STATUS_Y + this.font.lineHeight;
		if (hovered && this.menu.speed() == 0) {
			String hint = this.menu.isOverloaded() ? "gui.bigfatmod.overloaded.hint" : "gui.bigfatmod.not_turning.hint";
			graphics.setTooltipForNextFrame(Component.translatable(hint), graphics.mouseX(), graphics.mouseY());
		}
	}

	private Component status() {
		if (this.menu.isOverloaded()) {
			return Component.translatable("gui.bigfatmod.overloaded");
		}

		return this.menu.speed() == 0
			? Component.translatable("gui.bigfatmod.not_turning")
			: Component.translatable("gui.bigfatmod.turning", this.menu.speed());
	}
}
