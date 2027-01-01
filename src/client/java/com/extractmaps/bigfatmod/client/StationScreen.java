package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlockEntity;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

/** The firebox and the boiler, with a gauge for each fluid. */
public class StationScreen extends AbstractContainerScreen<StationMenu> {
	private record Gauge(int x, int width) {
	}

	private static final int GAUGE_Y = 17;
	private static final int GAUGE_HEIGHT = 41;
	private static final int FLAME_X = 81;
	private static final int FLAME_Y = 24;
	private static final int STATUS_Y = 62;

	private final Station station;
	private final Identifier texture;
	private final List<Gauge> gauges;

	public StationScreen(Station station, StationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.station = station;
		this.texture = BigFatMod.id("textures/gui/container/" + name(station) + ".png");
		this.gauges = switch (station) {
			case FIREBOX -> List.of();
			case BOILER -> List.of(new Gauge(34, 16), new Gauge(126, 16));
		};
	}

	private static String name(Station station) {
		return station.name().toLowerCase(Locale.ROOT);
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
		graphics.blit(GuiPipeline.TEXTURED, this.texture, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		for (int i = 0; i < this.gauges.size(); i++) {
			Gauge gauge = this.gauges.get(i);
			int filled = Math.ceilDiv(this.menu.fill(i) * GAUGE_HEIGHT, StationMenu.STEPS);
			FluidSprites.drawGauge(graphics, this.menu.fluid(i), x + gauge.x, y + GAUGE_Y, gauge.width, GAUGE_HEIGHT, filled);
		}

		if (this.station == Station.FIREBOX) {
			ScreenParts.drawFlame(graphics, x + FLAME_X, y + FLAME_Y, (float)this.menu.progress() / StationMenu.STEPS);
			return;
		}

		// Boiling goes on all the time, so the arrow just keeps filling while it does.
		float filled = this.menu.status() == BoilerCasingBlockEntity.STATUS_BOILING ? Util.getMillis() % 2000 / 2000.0F : 0.0F;
		ScreenParts.drawArrow(graphics, x + ScreenParts.ARROW_X, y + ScreenParts.ARROW_Y - 2, filled);
		ScreenParts.drawIcon(graphics, this.station.block(), x + this.imageWidth / 2, y + 17);
	}

		@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component status = this.station.statusText(this.menu.status(), this.menu.extra());
		graphics.text(this.font, status, (this.imageWidth - this.font.width(status)) / 2, STATUS_Y, ScreenParts.TEXT_COLOR, false);

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		for (int i = 0; i < this.gauges.size(); i++) {
			Gauge gauge = this.gauges.get(i);
			if (mouseX >= gauge.x && mouseX < gauge.x + gauge.width && mouseY >= GAUGE_Y && mouseY < GAUGE_Y + GAUGE_HEIGHT) {
				graphics.setTooltipForNextFrame(this.font, this.describe(i).stream().map(Component::getVisualOrderText).toList(), graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	private List<Component> describe(int tank) {
		int amount = this.menu.amount(tank);
		if (amount == 0) {
			return List.of(Component.translatable("gui.bigfatmod.empty"));
		}

		Fluid fluid = this.menu.fluid(tank);
		return List.of(
			FluidVariantAttributes.getName(FluidVariant.of(fluid)), Component.translatable("gui.bigfatmod.buckets", number((float)amount / StationMenu.PER_BUCKET))
		);
	}

	private static String number(float value) {
		String text = String.format(Locale.ROOT, "%.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}
}
