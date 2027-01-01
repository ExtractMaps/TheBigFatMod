package com.extractmaps.bigfatmod.qol.client;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A square button that is only a picture. It has a second picture for when the mouse is on it. */
public class IconButton extends AbstractButton {
	private final Identifier sprite;
	private final Identifier highlightedSprite;
	private final Runnable action;

	public IconButton(int size, String sprite, Component name, Runnable action) {
		super(0, 0, size, size, name);
		this.sprite = QualityOfLife.id("button/" + sprite);
		this.highlightedSprite = QualityOfLife.id("button/" + sprite + "_highlighted");
		this.action = action;
		this.setTooltip(Tooltip.create(name));
	}

	@Override
	public void onPress(InputWithModifiers input) {
		this.action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		graphics.blitSprite(
			GuiPipeline.TEXTURED, this.isHighlighted() ? this.highlightedSprite : this.sprite, this.getX(), this.getY(), this.getWidth(), this.getHeight()
		);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
