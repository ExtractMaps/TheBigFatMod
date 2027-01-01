package com.extractmaps.bigfatmod.client.network;

import com.mojang.blaze3d.platform.InputConstants;
import com.extractmaps.bigfatmod.client.ScreenParts;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.function.LongConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Asks for a number. Players can also type a sum, such as 3*64/2. */
public class AmountScreen extends ChildScreen {
	private static final int OK_COLOR = 0xFF2E7D32;

	private final ItemStack icon;
	private final Component confirm;
	private final long min;
	private final long max;
	private final int[] steps;
	private final LongConsumer done;
	private EditBox box;
	private Button doneButton;
	private String text;

	/** @param done called after the screen has gone back */
	public AmountScreen(PanelScreen<?> parent, Component title, ItemStack icon, long start, long min, long max, int[] steps, Component confirm, LongConsumer done) {
		super(parent, title, 176, 92);
		this.icon = icon;
		this.text = Long.toString(start);
		this.min = min;
		this.max = max;
		this.steps = steps;
		this.confirm = confirm;
		this.done = done;
	}

	@Override
	protected void init() {
		super.init();
		this.box = new EditBox(this.font, this.left + 32, this.top + 27, 66, 16, this.title);
		this.box.setMaxLength(40);
		this.box.setValue(this.text);
		this.box.setResponder(text -> {
			this.text = text;
			this.doneButton.active = this.value().isPresent();
		});
		this.addRenderableWidget(this.box);
		for (int i = 0; i < this.steps.length; i++) {
			int step = this.steps[i];
			int width = 22;
			this.addButton(102 + i * 23, 18, width, 16, Component.literal("+" + step), () -> this.add(step));
			this.addButton(102 + i * 23, 36, width, 16, Component.literal("-" + step), () -> this.add(-step));
		}

		this.addButton(8, 66, 76, 18, Component.translatable("gui.cancel"), this::back);
		this.doneButton = this.addButton(92, 66, 76, 18, this.confirm, this::confirm);
		this.doneButton.active = this.value().isPresent();
		this.setInitialFocus(this.box);
		this.box.moveCursorToEnd(false);
		this.box.setHighlightPos(0);
	}

	private void add(int step) {
		long now = this.value().orElse(0);
		// From 1 to 10 instead of 11, because people want round numbers.
		long next = now == 1 && step > 1 && this.min >= 0 ? step : now + step;
		this.box.setValue(Long.toString(Math.clamp(next, this.min, this.max)));
	}

	private OptionalLong value() {
		OptionalLong value = Sum.read(this.text);
		return value.isPresent() && (value.getAsLong() < this.min || value.getAsLong() > this.max) ? OptionalLong.empty() : value;
	}

	private void confirm() {
		this.value().ifPresent(value -> {
			this.back();
			this.done.accept(value);
		});
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
			this.confirm();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		ScreenParts.drawSlot(graphics, this.left + 10, this.top + 27, false);
		graphics.fakeItem(this.icon, this.left + 10, this.top + 27);
		OptionalLong value = this.value();
		Component line = value.isPresent()
			? Component.literal("= " + String.format(Locale.ROOT, "%,d", value.getAsLong()))
			: Component.translatable("gui.bigfatmod.amount.wrong", String.format(Locale.ROOT, "%,d", this.min), String.format(Locale.ROOT, "%,d", this.max));
		this.text(graphics, line, 32, 48 + (value.isPresent() ? 0 : 6), value.isPresent() ? OK_COLOR : ScreenParts.WARNING_COLOR);
	}
}
