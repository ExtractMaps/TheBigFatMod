package com.extractmaps.bigfatmod.qol.client.waystone;

import com.extractmaps.bigfatmod.qol.waystone.TravelRequest;
import com.extractmaps.bigfatmod.qol.waystone.WaystoneList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** All places a player can travel to from a waystone. */
public class WaystoneScreen extends Screen {
	private static final int ROW = 26;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFFA0A0A0;
	private static final int GREEN = 0xFF80FF20;
	private static final int RED = 0xFFFF6060;

	private final WaystoneList data;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	@Nullable
	private PlaceList list;
	@Nullable
	private Button travel;

	public WaystoneScreen(WaystoneList data) {
		super(Component.literal(data.name()));
		this.data = data;
	}

	@Override
	protected void init() {
		this.layout.addTitleHeader(this.title, this.font);
		if (this.data.places().isEmpty()) {
			this.layout.addToContents(new StringWidget(Component.translatable("screen.bigfatmod.waystone.empty"), this.font));
		} else {
			this.list = this.layout.addToContents(new PlaceList());
		}
		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.travel = footer.addChild(Button.builder(Component.translatable("screen.bigfatmod.waystone.travel"), button -> this.travel()).width(150).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(150).build());
		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
		this.updateButton();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		if (this.list != null) {
			this.list.updateSize(this.width, this.layout);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private boolean canPay(WaystoneList.Entry entry) {
		return this.minecraft.player.hasInfiniteMaterials() || this.minecraft.player.experienceLevel >= entry.levels();
	}

	private void updateButton() {
		PlaceRow row = this.list == null ? null : this.list.getSelected();
		this.travel.active = row != null && this.canPay(row.entry);
	}

	private void travel() {
		PlaceRow row = this.list == null ? null : this.list.getSelected();
		if (row != null && this.canPay(row.entry)) {
			ClientPlayNetworking.send(new TravelRequest(this.data.from(), row.entry.place()));
			this.onClose();
		}
	}

	private class PlaceList extends ObjectSelectionList<PlaceRow> {
		PlaceList() {
			super(Minecraft.getInstance(), WaystoneScreen.this.width, WaystoneScreen.this.layout.getContentHeight(), WaystoneScreen.this.layout.getHeaderHeight(), ROW);
			WaystoneScreen.this.data.places().forEach(entry -> this.addEntry(new PlaceRow(entry)));
		}

		@Override
		public int getRowWidth() {
			return 260;
		}

		@Override
		public void setSelected(@Nullable PlaceRow row) {
			super.setSelected(row);
			if (WaystoneScreen.this.travel != null) {
				WaystoneScreen.this.updateButton();
			}
		}
	}

	private class PlaceRow extends ObjectSelectionList.Entry<PlaceRow> {
		private final WaystoneList.Entry entry;
		private final Component place;

		PlaceRow(WaystoneList.Entry entry) {
			this.entry = entry;
			Minecraft client = Minecraft.getInstance();
			if (client.level.dimension() == entry.place().dimension()) {
				int blocks = (int)Math.sqrt(WaystoneScreen.this.data.from().distSqr(entry.place().pos()));
				this.place = Component.translatable("screen.bigfatmod.waystone.distance", blocks);
			} else {
				var dimension = entry.place().dimension().identifier();
				this.place = Component.translatableWithFallback(dimension.toLanguageKey("dimension"), dimension.getPath().replace('_', ' '));
			}
		}

		@Override
		public Component getNarration() {
			return Component.translatable("narrator.select", this.entry.name());
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			var font = WaystoneScreen.this.font;
			int y = this.getContentY() + 2;
			graphics.text(font, Component.literal(this.entry.name()), this.getContentX() + 4, y, WHITE, true);
			graphics.text(font, this.place, this.getContentX() + 4, y + 10, GREY, true);
			Component levels = Component.translatable("screen.bigfatmod.waystone.levels", this.entry.levels());
			graphics.text(font, levels, this.getContentRight() - 4 - font.width(levels), y + 5, WaystoneScreen.this.canPay(this.entry) ? GREEN : RED, true);
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			PlaceList list = WaystoneScreen.this.list;
			list.setSelected(this);
			if (doubleClick) {
				WaystoneScreen.this.travel();
			}
			return super.mouseClicked(event, doubleClick);
		}
	}
}
