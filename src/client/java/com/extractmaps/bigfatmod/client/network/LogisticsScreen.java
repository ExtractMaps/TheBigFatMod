package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.logistics.Logistics;
import com.extractmaps.bigfatmod.logistics.LogisticsMenu;
import com.extractmaps.bigfatmod.logistics.LogisticsMenu.Value;
import com.extractmaps.bigfatmod.machine.RedstoneMode;
import com.extractmaps.bigfatmod.network.NetworkState;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One screen for everything that moves things in and out of a network. */
public class LogisticsScreen extends PanelScreen<LogisticsMenu> {
	private static final int[] AMOUNT_STEPS = {1, 10, 64};
	private static final int GOOD_COLOR = 0xFF2E7D32;
	private final Logistics kind;
	private Button option;
	private Button limit;

	public LogisticsScreen(LogisticsMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, LogisticsMenu.WIDTH, LogisticsMenu.INVENTORY_Y + 82);
		this.kind = menu.kind();
		this.inventoryLabelY = LogisticsMenu.INVENTORY_Y - 11;
	}

	static Component text(String name, Object... values) {
		return Component.translatable("gui.bigfatmod.logistics." + name, values);
	}

	static ItemStack redstoneIcon(RedstoneMode mode) {
		return new ItemStack(switch (mode) {
			case ALWAYS -> Items.GUNPOWDER;
			case WITH_SIGNAL -> Items.REDSTONE_TORCH;
			case WITHOUT_SIGNAL -> Items.REDSTONE;
		});
	}

	@Override
	public void init() {
		super.init();
		int y = 6;
		if (this.kind.cards().containsKey(Card.REDSTONE)) {
			this.addSideButton(
				y,
				Component.empty(),
				() -> this.menu.has(Card.REDSTONE) ? redstoneIcon(this.menu.mode()) : new ItemStack(Items.GUNPOWDER),
				() -> this.menu.has(Card.REDSTONE)
					? Component.translatable("gui.bigfatmod.redstone." + this.menu.mode().name().toLowerCase(Locale.ROOT))
					: text("needs_redstone_card"),
				() -> this.press(LogisticsMenu.BUTTON_MODE)
			);
			y += 22;
		}

		if (this.kind == Logistics.STORAGE_LINK) {
			this.addSideButton(
				y, Component.empty(), () -> new ItemStack(Items.LADDER), () -> Component.translatable("gui.bigfatmod.priority", this.menu.number(Value.PRIORITY)),
				() -> this.askPriority(this.menu.number(Value.PRIORITY), LogisticsMenu.PRIORITY)
			);
		} else if (this.kind == Logistics.LEVEL_SENSOR) {
			this.addSideButton(
				y, Component.empty(), () -> new ItemStack(this.menu.number(Value.POWER) != 0 ? Items.REDSTONE_BLOCK : Items.CHEST),
				() -> text(this.menu.number(Value.POWER) != 0 ? "watches_power" : "watches_items"), () -> this.press(LogisticsMenu.BUTTON_POWER)
			);
		}

		this.option = null;
		this.limit = null;
		if (this.kind == Logistics.LEVEL_SENSOR) {
			this.option = this.button(34, 44, 62, () -> this.press(LogisticsMenu.BUTTON_OPTION));
			this.limit = this.button(100, 44, 68, () -> this.minecraft.gui.setScreen(
				new AmountScreen(
					this, text("limit"), new ItemStack(Items.COMPARATOR), this.menu.number(Value.LIMIT), 0, 1_000_000_000_000L, AMOUNT_STEPS, Component.translatable("gui.done"),
					number -> this.send(LogisticsMenu.LIMIT, number)
				)
			));
		} else if (this.kind.options() > 1) {
			this.option = this.button(8, this.optionY(), 90, () -> this.press(LogisticsMenu.BUTTON_OPTION));
		}

		this.updateButtons();
	}

	/** Under the list, which can have up to three rows. */
	private int optionY() {
		return 97;
	}

	private Button button(int x, int y, int width, Runnable action) {
		return this.addRenderableWidget(Button.builder(Component.empty(), pressed -> action.run()).bounds(this.leftPos + x, this.topPos + y, width, 16).build());
	}

	private void updateButtons() {
		if (this.option != null) {
			this.option.setMessage(text(this.kind.name().toLowerCase(Locale.ROOT) + ".option." + this.menu.number(Value.OPTION)));
			if (this.kind != Logistics.LEVEL_SENSOR) {
				// In place of the word above the player's items, which would not fit beside it.
				this.option.setPosition(this.leftPos + LogisticsMenu.WIDTH - 98, this.topPos + 90);
			}
		}

		if (this.limit != null) {
			this.limit.setMessage(Component.literal(ScreenParts.number(this.menu.number(Value.LIMIT))));
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		this.updateButtons();
	}

	@Override
	protected boolean canSetAmount(int slot) {
		return this.kind == Logistics.INTERFACE && this.menu.listIndex(slot) >= 0;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		NetworkState state = this.menu.state();
		int below = LogisticsMenu.LIST_Y + Math.ceilDiv(this.menu.listSize(), 9) * 18 + 2;
		if (this.kind == Logistics.LEVEL_SENSOR) {
			boolean power = this.menu.number(Value.POWER) != 0;
			graphics.text(this.font, text(power ? "stored_power" : "stored_now", String.format(Locale.ROOT, "%,d", this.menu.number(Value.AMOUNT))), 34, 31, ScreenParts.TEXT_COLOR, false);
			boolean on = this.menu.number(Value.SIGNAL) != 0;
			graphics.text(this.font, text(on ? "signal_on" : "signal_off"), 12, 68, on ? ScreenParts.WARNING_COLOR : ScreenParts.TEXT_COLOR, false);
			if (this.menu.has(Card.CRAFTING)) {
				graphics.text(this.font, text("keeps_making"), 12, 80, GOOD_COLOR, false);
			}
		} else {
			String name = this.kind.name().toLowerCase(Locale.ROOT);
			String list = this.menu.isListEmpty() ? "empty" : this.menu.has(Card.INVERT) ? "except" : "only";
			graphics.text(this.font, this.kind == Logistics.INTERFACE ? text("interface.list") : text(name + "." + list), 8, 18, ScreenParts.TEXT_COLOR, false);
		}

		if (state != NetworkState.ONLINE) {
			this.drawProblem(graphics, state.text(), state.hint(), this.imageWidth / 2, this.kind == Logistics.INTERFACE || this.kind == Logistics.LEVEL_SENSOR ? 84 : Math.min(below + 2, 84));
		} else if (this.kind == Logistics.IMPORTER || this.kind == Logistics.EXPORTER) {
			graphics.text(this.font, text("speed", this.menu.number(Value.AMOUNT)), 8, below, GOOD_COLOR, false);
		} else if (this.kind == Logistics.STORAGE_LINK) {
			graphics.text(this.font, text("linked", ScreenParts.number(this.menu.number(Value.AMOUNT))), 8, below, GOOD_COLOR, false);
		}
	}
}
