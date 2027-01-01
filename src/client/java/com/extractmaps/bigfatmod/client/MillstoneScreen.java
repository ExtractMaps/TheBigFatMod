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
	private static final int ARROW_X = 57;
	private static final int ARROW_Y = 43;
	private static final int ARROW_WIDTH = 62;
	private static final int ARROW_HEIGHT = 15;
	private static final int STATUS_Y = 62;
	private static final int TEXT_COLOR = 0xFF404040;
	private static final int WARNING_COLOR = 0xFFA32222;

	private final ItemStack icon = new ItemStack(ModBlocks.MILLSTONE);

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

		int filled = Mth.ceil((float)this.menu.progress() * ARROW_WIDTH / MillstoneMenu.PROGRESS_STEPS);
		graphics.blit(GuiPipeline.TEXTURED, TEXTURE, x + ARROW_X, y + ARROW_Y, this.imageWidth, 0.0F, filled, ARROW_HEIGHT, 256, 256);

		graphics.pose().pushMatrix();
		graphics.pose().translate(x + this.imageWidth / 2 - 12, y + 17);
		graphics.pose().scale(1.5F, 1.5F);
		graphics.fakeItem(this.icon, 0, 0);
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
