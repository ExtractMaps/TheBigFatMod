package com.extractmaps.bigfatmod.client.far;

import com.extractmaps.bigfatmod.tool.DroneDockBlockEntity;
import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.client.network.PanelScreen;
import com.extractmaps.bigfatmod.far.BeaconBlockEntity;
import com.extractmaps.bigfatmod.far.ConnectorBlockEntity;
import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.far.FarMenu;
import com.extractmaps.bigfatmod.far.GateBlockEntity;
import com.extractmaps.bigfatmod.far.SpaceFolderBlockEntity;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.far.WormholeBlockEntity;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.realm.RealmConsoleBlockEntity;
import com.extractmaps.bigfatmod.realm.RealmWallBlock;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The screens of everything at the far end. */
public class FarScreen extends PanelScreen<FarMenu> {
	private static final int WIDTH = 176;
	private static final int GOOD_COLOR = 0xFF2E7D32;
	public static final int[] WALL_COLORS = {0xFFF4F6F9, 0xFFC1CAD8, 0xFF7CC0F4, 0xFFAC8CEC, 0xFF86DC9C, 0xFFF0C05C, 0xFF6C7A90};
	private static final int SWATCH = 14;
	private static final int SWATCH_X = 50;
	private static final int COLORS_Y = 64;
	private static final int LIGHT_Y = 81;
	private static final int GUESTS_Y = 99;
	private static final int ANCHOR_SIZE = 7;
	private static final int ANCHOR_CELL = 11;
	private final FarKind kind;
	private final List<Changing> changing = new ArrayList<>();
	private @Nullable EditBox input;

	private record Changing(Button button, Supplier<Component> text, BooleanSupplier active) {
	}

