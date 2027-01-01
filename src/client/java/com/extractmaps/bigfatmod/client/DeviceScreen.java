package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.machine.CountedIngredient;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.machine.DeviceStatus;
import com.extractmaps.bigfatmod.machine.LaserDrillBlockEntity;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.machine.SteamTurbineBlockEntity;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Input, a long arrow with the machine above it, and output. What that is depends on the device: items, steam or power. */
public class DeviceScreen extends AbstractContainerScreen<DeviceMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	private static final int GAUGE_Y = 18;
	private static final int USER_GAUGE_HEIGHT = 48;
	/** Lower, because the status line runs below these. */
	private static final int GAUGE_HEIGHT = 41;
	private static final int USER_GAUGE_X = 9;
	private static final int USER_GAUGE_WIDTH = 10;
	private static final int STEAM_X = 36;
	private static final int MADE_X = 134;
	private static final int WIDE_GAUGE = 16;
	private static final int BAR_X = 9;
	private static final int BAR_Y = 42;
	private static final int BAR_WIDTH = 158;
	private static final int BAR_HEIGHT = 14;
	private static final int BUTTON_SIZE = 20;
	private static final int BUTTON_X = -BUTTON_SIZE - 2;
	private static final int LANE_ARROW_WIDTH = 24;
	private static final int TICKS_PER_SECOND = 20;
	private static final int MAP_X = 26;
	private static final int MAP_Y = 20;
	private static final int MAP_SIZE = 52;
	private static final int DRILL_MIDDLE = 95;

	private final Device device;
	private Button modeButton;
	private Button ejectButton;
	/** Picks what an etcher makes. Only there while its items are enough for several things. */
	private Button choiceButton;
	/** Whether a laser drill takes only ores. */
	public static final int CARDS_WIDTH = 26;
	private Button whatButton;
	private List<MachineRecipe> recipes = List.of();

	public DeviceScreen(Device device, DeviceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT + DeviceMenu.extraHeight(device));
		this.device = device;
	}

	private boolean isBattery() {
		return this.device.role() == PowerHolder.Role.STORES;
	}

	private boolean makesPower() {
		return this.device.role() == PowerHolder.Role.MAKES;
	}

	private boolean isDrill() {
		return this.device == Device.LASER_DRILL;
	}

	@Override
	public void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
		this.modeButton = this.device.hasMode() ? this.addSideButton(0, DeviceMenu.BUTTON_MODE) : null;
		this.ejectButton = this.device.hasOutput() ? this.addSideButton(1, DeviceMenu.BUTTON_EJECT) : null;
		this.choiceButton = this.device == Device.ETCHER || this.isDrill() ? this.addSideButton(2, DeviceMenu.BUTTON_CHOICE) : null;
		this.whatButton = this.isDrill() ? this.addSideButton(3, DeviceMenu.BUTTON_WHAT) : null;
		this.updateChoice();
	}

	private Button addSideButton(int place, int id) {
		return this.addRenderableWidget(
			Button.builder(Component.empty(), button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
				.bounds(this.leftPos + BUTTON_X, this.topPos + sideButtonY(place), BUTTON_SIZE, BUTTON_SIZE)
				.build()
		);
	}

	private static int sideButtonY(int place) {
		return 6 + place * (BUTTON_SIZE + 2);
	}

	/** How many buttons stand to the left of the panel. */
	public int sideButtons() {
		if (this.isDrill() || !this.device.hasMode()) {
			return this.isDrill() ? 4 : 0;
		}

		return this.choiceButton != null && this.choiceButton.isVisible() ? 3 : this.device.hasOutput() ? 2 : 1;
	}

	/** How far the slots for cards reach down. */
	public int cardsBottom() {
		return this.menu.cardSlots() > 0 ? this.menu.cardSlots() * 18 + 11 : 0;
	}

	public int right() {
		return this.leftPos + this.imageWidth;
	}

	public int left() {
		return this.leftPos;
	}

	public int top() {
		return this.topPos;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.updateChoice();
		if (this.modeButton != null) {
			this.modeButton.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.redstone." + this.menu.mode().name().toLowerCase(Locale.ROOT))));
		}

		if (this.ejectButton != null) {
			this.ejectButton.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.eject." + (this.menu.ejects() ? "on" : "off"))));
		}
	}

	private void updateChoice() {
		if (this.isDrill()) {
			int width = this.drillWidth();
			this.choiceButton.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.drill.area", width, width)));
			this.whatButton.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.drill." + (this.takesEverything() ? "everything" : "ores"))));
			return;
		}

		this.recipes = this.menu.recipes();
		if (this.choiceButton != null) {
			this.choiceButton.setVisible(this.recipes.size() > 1);
			if (this.choiceButton.isVisible()) {
				this.choiceButton.setTooltip(Tooltip.create(Component.translatable("gui.bigfatmod.choice", this.recipe().result().create().getHoverName())));
			}
		}
	}

	private int drillWidth() {
		return LaserDrillBlockEntity.SIZES.get((int)this.menu.value(Value.CHOICE));
	}

	private boolean takesEverything() {
		return this.menu.value(Value.FLUID) != 0;
	}

	/** What the machine is making. Only call this while there are recipes. */
	private MachineRecipe recipe() {
		return this.recipes.get((int)(this.menu.value(Value.CHOICE) % this.recipes.size()));
	}

	private float fill() {
		return (float)this.menu.value(Value.STORED) / Math.max(1, this.menu.value(Value.CAPACITY));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		int center = x + this.imageWidth / 2;
		boolean tall = DeviceMenu.extraHeight(this.device) > 0;
		graphics.blit(GuiPipeline.TEXTURED, tall ? ScreenParts.TALL_PANEL : ScreenParts.PANEL, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		for (int i = 0; i < this.device.slots(); i++) {
			var slot = this.menu.getSlot(i);
			ScreenParts.drawSlot(graphics, x + slot.x, y + slot.y, i >= this.device.inputs() && this.device.lanes() == 1);
		}

		if (this.menu.cardSlots() > 0) {
			ScreenParts.drawPanel(graphics, x + this.imageWidth, y + 3, CARDS_WIDTH, this.menu.cardSlots() * 18 + 8);
			for (int i = this.menu.slots.size() - this.menu.cardSlots(); i < this.menu.slots.size(); i++) {
				var slot = this.menu.getSlot(i);
				ScreenParts.drawSlot(graphics, x + slot.x, y + slot.y, false);
			}
		}

		ScreenParts.drawIcon(graphics, this.device.block(), this.isDrill() ? x + DRILL_MIDDLE : center, y + (this.isDrill() ? 19 : tall ? 14 : 17));
		if (this.isBattery()) {
			ScreenParts.drawPower(graphics, x + BAR_X, y + BAR_Y, BAR_WIDTH, BAR_HEIGHT, this.fill(), false);
			return;
		}

		if (this.makesPower()) {
			ScreenParts.drawPower(graphics, x + MADE_X, y + GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT, this.fill(), true);
			// Burning and turning have no end, so the arrow just keeps filling.
			boolean works = this.menu.status() == DeviceStatus.WORKING;
			ScreenParts.drawArrow(graphics, x + ScreenParts.ARROW_X + 5, y + ScreenParts.ARROW_Y, works ? Util.getMillis() % 2000 / 2000.0F : 0.0F);
			if (this.device == Device.FUEL_GENERATOR) {
				ScreenParts.drawFlame(graphics, x + DeviceMenu.inputX(this.device, 0) + 1, y + 26, this.menu.lane(0));
			} else if (this.device == Device.SOLAR_PANEL) {
				ScreenParts.drawPower(graphics, x + STEAM_X, y + GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT, 0.0F, true);
				int sun = Math.round(this.menu.lane(0) * GAUGE_HEIGHT);
				graphics.fill(x + STEAM_X, y + GAUGE_Y + GAUGE_HEIGHT - sun, x + STEAM_X + WIDE_GAUGE, y + GAUGE_Y + GAUGE_HEIGHT, 0xFFF2D14F);
				graphics.fill(x + STEAM_X, y + GAUGE_Y + GAUGE_HEIGHT - sun, x + STEAM_X + 2, y + GAUGE_Y + GAUGE_HEIGHT, 0xFFFFF0A0);
			} else if (this.device == Device.RESONANCE_GENERATOR) {
				graphics.fakeItem(new ItemStack(ModItems.NEXITE_CRYSTAL), x + STEAM_X, y + 32);
			} else {
				int steam = (int)Math.ceilDiv(this.menu.value(Value.FLUID) * FluidTank.MILLIBUCKET * GAUGE_HEIGHT, SteamTurbineBlockEntity.TANK_SIZE);
				ScreenParts.drawPower(graphics, x + STEAM_X, y + GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT, 0.0F, true);
				FluidSprites.drawGauge(graphics, ModFluids.STEAM, x + STEAM_X, y + GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT, steam);
			}

			return;
		}

		ScreenParts.drawPower(graphics, x + USER_GAUGE_X, y + GAUGE_Y, USER_GAUGE_WIDTH, USER_GAUGE_HEIGHT, this.fill(), true);
		if (this.isDrill()) {
			this.drawMap(graphics, x + MAP_X, y + MAP_Y);
			ScreenParts.drawArrow(graphics, x + DRILL_MIDDLE - LANE_ARROW_WIDTH / 2, y + 50, LANE_ARROW_WIDTH, this.menu.status() == DeviceStatus.WORKING ? Util.getMillis() % 1000 / 1000.0F : 0.0F);
		} else if (this.device.lanes() == 0) {
			ScreenParts.drawArrow(graphics, x + ScreenParts.ARROW_X + 2, y + ScreenParts.ARROW_Y, this.menu.status() == DeviceStatus.WORKING ? Util.getMillis() % 2000 / 2000.0F : 0.0F);
		} else if (this.device.lanes() == 1) {
			int cut = this.device.inputsPerLane() > 1 ? 10 : 0;
			ScreenParts.drawArrow(graphics, x + ScreenParts.ARROW_X + 2 + cut, y + ScreenParts.ARROW_Y, ScreenParts.ARROW_WIDTH - cut, this.menu.lane(0));
		} else {
			for (int lane = 0; lane < this.device.lanes(); lane++) {
				int arrowX = x + DeviceMenu.inputX(this.device, lane) + 19;
				ScreenParts.drawArrow(graphics, arrowX, y + DeviceMenu.slotY(this.device, lane) + 1, LANE_ARROW_WIDTH, this.menu.lane(lane));
			}
		}
	}

	/** The area from above, with the part of this layer that is done and the drill in the middle. */
	private void drawMap(GuiGraphicsExtractor graphics, int x, int y) {
		ScreenParts.drawPower(graphics, x, y, MAP_SIZE, MAP_SIZE, 0.0F, true);
		int width = this.drillWidth();
		int size = MAP_SIZE * width / LaserDrillBlockEntity.SIZES.getLast();
		int left = x + (MAP_SIZE - size) / 2;
		int top = y + (MAP_SIZE - size) / 2;
		int done = Math.round(this.menu.lane(0) * size);
		graphics.fill(left, top, left + size, top + size, 0xFF6F7480);
		graphics.fill(left, top, left + size, top + done, 0xFF3F8FE0);
		if (done > 0 && done < size) {
			graphics.fill(left, top + done - 1, left + size, top + done, 0xFFA6E4FF);
		}

		graphics.fill(x + MAP_SIZE / 2 - 2, y + MAP_SIZE / 2 - 2, x + MAP_SIZE / 2 + 2, y + MAP_SIZE / 2 + 2, 0xFF373737);
		graphics.fill(x + MAP_SIZE / 2 - 1, y + MAP_SIZE / 2 - 1, x + MAP_SIZE / 2 + 1, y + MAP_SIZE / 2 + 1, 0xFFFFFFFF);
	}

	/** Drawn over the buttons. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		ItemStack mode = new ItemStack(switch (this.menu.mode()) {
			case ALWAYS -> Items.GUNPOWDER;
			case WITH_SIGNAL -> Items.REDSTONE_TORCH;
			case WITHOUT_SIGNAL -> Items.REDSTONE;
		});
		if (this.modeButton != null) {
			graphics.fakeItem(mode, BUTTON_X + 2, sideButtonY(0) + 2);
		}

		if (this.ejectButton != null) {
			graphics.fakeItem(new ItemStack(this.menu.ejects() ? Items.HOPPER : Items.CHEST), BUTTON_X + 2, sideButtonY(1) + 2);
		}

		if (this.isDrill()) {
			graphics.fakeItem(new ItemStack(Items.FILLED_MAP), BUTTON_X + 2, sideButtonY(2) + 2);
			graphics.fakeItem(new ItemStack(this.takesEverything() ? Items.COBBLESTONE : Items.DIAMOND_ORE), BUTTON_X + 2, sideButtonY(3) + 2);
		} else if (this.choiceButton != null && this.choiceButton.isVisible()) {
			graphics.fakeItem(this.recipe().result().create(), BUTTON_X + 2, sideButtonY(2) + 2);
		}

		int mouseX = graphics.mouseX() - this.leftPos;
		int mouseY = graphics.mouseY() - this.topPos;
		if (this.isBattery()) {
			this.drawBatteryText(graphics);
		} else {
			this.drawStatus(graphics, mouseX, mouseY);
		}

		List<Component> tooltip = this.gaugeTooltip(mouseX, mouseY);
		if (!tooltip.isEmpty()) {
			graphics.setTooltipForNextFrame(this.font, tooltip.stream().map(Component::getVisualOrderText).toList(), graphics.mouseX(), graphics.mouseY());
		}
	}

	private void drawStatus(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		DeviceStatus status = this.menu.status();
		Component text = this.device.statusText(status, ScreenParts.number(this.menu.value(Value.IN)));
		if (!status.isProblem() && status != DeviceStatus.OFF) {
			if (this.device == Device.SOLAR_PANEL) {
				if (status == DeviceStatus.WORKING && this.menu.value(Value.AMOUNT) > 1) {
					text = Component.translatable("gui.bigfatmod.solar.making", this.menu.value(Value.AMOUNT), ScreenParts.number(this.menu.value(Value.IN)));
				}
			} else if (this.device == Device.GROWTH_ACCELERATOR) {
				text = Component.translatable(status == DeviceStatus.WORKING ? "gui.bigfatmod.accelerator.helping" : "gui.bigfatmod.accelerator.idle", this.menu.value(Value.AMOUNT));
			} else if (this.isDrill()) {
				if (status == DeviceStatus.WORKING) {
					text = Component.translatable("gui.bigfatmod.drill.height", (int)this.menu.value(Value.AMOUNT));
				}
			} else if (this.menu.value(Value.AMOUNT) > 0) {
				text = Component.translatable("gui.bigfatmod.squeezed", this.menu.value(Value.AMOUNT), this.menu.value(Value.NEEDED));
			} else if (!this.recipes.isEmpty() && this.recipe().ingredients().stream().anyMatch(CountedIngredient::isKept)) {
				text = Component.translatable("gui.bigfatmod.template_is_kept");
			}
		}

		int width = this.font.width(text);
		int x = (this.imageWidth - width) / 2;
		int y = this.imageHeight - 104;
		graphics.text(this.font, text, x, y, status.isProblem() ? ScreenParts.WARNING_COLOR : ScreenParts.TEXT_COLOR, false);
		if (status.isProblem() && ScreenParts.isOver(mouseX, mouseY, x, y, width, this.font.lineHeight)) {
			Component hint = Component.translatable("gui.bigfatmod.status." + status.name().toLowerCase(Locale.ROOT) + ".hint");
			graphics.setTooltipForNextFrame(this.font, this.font.split(hint, 180), graphics.mouseX(), graphics.mouseY());
		}
	}

	private void drawBatteryText(GuiGraphicsExtractor graphics) {
		long stored = this.menu.value(Value.STORED);
		long capacity = this.menu.value(Value.CAPACITY);
		long in = this.menu.value(Value.IN);
		long out = this.menu.value(Value.OUT);
		boolean endless = this.device == Device.CREATIVE_BATTERY;
		Component amount = endless
			? Component.translatable("gui.bigfatmod.endless_power")
			: Component.translatable("gui.bigfatmod.power_of", ScreenParts.number(stored), ScreenParts.number(capacity));
		graphics.text(this.font, amount, (this.imageWidth - this.font.width(amount)) / 2, BAR_Y + 3, 0xFFFFFFFF, true);

		Component inText = Component.translatable("gui.bigfatmod.power_in", ScreenParts.number(in));
		Component outText = Component.translatable("gui.bigfatmod.power_out", ScreenParts.number(out));
		graphics.text(this.font, inText, 9, 26, ScreenParts.TEXT_COLOR, false);
		graphics.text(this.font, outText, this.imageWidth - 9 - this.font.width(outText), 26, ScreenParts.TEXT_COLOR, false);

		Component time;
		if (this.menu.status() == DeviceStatus.OFF) {
			time = Component.translatable("gui.bigfatmod.status.off");
		} else if (endless || in == out) {
			time = Component.translatable("gui.bigfatmod.battery.steady");
		} else if (in > out) {
			time = stored == capacity ? Component.translatable("gui.bigfatmod.battery.full") : Component.translatable("gui.bigfatmod.battery.full_in", time((capacity - stored) / (in - out)));
		} else {
			time = Component.translatable("gui.bigfatmod.battery.empty_in", time(stored / (out - in)));
		}

		graphics.text(this.font, time, (this.imageWidth - this.font.width(time)) / 2, 60, ScreenParts.TEXT_COLOR, false);
	}

	private static Component time(long ticks) {
		long seconds = ticks / TICKS_PER_SECOND;
		return seconds < 60
			? Component.translatable("gui.bigfatmod.seconds", seconds)
			: seconds < 3600 ? Component.translatable("gui.bigfatmod.minutes", seconds / 60) : Component.translatable("gui.bigfatmod.hours", seconds / 3600);
	}

	private List<Component> gaugeTooltip(int mouseX, int mouseY) {
		if (this.isBattery()) {
			return List.of();
		}

		int gaugeX = this.makesPower() ? MADE_X : USER_GAUGE_X;
		int gaugeWidth = this.makesPower() ? WIDE_GAUGE : USER_GAUGE_WIDTH;
		if (ScreenParts.isOver(mouseX, mouseY, gaugeX, GAUGE_Y, gaugeWidth, this.makesPower() ? GAUGE_HEIGHT : USER_GAUGE_HEIGHT)) {
			Component amount = Component.translatable(
				"gui.bigfatmod.power_of", ScreenParts.number(this.menu.value(Value.STORED)), ScreenParts.number(this.menu.value(Value.CAPACITY))
			);
			long rate = this.menu.value(Value.IN);
			return this.makesPower() || rate == 0 ? List.of(amount) : List.of(amount, Component.translatable("gui.bigfatmod.using", ScreenParts.number(rate)));
		}

		if (this.device == Device.SOLAR_PANEL && ScreenParts.isOver(mouseX, mouseY, STEAM_X, GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT)) {
			return List.of(Component.translatable("gui.bigfatmod.solar.sunlight", Math.round(this.menu.lane(0) * 100)));
		} else if (this.isDrill() && ScreenParts.isOver(mouseX, mouseY, MAP_X, MAP_Y, MAP_SIZE, MAP_SIZE)) {
			return List.of(Component.translatable("gui.bigfatmod.drill.layer", Math.round(this.menu.lane(0) * 100)));
		}

		if (this.device == Device.STEAM_TURBINE) {
			if (ScreenParts.isOver(mouseX, mouseY, STEAM_X, GAUGE_Y, WIDE_GAUGE, GAUGE_HEIGHT)) {
				return List.of(Component.translatable("gui.bigfatmod.steam_of", this.menu.value(Value.FLUID), SteamTurbineBlockEntity.TANK_SIZE / FluidTank.MILLIBUCKET));
			} else if (this.isOverArrow(mouseX + this.leftPos, mouseY + this.topPos)) {
				return List.of(Component.translatable("gui.bigfatmod.speed", Math.round(this.menu.lane(0) * 100)));
			}
		}

		return List.of();
	}

	public boolean isOverArrow(int mouseX, int mouseY) {
		int x = mouseX - this.leftPos;
		int y = mouseY - this.topPos;
		if (this.isBattery() || this.isDrill()) {
			return false;
		}

		for (int lane = 0; lane < Math.max(1, this.device.lanes()); lane++) {
			boolean single = this.device.lanes() <= 1;
			int arrowX = single ? ScreenParts.ARROW_X + 12 : DeviceMenu.inputX(this.device, lane) + 19;
			int arrowY = single ? ScreenParts.ARROW_Y : DeviceMenu.slotY(this.device, lane) + 1;
			if (ScreenParts.isOver(x, y, arrowX, arrowY, single ? ScreenParts.ARROW_WIDTH - 10 : LANE_ARROW_WIDTH, ScreenParts.ARROW_HEIGHT)) {
				return true;
			}
		}

		return false;
	}
}
