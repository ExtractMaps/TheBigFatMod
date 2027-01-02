package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.client.hud.Small;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Gives a saved place its name, letter and colour. */
public class PlaceScreen extends Screen {
	private static final int WIDTH = 190;
	private static final int HEIGHT = 132;
	private static final int SWATCH = 16;
	private static final int LONGEST_NAME = 32;
	@Nullable
	private final Screen lastScreen;
	@Nullable
	private final Place before;
	private final GlobalPos pos;
	private String name;
	private String letter;
	/** True as soon as the player typed a letter, which then no longer follows the name. */
	private boolean ownLetter;
	private int color;
	private boolean visible;
	@Nullable
	private EditBox letterBox;

	/** @param before the place to change, or null for a new one */
	public PlaceScreen(@Nullable Screen lastScreen, GlobalPos pos, @Nullable Place before) {
		super(Component.translatable(before == null ? "screen.bigfatmod.place.new" : "screen.bigfatmod.place.edit"));
		this.lastScreen = lastScreen;
		this.before = before;
		this.pos = pos;
		this.name = before == null ? "" : before.name();
		this.letter = before == null ? "" : before.letter();
		this.ownLetter = before != null && !before.letter().equals(Place.letterOf(before.name()));
		this.color = before == null ? Place.COLORS[WorldMapper.places().list().size() % Place.COLORS.length] : before.color();
		this.visible = before == null || before.visible();
	}

	private int left() {
		return (this.width - WIDTH) / 2;
	}

	private int top() {
		return (this.height - HEIGHT) / 2;
	}

	@Override
	protected void init() {
		int left = this.left() + 8;
		int top = this.top();
		EditBox nameBox = new EditBox(this.font, left, top + 20, 142, 18, Component.translatable("screen.bigfatmod.place.name"));
		nameBox.setMaxLength(LONGEST_NAME);
		nameBox.setHint(Component.translatable("screen.bigfatmod.place.name"));
		nameBox.setValue(this.name);
		this.letterBox = new EditBox(this.font, left + 148, top + 20, 26, 18, Component.translatable("screen.bigfatmod.place.letter"));
		this.letterBox.setMaxLength(2);
		this.letterBox.setValue(this.letter);
		nameBox.setResponder(text -> {
			this.name = text;
			if (!this.ownLetter) {
				this.letterBox.setValue(text.isBlank() ? "" : Place.letterOf(text));
				this.ownLetter = false;
			}
		});
		this.letterBox.setResponder(text -> {
			this.letter = text;
			this.ownLetter = !text.isBlank() && !text.equals(Place.letterOf(this.name));
		});
		this.addRenderableWidget(nameBox);
		this.addRenderableWidget(this.letterBox);
		this.setInitialFocus(nameBox);

		this.addRenderableWidget(
			CycleButton.onOffBuilder(this.visible)
				.create(left, top + 78, WIDTH - 16, 20, Component.translatable("screen.bigfatmod.place.visible"), (button, on) -> this.visible = on)
		);
		int buttons = this.before == null ? 2 : 3;
		int width = (WIDTH - 16 - 4 * (buttons - 1)) / buttons;
		this.addRenderableWidget(Button.builder(Component.translatable("screen.bigfatmod.place.save"), button -> this.save()).bounds(left, top + 103, width, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).bounds(left + width + 4, top + 103, width, 20).build());
		if (this.before != null) {
			this.addRenderableWidget(Button.builder(Component.translatable("selectWorld.delete"), button -> {
				WorldMapper.places().replace(this.before, null);
				this.onClose();
			}).bounds(left + 2 * (width + 4), top + 103, width, 20).build());
		}
	}

	private void save() {
		String name = this.name.isBlank() ? Component.translatable("screen.bigfatmod.place.unnamed").getString() : this.name.trim();
		String letter = this.letter.isBlank() ? Place.letterOf(name) : this.letter.trim();
		if (WorldMapper.places() != null) {
			WorldMapper.places().replace(this.before, new Place(this.pos, name, letter, this.color, this.visible));
		}
		this.onClose();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.lastScreen);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int left = this.left();
		int top = this.top();
		Minimap.panel(graphics, left, top, WIDTH, HEIGHT);
		graphics.text(this.font, this.title, left + 8, top + 7, 0xFF404040, false);
		BlockPos at = this.pos.pos();
		Component text = Component.literal(at.getX() + ", " + at.getY() + ", " + at.getZ());
		Small.text(graphics, this.font, text, left + WIDTH - 8, top + 8, 0xFFFFFFFF, 1);
		for (int i = 0; i < Place.COLORS.length; i++) {
			int x = this.swatch(i);
			int y = top + 46;
			boolean chosen = Place.COLORS[i] == this.color;
			graphics.fill(x - 1, y - 1, x + SWATCH + 1, y + SWATCH + 1, chosen ? 0xFFFFFFFF : 0xFF373737);
			graphics.fill(x, y, x + SWATCH, y + SWATCH, 0xFF000000 | Place.COLORS[i]);
			if (chosen) {
				String shown = this.letter.isBlank() ? "?" : this.letter.trim();
				graphics.text(this.font, shown, x + (SWATCH - this.font.width(shown) + 1) / 2, y + 4, 0xFFFFFFFF);
			}
		}
	}

	private int swatch(int index) {
		return this.left() + 9 + index * 22;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = 0; i < Place.COLORS.length; i++) {
			int x = this.swatch(i);
			int y = this.top() + 46;
			if (event.x() >= x && event.x() < x + SWATCH && event.y() >= y && event.y() < y + SWATCH) {
				this.color = Place.COLORS[i];
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation() && this.getFocused() instanceof EditBox) {
			this.save();
			return true;
		}
		return super.keyPressed(event);
	}

	/** Saves the spot where the player stands. */
	public static void openHere(Minecraft client) {
		if (WorldMapper.places() != null) {
			client.gui.setScreen(new PlaceScreen(client.gui.screen(), GlobalPos.of(client.level.dimension(), client.player.blockPosition()), null));
		}
	}
}
