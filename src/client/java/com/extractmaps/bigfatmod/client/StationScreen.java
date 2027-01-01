package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlockEntity;
import com.extractmaps.bigfatmod.steam.Mould;
import com.extractmaps.bigfatmod.steam.Station;
import com.extractmaps.bigfatmod.steam.StationMenu;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** The screens of the steam age. They look like those of the turning machines, with a gauge for each fluid. */
public class StationScreen extends AbstractContainerScreen<StationMenu> {
	private record Gauge(int x, int width) {
	}

	private static final int GAUGE_Y = 17;
	private static final int GAUGE_HEIGHT = 41;
	private static final int FLAME_X = 81;
	private static final int FLAME_Y = 24;
	private static final int FLAME_SIZE = 14;
	private static final int STATUS_Y = 62;
	private static final int TEXT_COLOR = 0xFF404040;
	private static final int BUTTON_X = 148;
	private static final int BUTTON_SIZE = 20;
	private static final List<ItemStack> MOULD_ICONS = List.of(
		new ItemStack(ModItems.BRONZE_INGOT), new ItemStack(ModItems.BRONZE_PLATE), new ItemStack(ModItems.BRONZE_GEAR)
	);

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
			case CRUCIBLE -> List.of(new Gauge(126, 16));
			case CASTING_TABLE -> List.of(new Gauge(34, 16));
			case STEAM_HAMMER -> List.of(new Gauge(12, 10));
		};
	}

	private static String name(Station station) {
		return station.name().toLowerCase(Locale.ROOT);
	}

	@Override
	public void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
		if (this.station == Station.CASTING_TABLE) {
			for (Mould mould : Mould.values()) {
				this.addButton(Component.empty(), "gui.bigfatmod.mould." + mould.getSerializedName(), BUTTON_X, 16 + mould.ordinal() * 21, BUTTON_SIZE, mould.ordinal());
			}

			this.addButton(Component.literal("X"), "gui.bigfatmod.pour_away", 14, 44, 14, StationMenu.BUTTON_EMPTY);
		} else if (this.station == Station.CRUCIBLE) {
			this.addButton(Component.literal("X"), "gui.bigfatmod.pour_away", 148, 44, 14, StationMenu.BUTTON_EMPTY);
		}
	}

	private void addButton(Component label, String tooltip, int x, int y, int size, int id) {
		this.addRenderableWidget(
			Button.builder(label, button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
				.bounds(this.leftPos + x, this.topPos + y, size, size)
				.tooltip(Tooltip.create(Component.translatable(tooltip)))
				.build()
		);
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

		float progress = (float)this.menu.progress() / StationMenu.STEPS;
		if (this.station == Station.FIREBOX) {
			int burning = (int)Math.ceil(progress * FLAME_SIZE);
			int top = FLAME_SIZE - burning;
			graphics.blit(GuiPipeline.TEXTURED, this.texture, x + FLAME_X, y + FLAME_Y + top, 176.0F, 16.0F + top, FLAME_SIZE, burning, 256, 256);
			return;
		}

		if (this.station == Station.BOILER) {
			// Boiling goes on all the time, so the arrow just keeps filling while it does.
			progress = this.menu.status() == BoilerCasingBlockEntity.STATUS_BOILING ? Util.getMillis() % 2000 / 2000.0F : 0.0F;
		}

		ProcessingScreen.drawArrow(graphics, x + ProcessingScreen.ARROW_X, y + ProcessingScreen.ARROW_Y, progress);
		ProcessingScreen.drawIcon(graphics, this.station.block(), x + this.imageWidth / 2, y + 17);
	}

	/** Drawn over the buttons. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		Component status = this.status();
		graphics.text(this.font, status, (this.imageWidth - this.font.width(status)) / 2, STATUS_Y, TEXT_COLOR, false);
		if (this.station == Station.CASTING_TABLE) {
			for (int i = 0; i < MOULD_ICONS.size(); i++) {
				int y = 16 + i * 21;
				graphics.fakeItem(MOULD_ICONS.get(i), BUTTON_X + 2, y + 2);
				if (this.menu.extra() == i) {
					frame(graphics, BUTTON_X, y, BUTTON_SIZE);
				}
			}
		}

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		for (int i = 0; i < this.gauges.size(); i++) {
			Gauge gauge = this.gauges.get(i);
			if (mouseX >= gauge.x && mouseX < gauge.x + gauge.width && mouseY >= GAUGE_Y && mouseY < GAUGE_Y + GAUGE_HEIGHT) {
				graphics.setTooltipForNextFrame(this.font, this.describe(i).stream().map(Component::getVisualOrderText).toList(), graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	private static void frame(GuiGraphicsExtractor graphics, int x, int y, int size) {
		int color = 0xFFFFFFFF;
		graphics.fill(x, y, x + size, y + 1, color);
		graphics.fill(x, y + size - 1, x + size, y + size, color);
		graphics.fill(x, y, x + 1, y + size, color);
		graphics.fill(x + size - 1, y, x + size, y + size, color);
	}

	private List<Component> describe(int tank) {
		int amount = this.menu.amount(tank);
		if (amount == 0) {
			return List.of(Component.translatable("gui.bigfatmod.empty"));
		}

		Fluid fluid = this.menu.fluid(tank);
		boolean metal = ModFluids.isMetal(fluid);
		// There are 9 ingots in a bucket.
		float shown = (float)amount / StationMenu.PER_BUCKET * (metal ? 9 : 1);
		return List.of(
			FluidVariantAttributes.getName(FluidVariant.of(fluid)), Component.translatable(metal ? "gui.bigfatmod.ingots" : "gui.bigfatmod.buckets", number(shown))
		);
	}

	private static String number(float value) {
		String text = String.format(Locale.ROOT, "%.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}

	private Component status() {
		if (this.station == Station.BOILER && this.menu.status() == BoilerCasingBlockEntity.STATUS_BOILING) {
			return Component.translatable("gui.bigfatmod.boiler.making", number(this.menu.extra() * 20 / 1000.0F));
		}

		return Component.translatable("gui.bigfatmod." + name(this.station) + "." + this.menu.status());
	}

	public boolean isOverArrow(int mouseX, int mouseY) {
		int x = mouseX - this.leftPos - ProcessingScreen.ARROW_X;
		int y = mouseY - this.topPos - ProcessingScreen.ARROW_Y;
		return x >= 0 && x < ProcessingScreen.ARROW_WIDTH && y >= 0 && y < ProcessingScreen.ARROW_HEIGHT;
	}
}
