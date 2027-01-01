package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.machine.Machine;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Input, a long arrow that fills up with the machine above it, and output. */
public class ProcessingScreen extends AbstractContainerScreen<ProcessingMenu> {
	private static final Identifier ONE_INPUT = BigFatMod.id("textures/gui/container/one_input.png");
	private static final Identifier FOUR_INPUTS = BigFatMod.id("textures/gui/container/four_inputs.png");
	public static final int ARROW_X = 57;
	public static final int ARROW_Y = 43;
	public static final int ARROW_WIDTH = 62;
	public static final int ARROW_HEIGHT = 15;
	private static final int FULL_ARROW_U = 176;
	private static final int STATUS_Y = 62;
	private static final int TEXT_COLOR = 0xFF404040;
	private static final int WARNING_COLOR = 0xFFA32222;

	private final Machine machine;

	public ProcessingScreen(Machine machine, ProcessingMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.machine = machine;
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
		Identifier texture = this.machine.inputs() == 1 ? ONE_INPUT : FOUR_INPUTS;
		graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

		drawArrow(graphics, x + ARROW_X, y + ARROW_Y, (float)this.menu.progress() / ProcessingMenu.PROGRESS_STEPS);
		drawIcon(graphics, this.machine.block(), x + this.imageWidth / 2, y + 17);
	}

	public boolean isOverArrow(int mouseX, int mouseY) {
		int x = mouseX - this.leftPos - ARROW_X;
		int y = mouseY - this.topPos - ARROW_Y;
		return x >= 0 && x < ARROW_WIDTH && y >= 0 && y < ARROW_HEIGHT;
	}

	/** The long arrow, filled from the left. Progress goes from 0 to 1. */
	public static void drawArrow(GuiGraphicsExtractor graphics, int x, int y, float progress) {
		graphics.blit(GuiPipeline.TEXTURED, ONE_INPUT, x, y, ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, ONE_INPUT, x, y, FULL_ARROW_U, 0.0F, Mth.ceil(progress * ARROW_WIDTH), ARROW_HEIGHT, 256, 256);
	}

	/** The machine at one and a half times its usual size. */
	public static void drawIcon(GuiGraphicsExtractor graphics, Block machine, int centerX, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX - 12, y);
		graphics.pose().scale(1.5F, 1.5F);
		graphics.fakeItem(new ItemStack(machine), 0, 0);
		graphics.pose().popMatrix();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component status = this.status();
		int width = this.font.width(status);
		int x = (this.imageWidth - width) / 2;
		graphics.text(this.font, status, x, STATUS_Y, this.menu.problem() != 0 ? WARNING_COLOR : TEXT_COLOR, false);

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= STATUS_Y && mouseY < STATUS_Y + this.font.lineHeight;
		if (hovered && this.menu.speed() == 0) {
			String hint = switch (this.menu.problem()) {
				case ProcessingMenu.OVERLOADED -> "gui.bigfatmod.overloaded.hint";
				case ProcessingMenu.JAMMED -> "gui.bigfatmod.jammed.hint";
				default -> this.machine == Machine.SAW ? "gui.bigfatmod.not_turning.hint.behind" : "gui.bigfatmod.not_turning.hint";
			};
			graphics.setTooltipForNextFrame(Component.translatable(hint), graphics.mouseX(), graphics.mouseY());
		}
	}

	private Component status() {
		return switch (this.menu.problem()) {
			case ProcessingMenu.OVERLOADED -> Component.translatable("gui.bigfatmod.overloaded");
			case ProcessingMenu.JAMMED -> Component.translatable("gui.bigfatmod.jammed");
			default -> this.menu.speed() == 0
				? Component.translatable("gui.bigfatmod.not_turning")
				: Component.translatable("gui.bigfatmod.turning", this.menu.speed());
		};
	}
}