	public FarScreen(FarMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, menu.kind().hasInventory() ? menu.kind().inventoryY() + 82 : menu.kind() == FarKind.ANCHOR ? 122 : 92);
		this.kind = menu.kind();
		this.inventoryLabelY = this.kind.hasInventory() ? this.kind.inventoryY() - 11 : 10_000;
	}

	private static Component text(String name, Object... values) {
		return Component.translatable("gui.bigfatmod." + name, values);
	}

	private long number(int index) {
		return this.menu.number(index);
	}

	private boolean is(int index) {
		return this.number(index) != 0;
	}

	private Button button(int x, int y, int width, int height, Supplier<Component> text, BooleanSupplier active, Runnable action) {
		Button button = this.addRenderableWidget(
			Button.builder(text.get(), pressed -> action.run()).bounds(this.leftPos + x, this.topPos + y, width, height).build()
		);
		this.changing.add(new Changing(button, text, active));
		button.active = active.getAsBoolean();
		return button;
	}

	@Override
	public void init() {
		String typed = this.input == null ? "" : this.input.getValue();
		super.init();
		this.changing.clear();
		this.input = null;
		switch (this.kind) {
			case WORMHOLE -> {
				for (WormholeBlockEntity.Carries carries : WormholeBlockEntity.Carries.values()) {
					int i = carries.ordinal();
					this.button(10 + i % 3 * 53, 50 + i / 3 * 18, 51, 16, carries::text, () -> this.number(1) != i, () -> this.press(i));
				}
				this.addSideButton(
					6, Component.empty(), () -> new ItemStack(this.is(4) ? Items.HOPPER : Items.DISPENSER), () -> text("wormhole." + (this.is(4) ? "entrance" : "exit")),
					() -> this.press(WormholeBlockEntity.BUTTON_SWAP)
				);
			}
			case GATE -> this.button(
				10, 75, 156, 16, () -> text("gate.walk." + (this.is(4) ? "on" : "off")), () -> true, () -> this.press(GateBlockEntity.BUTTON_WALK)
			);
			case FOLDER -> this.button(
				53, 64, 70, 16, () -> text("folder.swap"), () -> this.number(5) == SpaceFolderBlockEntity.Problem.NONE.ordinal() && this.number(0) == 0,
				() -> this.press(SpaceFolderBlockEntity.BUTTON_SWAP)
			);
			case STARFORGE -> {
				this.button(
					8, 106, 88, 15, () -> text("starforge." + (this.is(0) ? "put_out" : "light")), () -> this.is(0) || this.canLight(), () -> this.press(StarforgeBlockEntity.BUTTON_LIGHT)
				);
				this.button(100, 106, 15, 15, () -> Component.literal("-"), () -> this.number(8) > 0, () -> this.press(StarforgeBlockEntity.BUTTON_LESS));
				this.button(153, 106, 15, 15, () -> Component.literal("+"), () -> this.number(8) < StarforgeBlockEntity.MAX_FEED, () -> this.press(StarforgeBlockEntity.BUTTON_MORE));
				this.addSideButton(6, Component.empty(), () -> new ItemStack(ModBlocks.STAR_RING), () -> text("starforge.show"), () -> this.press(StarforgeBlockEntity.BUTTON_SHOW));
			}
			case REALM -> {
				this.button(30, 41, 64, 18, () -> text("realm.expand"), () -> this.is(4), () -> this.press(RealmConsoleBlockEntity.BUTTON_EXPAND));
				this.button(98, 41, 70, 18, () -> text("realm.home"), () -> true, () -> this.press(RealmConsoleBlockEntity.BUTTON_HOME));
				this.input = this.addInput(8, 114, 104, typed);
				this.input.setHint(text("realm.name"));
				this.button(116, 113, 52, 18, () -> text("realm.invite"), () -> !this.input.getValue().isBlank(), this::write);
			}
			case CONNECTOR -> this.button(
				10, 32, 156, 16, () -> text("connector." + (this.is(0) ? "entrance" : "exit")), () -> true, () -> this.press(ConnectorBlockEntity.BUTTON_SWAP)
			);
			case DOCK -> {
				this.button(8, 66, 78, 16, () -> text("dock.repair." + (this.is(1) ? "on" : "off")), () -> true, () -> this.press(DroneDockBlockEntity.BUTTON_REPAIR));
				this.button(90, 66, 78, 16, () -> text("dock.bring." + (this.is(2) ? "on" : "off")), () -> true, () -> this.press(DroneDockBlockEntity.BUTTON_BRING));
			}
			case ENGRAVER -> {
				this.input = this.addInput(36, 22, 130, typed);
				this.input.setHint(text("engraver.name"));
				this.input.setResponder(name -> this.write());
				this.setInitialFocus(this.input);
			}
			default -> {
			}
		}
	}

	private EditBox addInput(int x, int y, int width, String value) {
		EditBox box = new EditBox(this.font, this.leftPos + x, this.topPos + y, width, 16, Component.empty());
		box.setMaxLength(FarMenu.MAX_TEXT);
		box.setValue(value);
		return this.addRenderableWidget(box);
	}

	private void write() {
		ClientPlayNetworking.send(new FarMenu.Written(this.menu.containerId, this.input.getValue()));
		if (this.kind == FarKind.REALM) {
			this.input.setValue("");
		}
	}

	private boolean canLight() {
		return this.number(4) == this.number(12) && this.is(5) && this.number(6) >= this.number(7) && this.is(11);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		for (Changing each : this.changing) {
			each.button.setMessage(each.text.get());
			each.button.active = each.active.getAsBoolean();
		}
	}

	/** Letters go into the text and don't close the screen. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.input != null && this.input.isFocused() && !event.isEscape()) {
			if (this.kind == FarKind.REALM && event.isConfirmation() && !this.input.getValue().isBlank()) {
				this.write();
				return true;
			}
			return this.input.keyPressed(event) || this.input.canConsumeInput();
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.kind == FarKind.REALM) {
			int x = (int)event.x() - this.leftPos;
			int y = (int)event.y() - this.topPos;
			int column = Math.floorDiv(x - SWATCH_X, SWATCH + 2);
			if (column >= 0 && column < RealmWallBlock.COLORS && y >= COLORS_Y && y < COLORS_Y + SWATCH) {
				this.press(RealmConsoleBlockEntity.BUTTON_COLOR + column);
				return true;
			} else if (column >= 0 && column < RealmWallBlock.LIGHTS.length && y >= LIGHT_Y && y < LIGHT_Y + SWATCH) {
				this.press(RealmConsoleBlockEntity.BUTTON_LIGHT + column);
				return true;
			}
			int guest = this.guestAt(x, y);
			if (guest >= 0) {
				this.press(RealmConsoleBlockEntity.BUTTON_REMOVE_GUEST + guest);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** The guest whose name is at this place, or -1. */
	private int guestAt(int mouseX, int mouseY) {
		int x = 8 + this.font.width(text("realm.guests")) + 4;
		for (int i = 1; i < this.menu.lines().size(); i++) {
			int width = this.font.width(this.menu.lines().get(i));
			if (ScreenParts.isOver(mouseX, mouseY, x, GUESTS_Y, width, this.font.lineHeight)) {
				return i - 1;
			}
			x += width + 6;
		}
		return -1;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int x = this.leftPos;
		int y = this.topPos;
		switch (this.kind) {
			case FOLDER -> ScreenParts.drawArrow(graphics, x + 58, y + 37, 60, 0.0F);
			case ENGRAVER -> ScreenParts.drawArrow(graphics, x + 50, y + 51, 62, this.menu.getSlot(0).hasItem() && !this.input.getValue().isBlank() ? 1.0F : 0.0F);
			case ANCHOR -> this.drawChunks(graphics, x + 10, y + 34);
			case STARFORGE -> {
				this.drawStar(graphics, x + 10, y + 19);
				ScreenParts.drawPower(graphics, x + 74, y + 42, 92, 5, 0.0F, false);
				float heat = (float)this.number(1) / StarforgeBlockEntity.MAX_HEAT;
				graphics.fill(x + 74, y + 42, x + 74 + (int)(Math.min(1.0F, heat) * 92), y + 47, heat > 0.75F ? 0xFFC83232 : 0xFFF09830);
				ScreenParts.drawPower(graphics, x + 74, y + 62, 92, 5, this.number(2) / 100.0F, false);
			}
			case REALM -> {
				for (int i = 0; i < RealmWallBlock.COLORS; i++) {
					this.drawSwatch(graphics, x + SWATCH_X + i * (SWATCH + 2), y + COLORS_Y, WALL_COLORS[i], this.number(2) == i);
				}
				for (int i = 0; i < RealmWallBlock.LIGHTS.length; i++) {
					int shade = 70 + i * 46;
					this.drawSwatch(graphics, x + SWATCH_X + i * (SWATCH + 2), y + LIGHT_Y, 0xFF000000 | shade << 16 | shade * 9 / 10 << 8 | shade * 6 / 10, this.number(3) == i);
				}
			}
			case CONNECTOR -> {
				ScreenParts.drawPower(graphics, x + 10, y + 64, 156, 5, this.number(3) == 0 ? 0 : (float)this.number(2) / this.number(3), false);
				ScreenParts.drawPower(graphics, x + 10, y + 84, 156, 5, (float)this.number(4) / Math.max(1, this.number(5)), false);
			}
			default -> {
			}
		}
	}

	private void drawSwatch(GuiGraphicsExtractor graphics, int x, int y, int color, boolean chosen) {
		graphics.fill(x, y, x + SWATCH, y + SWATCH, chosen ? 0xFFFFFFFF : 0xFF373737);
		graphics.fill(x + 1, y + 1, x + SWATCH - 1, y + SWATCH - 1, chosen ? 0xFF000000 : color);
		graphics.fill(x + 2, y + 2, x + SWATCH - 2, y + SWATCH - 2, color);
	}

	private void drawChunks(GuiGraphicsExtractor graphics, int x, int y) {
		long loaded = this.number(1);
		for (int i = 0; i < ANCHOR_SIZE * ANCHOR_SIZE; i++) {
			int left = x + i % ANCHOR_SIZE * ANCHOR_CELL;
			int top = y + i / ANCHOR_SIZE * ANCHOR_CELL;
			graphics.fill(left, top, left + ANCHOR_CELL - 1, top + ANCHOR_CELL - 1, (loaded >> i & 1) != 0 ? 0xFF57A639 : 0xFF8B8B8B);
		}
	}

	/** In steps like the pixels of a texture. */
	private void drawStar(GuiGraphicsExtractor graphics, int x, int y) {
		int size = 52;
		int pixel = 2;
		double star = this.is(0) ? 10 + 12.0 * Math.min(1.0, (double)this.number(1) / StarforgeBlockEntity.MAX_HEAT) + Math.sin(Util.getMillis() / 300.0) : 0;
		for (int px = 0; px < size; px += pixel) {
			for (int py = 0; py < size; py += pixel) {
				double away = Math.hypot(px + 1 - size / 2.0, py + 1 - size / 2.0);
				if (away > 26) {
					continue;
				}
				int color = away > 23 ? 0xFFA9B4C6 : away > star ? 0xFF241D38 : away > star * 0.8 ? 0xFFF08828 : away > star * 0.5 ? 0xFFFFCC58 : 0xFFFFF4CC;
				graphics.fill(x + px, y + py, x + px + pixel, y + py + pixel, color);
			}
		}
	}

	private void write(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(this.font, text, x, y, color, false);
	}

	/** Says what is wrong with the network, if something is. */
	private boolean drawNetworkProblem(GuiGraphicsExtractor graphics, int x, int y) {
		NetworkState state = NetworkState.values()[(int)Math.clamp(this.number(0), 0, NetworkState.values().length - 1)];
		if (state == NetworkState.ONLINE) {
			return false;
		}
		this.drawProblem(graphics, state.text(), state.hint(), x + this.font.width(state.text()) / 2, y);
		return true;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		List<Component> lines = this.menu.lines();
		int plain = ScreenParts.TEXT_COLOR;
		switch (this.kind) {
			case WORMHOLE -> {
				ScreenParts.drawIcon(graphics, ModBlocks.WORMHOLE_LINK, 22, 20);
				this.write(graphics, text("wormhole.carries", WormholeBlockEntity.Carries.values()[(int)Math.clamp(this.number(1), 0, 5)].text()), 40, 22, plain);
				if (this.drawNetworkProblem(graphics, 40, 33)) {
					return;
				} else if (!this.is(6)) {
					this.drawProblem(graphics, text("wormhole.alone"), text("wormhole.alone.hint"), 40 + this.font.width(text("wormhole.alone")) / 2, 33);
				} else if (!this.is(2)) {
					this.write(graphics, text("wormhole.gone"), 40, 33, ScreenParts.WARNING_COLOR);
				} else {
					this.write(graphics, text("wormhole.distance", this.number(3)), 40, 33, GOOD_COLOR);
				}
			}
			case BEACON -> {
				if (!this.drawNetworkProblem(graphics, 34, 22)) {
					this.write(graphics, text("beacon.range", this.number(1)), 34, 22, GOOD_COLOR);
				}
				this.write(graphics, text("beacon.booster", BeaconBlockEntity.RANGE_PER_BOOSTER), 34, 33, plain);
				this.write(graphics, lines.isEmpty() ? text("beacon.nobody") : lines.size() == 1 ? lines.getFirst() : text("beacon.more", lines.getFirst(), lines.size() - 1), 12, 52, plain);
			}
			case GATE -> {
				if (lines.size() >= 2) {
					this.write(graphics, text("gate.linked", lines.get(0)), 34, 22, GOOD_COLOR);
					this.write(graphics, lines.get(1), 34, 33, plain);
				} else {
					this.drawProblem(graphics, text("gate.alone"), text("gate.alone.hint"), 34 + this.font.width(text("gate.alone")) / 2, 27);
				}
				this.write(graphics, text("gate.here"), 10, 46, plain);
				if (!this.drawNetworkProblem(graphics, 10, 56)) {
					String here = this.is(2) ? "open" : this.is(3) ? "blocked" : this.is(1) ? "whole" : "no_ring";
					this.write(graphics, text("gate." + here), 10, 56, this.is(1) && !this.is(3) ? GOOD_COLOR : ScreenParts.WARNING_COLOR);
				}
				this.write(graphics, text("gate.there"), 94, 46, plain);
				this.write(graphics, text("gate.there." + this.number(5)), 94, 56, this.number(5) == 3 ? GOOD_COLOR : ScreenParts.WARNING_COLOR);
				this.write(graphics, text("gate.power", this.number(7)), 10, 66, plain);
			}
			case FOLDER -> {
				Component room = this.is(1) ? text("folder.room", this.number(1), this.number(2), this.number(3)) : text("folder.no_room");
				this.drawCentered(graphics, room, WIDTH / 2, 16, plain);
				if (this.drawNetworkProblem(graphics, 58, 54)) {
					return;
				}
				int problem = (int)this.number(5);
				if (problem == SpaceFolderBlockEntity.Problem.NONE.ordinal()) {
					this.drawCentered(graphics, text("folder.needs", ScreenParts.number(this.number(4))), WIDTH / 2, 25, GOOD_COLOR);
				} else if (problem < SpaceFolderBlockEntity.Problem.values().length) {
					String name = SpaceFolderBlockEntity.Problem.values()[problem].name().toLowerCase(Locale.ROOT);
					this.drawProblem(graphics, text("folder." + name, ScreenParts.number(this.number(4))), text("folder." + name + ".hint"), WIDTH / 2, 25);
				}
			}
			case ANCHOR -> {
				if (!this.drawNetworkProblem(graphics, 10, 20)) {
					if (this.is(2)) {
						this.drawProblem(graphics, text("anchor.too_many"), text("anchor.limit", this.number(3)), 10 + this.font.width(text("anchor.too_many")) / 2, 20);
					} else {
						this.write(graphics, text("anchor.chunks", Long.bitCount(this.number(1))), 10, 20, GOOD_COLOR);
					}
				}
				this.write(graphics, text("anchor.uses"), 94, 36, plain);
				graphics.textWithWordWrap(this.font, text("anchor.explain"), 94, 50, 76, plain, false);
				graphics.fakeItem(new ItemStack(ModBlocks.CHUNK_ANCHOR), 10 + 3 * ANCHOR_CELL - 3, 34 + 3 * ANCHOR_CELL - 3);
			}
			case STARFORGE -> this.labelStarforge(graphics);
			case REALM -> {
				if (!lines.isEmpty()) {
					this.write(graphics, text("realm.size", lines.getFirst(), this.number(0)), 8, 18, GOOD_COLOR);
				}
				this.write(graphics, this.is(1) ? text("realm.next", this.number(1)) : text("realm.biggest"), 8, 29, plain);
				this.write(graphics, text("realm.walls"), 8, COLORS_Y + 3, plain);
				this.write(graphics, text("realm.light"), 8, LIGHT_Y + 3, plain);
				int x = 8;
				this.write(graphics, text(lines.size() > 1 ? "realm.guests" : "realm.no_guests"), x, GUESTS_Y, plain);
				x += this.font.width(text("realm.guests")) + 4;
				int hovered = this.guestAt(graphics.mouseX() - this.leftPos, graphics.mouseY() - this.topPos);
				for (int i = 1; i < lines.size(); i++) {
					this.write(graphics, lines.get(i), x, GUESTS_Y, hovered == i - 1 ? ScreenParts.WARNING_COLOR : 0xFF3A5FA8);
					x += this.font.width(lines.get(i)) + 6;
				}
				if (hovered >= 0) {
					graphics.setTooltipForNextFrame(this.font, text("realm.remove", lines.get(hovered + 1)), graphics.mouseX(), graphics.mouseY());
				}
			}
			case CONNECTOR -> {
				long there = this.number(1);
				if (there == 0) {
					this.drawProblem(graphics, text("connector.alone"), text("connector.alone.hint"), 10 + this.font.width(text("connector.alone")) / 2, 20);
				} else {
					Component place = lines.isEmpty() ? Component.empty() : lines.getFirst();
					this.write(graphics, text(there == 1 ? "connector.asleep" : "connector.linked", place), 10, 20, there == 1 ? ScreenParts.WARNING_COLOR : GOOD_COLOR);
				}
				this.write(graphics, text("connector.carries", ScreenParts.number(this.number(2)), ScreenParts.number(this.number(3))), 10, 53, plain);
				this.write(graphics, text("connector.holds", ScreenParts.number(this.number(4))), 10, 73, plain);
			}
			case DOCK -> {
				if (!this.drawNetworkProblem(graphics, 8, 18)) {
					this.write(graphics, text("dock.doing." + this.number(4)), 8, 18, GOOD_COLOR);
					if (this.is(3)) {
						Component broken = text("dock.broken", this.number(3));
						this.write(graphics, broken, WIDTH - 8 - this.font.width(broken), 18, ScreenParts.WARNING_COLOR);
					}
				}
				this.write(graphics, text("dock.list", lines.isEmpty() ? "" : lines.getFirst()), 8, 31, plain);
				this.write(graphics, text("dock.range", DroneDockBlockEntity.RANGE), 8, 86, plain);
			}
		}
	}

	private void labelStarforge(GuiGraphicsExtractor graphics) {
		int plain = ScreenParts.TEXT_COLOR;
		boolean burning = this.is(0);
		long heat = this.number(1);
		if (burning) {
			String state = heat > 15_000 ? "too_hot" : this.number(2) < 50 ? "weak" : heat < 2500 ? "cooling" : "stable";
			this.write(graphics, text("starforge." + state), 74, 19, heat > 15_000 || this.number(2) < 50 ? ScreenParts.WARNING_COLOR : GOOD_COLOR);
		} else if (this.number(4) < this.number(12)) {
			this.drawProblem(graphics, text("starforge.ring", this.number(4), this.number(12)), text("starforge.ring.hint"), 74 + this.font.width(text("starforge.ring", this.number(4), this.number(12))) / 2, 19);
		} else if (!this.is(5)) {
			this.write(graphics, text("starforge.blocked"), 74, 19, ScreenParts.WARNING_COLOR);
		} else if (this.number(6) < this.number(7)) {
			this.write(graphics, text("starforge.charging", this.number(6) * 100 / Math.max(1, this.number(7))), 74, 19, ScreenParts.WARNING_COLOR);
		} else if (!this.is(11)) {
			this.write(graphics, text("starforge.singularity"), 74, 19, ScreenParts.WARNING_COLOR);
		} else {
			this.write(graphics, text("starforge.ready"), 74, 19, GOOD_COLOR);
		}
		this.write(graphics, text("starforge.heat", ScreenParts.number(heat)), 74, 32, plain);
		this.write(graphics, text("starforge.field", this.number(2)), 74, 52, plain);
		this.write(graphics, text("starforge.fuel"), 8, 77, plain);
		if (burning) {
			this.write(graphics, text("starforge.making", ScreenParts.number(this.number(3))), 48, 77, GOOD_COLOR);
			long minutes = this.number(9) / 60;
			this.write(graphics, text(minutes > 0 ? "starforge.lasts" : "starforge.soon", minutes), 48, 88, minutes > 0 ? plain : ScreenParts.WARNING_COLOR);
		}
		this.drawCentered(graphics, text("starforge.feed", this.number(8)), 134, 110, plain);
	}
}
