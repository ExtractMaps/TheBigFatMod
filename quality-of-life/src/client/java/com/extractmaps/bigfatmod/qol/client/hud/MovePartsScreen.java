package com.extractmaps.bigfatmod.qol.client.hud;

import com.extractmaps.bigfatmod.qol.client.ClientSettings;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Shows every movable part with a frame around it. Dragging moves a part, and the mouse wheel changes its size. */
public class MovePartsScreen extends Screen {
	private static final Component HELP = Component.translatable("screen.bigfatmod.move_parts.help");
	private final Screen lastScreen;
	private final Map<HudPart, ScreenRectangle> frames = new EnumMap<>(HudPart.class);
	@Nullable
	private HudPart held;
	private double holdX;
	private double holdY;

	public MovePartsScreen(Screen lastScreen) {
		super(Component.translatable("options.bigfatmod.move_parts"));
		this.lastScreen = lastScreen;
	}

	@Override
	protected void init() {
		HudPart.moving = true;
		int y = this.height / 2;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 104, y, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("controls.reset"), button -> {
			for (HudPart part : HudPart.values()) {
				part.reset();
			}
		}).bounds(this.width / 2 + 4, y, 100, 20).build());
	}

	@Override
	public void removed() {
		HudPart.moving = false;
		ClientSettings.save();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.lastScreen);
	}

	/** The game behind it stays visible. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		this.frames.clear();
		for (HudPart part : HudPart.values()) {
			ScreenRectangle area = part.draw(graphics, this.minecraft, true);
			if (area != null) {
				this.frames.put(part, area);
			}
		}
		graphics.nextStratum();
		HudPart hovered = this.held != null ? this.held : this.at(graphics.mouseX(), graphics.mouseY());
		this.frames.forEach((part, area) -> {
			boolean on = part.setting().isOn();
			int color = part == hovered ? 0xFFFFFFFF : on ? 0xFF8FC0FF : 0xFFA0A0A0;
			graphics.fill(area.left(), area.top(), area.right(), area.bottom(), on ? 0x303E8BE0 : 0x60404040);
			graphics.outline(area.left(), area.top(), area.width(), area.height(), color);
			Component label = on ? part.label() : Component.translatable("screen.bigfatmod.move_parts.off", part.label());
			if (part == hovered) {
				label = label.copy().append(" " + Math.round(part.scale() * 100) + "%");
			}
			int width = (int)(this.font.width(label) * Small.SCALE) + 5;
			int left = Math.clamp(area.left(), 0, Math.max(0, this.width - width));
			int top = area.top() > this.height / 2 ? area.top() - 9 : area.bottom();
			graphics.fill(left, top, left + width, top + 9, on ? 0xFF2F5FA3 : 0xFF555555);
			Small.text(graphics, this.font, label, left + 3, top + 2, Small.WHITE, 0);
		});
		graphics.nextStratum();
		graphics.centeredText(this.font, HELP, this.width / 2, this.height / 2 - 16, Small.WHITE);
		super.extractRenderState(graphics);
	}

	@Nullable
	private HudPart at(double x, double y) {
		HudPart found = null;
		for (var frame : this.frames.entrySet()) {
			if (frame.getValue().containsPoint((int)x, (int)y)) {
				found = frame.getKey();
			}
		}
		return found;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		this.held = this.at(event.x(), event.y());
		if (this.held != null) {
			ScreenRectangle area = this.frames.get(this.held);
			this.holdX = event.x() - area.left();
			this.holdY = event.y() - area.top();
		}
		return this.held != null;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.held == null) {
			return super.mouseDragged(event, dx, dy);
		}
		this.held.moveTo((float)(event.x() - this.holdX), (float)(event.y() - this.holdY), this.width, this.height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.held = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		HudPart part = this.at(x, y);
		if (part == null || scrollY == 0) {
			return super.mouseScrolled(x, y, scrollX, scrollY);
		}
		part.resize(scrollY);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
