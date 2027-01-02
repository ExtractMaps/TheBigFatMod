package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.hud.Small;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Everything the player has seen of a world. It shows where things are, and never takes anyone there. */
public class WorldMapScreen extends Screen {
	private static final int LIST = 120;
	private static final int ROW = 24;
	private static final int LIST_TOP = 24;
	private static final int BOTTOM_LINE = 14;
	private static final float SMALLEST = 0.125F;
	private static final float LARGEST = 8;
	private static final float SEAM = 0.0002F;
	private static final int NOT_SEEN = 0xFF2B2D31;

	/** What the list and the map show. */
	private enum Show {
		ALL,
		PLACES,
		WAYSTONES,
		NOTHING;

		boolean has(Mark mark) {
			return this == ALL || this == PLACES && mark.kind() != Mark.Kind.WAYSTONE || this == WAYSTONES && mark.kind() == Mark.Kind.WAYSTONE;
		}

		Component label() {
			return Component.translatable("screen.bigfatmod.map.show." + this.name().toLowerCase(Locale.ROOT));
		}
	}

	private static Show show = Show.ALL;
	private static float zoom = 1;
	private ResourceKey<Level> dimension;
	/** The block in the middle. */
	private double middleX;
	private double middleZ;
	private final List<Mark> marks = new ArrayList<>();
	private double listScroll;
	private boolean dragging;
	@Nullable
	private Mark chosen;

	public WorldMapScreen() {
		super(Component.translatable("screen.bigfatmod.map"));
		var player = Minecraft.getInstance().player;
		this.dimension = player.level().dimension();
		this.middleX = player.getX();
		this.middleZ = player.getZ();
	}

	@Override
	protected void init() {
		int y = this.height - 8;
		this.addRenderableWidget(Button.builder(Component.translatable("screen.bigfatmod.place.new"), button -> this.newPlace(this.isHere() ? this.minecraft.player.blockPosition() : this.at(this.mapMiddle(), this.height / 2.0)))
			.bounds(9, y - 46, LIST - 18, 20).build());
		this.addRenderableWidget(
			CycleButton.builder(Show::label, show)
				.withValues(Show.values())
				.create(9, y - 24, LIST - 18, 20, Component.translatable("screen.bigfatmod.map.show"), (button, now) -> show = now)
		);

		List<ResourceKey<Level>> dimensions = new ArrayList<>(List.of(Level.OVERWORLD, Level.NETHER, Level.END));
		ResourceKey<Level> here = this.minecraft.level.dimension();
		if (!dimensions.contains(here)) {
			dimensions.add(here);
		}
		int right = this.width - 5;
		for (ResourceKey<Level> key : dimensions.reversed()) {
			Component name = Component.translatableWithFallback(key.identifier().toLanguageKey("dimension"), key.identifier().getPath().replace('_', ' '));
			int width = this.font.width(name) + 12;
			Button button = this.addRenderableWidget(Button.builder(name, pressed -> this.show(key)).bounds(right - width, 5, width, 20).build());
			button.active = key != this.dimension;
			right -= width + 3;
		}
	}

	private void show(ResourceKey<Level> dimension) {
		// One block in the Nether is eight in the Overworld.
		if (this.dimension == Level.NETHER && dimension == Level.OVERWORLD) {
			this.middleX *= 8;
			this.middleZ *= 8;
		} else if (this.dimension == Level.OVERWORLD && dimension == Level.NETHER) {
			this.middleX /= 8;
			this.middleZ /= 8;
		} else {
			this.middleX = 0;
			this.middleZ = 0;
		}
		this.dimension = dimension;
		if (this.isHere()) {
			this.middleX = this.minecraft.player.getX();
			this.middleZ = this.minecraft.player.getZ();
		}
		this.listScroll = 0;
		this.chosen = null;
		this.rebuildWidgets();
	}

	private boolean isHere() {
		return this.dimension == this.minecraft.level.dimension();
	}

	private int mapMiddle() {
		return (this.width + LIST) / 2;
	}

	private float screenX(double x) {
		return (float)((x - this.middleX) * zoom + this.mapMiddle());
	}

	private float screenY(double z) {
		return (float)((z - this.middleZ) * zoom + this.height / 2.0);
	}

	/** The block below a point of the screen, on the ground as far as that is known. */
	private BlockPos at(double x, double y) {
		int blockX = Mth.floor((x - this.mapMiddle()) / zoom + this.middleX);
		int blockZ = Mth.floor((y - this.height / 2.0) / zoom + this.middleZ);
		int height = this.minecraft.player.getBlockY();
		if (this.isHere() && !WorldMapper.isNether(this.minecraft.level) && this.minecraft.level.hasChunk(blockX >> 4, blockZ >> 4)) {
			height = this.minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
		}
		return new BlockPos(blockX, height, blockZ);
	}

	private void newPlace(BlockPos pos) {
		if (WorldMapper.places() != null) {
			this.minecraft.gui.setScreen(new PlaceScreen(this, GlobalPos.of(this.dimension, pos), null));
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		MapStore store = WorldMapper.store();
		graphics.fill(0, 0, this.width, this.height, NOT_SEEN);
		if (store != null) {
			int size = MapStore.SIZE;
			int firstX = Mth.floor((this.middleX - (this.mapMiddle() - LIST) / zoom) / size);
			int lastX = Mth.floor((this.middleX + (this.width - this.mapMiddle()) / zoom) / size);
			int firstZ = Mth.floor((this.middleZ - this.height / 2.0 / zoom) / size);
			int lastZ = Mth.floor((this.middleZ + this.height / 2.0 / zoom) / size);
			graphics.pose().pushMatrix();
			graphics.pose().translate(this.mapMiddle(), this.height / 2F);
			graphics.pose().scale(zoom, zoom);
			for (int z = firstZ; z <= lastZ; z++) {
				for (int x = firstX; x <= lastX; x++) {
					MapTexture texture = store.texture(this.dimension, x, z);
					if (texture != null) {
						graphics.pose().pushMatrix();
						graphics.pose().translate((float)(x * (double)size - this.middleX), (float)(z * (double)size - this.middleZ));
						// A hair bigger than it is, and without the very edge of the picture, so that no line shows between two of them.
						graphics.pose().scale(1 + SEAM, 1 + SEAM);
						graphics.blit(texture.view(), texture.sampler(), 0, 0, size, size, SEAM, 1 - SEAM, SEAM, 1 - SEAM);
						graphics.pose().popMatrix();
					}
				}
			}
			graphics.pose().popMatrix();
		}
		graphics.nextStratum();

		this.marks.clear();
		Mark.in(this.dimension, this.minecraft.player.blockPosition()).stream().filter(show::has).forEach(this.marks::add);
		for (Mark mark : this.marks) {
			mark.draw(graphics, this.screenX(mark.pos().pos().getX() + 0.5), this.screenY(mark.pos().pos().getZ() + 0.5), 1);
		}
		if (this.isHere()) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(this.screenX(this.minecraft.player.getX()), this.screenY(this.minecraft.player.getZ()));
			graphics.pose().rotate((float)Math.toRadians(this.minecraft.player.getYRot() + 180));
			graphics.pose().scale(1.5F, 1.5F);
			graphics.blit(GuiPipeline.TEXTURED, Minimap.ARROW, -4, -4, 0, 0, 8, 8, 8, 8);
			graphics.pose().popMatrix();
		}
		graphics.nextStratum();
		this.extractLine(graphics);
		this.extractList(graphics);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		Mark mark = this.markAt(graphics.mouseX(), graphics.mouseY());
		if (mark != null) {
			List<Component> lines = new ArrayList<>();
			lines.add(mark.name());
			lines.add(Component.translatable("map.bigfatmod.kind." + mark.kind().name().toLowerCase(Locale.ROOT)).withColor(0xA8B0B8));
			if (this.isHere()) {
				lines.add(this.distance(mark).copy().withColor(0xA8B0B8));
			}
			ItemTier tier = mark.kind() == Mark.Kind.WAYSTONE ? ItemTier.EPIC : ItemTier.COMMON;
			graphics.setComponentTooltipForNextFrame(this.font, lines, graphics.mouseX(), graphics.mouseY(), tier.style());
		}
	}

	private Component distance(Mark mark) {
		return Component.translatable("map.bigfatmod.blocks", mark.distance(this.minecraft.player.blockPosition()));
	}

	/** What is below the mouse. */
	private void extractLine(GuiGraphicsExtractor graphics) {
		int top = this.height - BOTTOM_LINE;
		graphics.fill(LIST, top, this.width, this.height, 0xB0000000);
		BlockPos pos = this.at(graphics.mouseX(), graphics.mouseY());
		Component text = Component.literal("X " + pos.getX() + "  Z " + pos.getZ());
		if (this.isHere() && this.minecraft.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
			text = text.copy().append("   ").append(Minimap.biome(this.minecraft.level, pos));
		}
		graphics.text(this.font, text, LIST + 6, top + 3, 0xFFFFFFFF);
		Component help = Component.translatable("screen.bigfatmod.map.help");
		if (this.font.width(help) * Small.SCALE + this.font.width(text) + 24 < this.width - LIST) {
			Small.text(graphics, this.font, help, this.width - 6, top + 4, 0xFFC0C4C8, 1);
		}
	}

	private int listHeight() {
		return this.height - 62 - LIST_TOP;
	}

	private void extractList(GuiGraphicsExtractor graphics) {
		Minimap.panel(graphics, 0, 0, LIST, this.height);
		graphics.text(this.font, this.title, 9, 9, 0xFF404040, false);
		this.listScroll = Math.clamp(this.listScroll, 0, Math.max(0, this.marks.size() * ROW - this.listHeight()));
		if (this.marks.isEmpty()) {
			graphics.textWithWordWrap(this.font, Component.translatable("screen.bigfatmod.map.empty"), 9, LIST_TOP + 4, LIST - 18, 0xFF606060, false);
			return;
		}
		graphics.enableScissor(8, LIST_TOP, LIST - 8, LIST_TOP + this.listHeight());
		boolean nearest = this.isHere();
		Mark hovered = this.rowAt(graphics.mouseX(), graphics.mouseY());
		for (int i = 0; i < this.marks.size(); i++) {
			Mark mark = this.marks.get(i);
			int top = LIST_TOP + i * ROW - (int)this.listScroll;
			boolean highlighted = nearest && mark.kind() == Mark.Kind.WAYSTONE;
			nearest &= mark.kind() != Mark.Kind.WAYSTONE;
			graphics.fill(8, top, LIST - 8, top + ROW - 2, 0xFF373737);
			graphics.fill(9, top + 1, LIST - 8, top + ROW - 2, 0xFFFFFFFF);
			graphics.fill(9, top + 1, LIST - 9, top + ROW - 3, mark.equals(hovered) ? 0xFFAFAFAF : highlighted ? 0xFF7F95BE : 0xFF8B8B8B);
			mark.draw(graphics, 19, top + 11, 1);
			String name = mark.name().getString();
			if (this.font.width(name) > LIST - 44) {
				name = this.font.plainSubstrByWidth(name, LIST - 50) + "…";
			}
			graphics.text(this.font, name, 31, top + 3, mark.isVisible() ? 0xFFFFFFFF : 0xFFC8C8C8);
			if (this.isHere()) {
				Component below = highlighted ? Component.translatable("screen.bigfatmod.map.nearest", this.distance(mark)) : this.distance(mark);
				Small.text(graphics, this.font, below, 31, top + 13, 0xFFE6E6E6, 0);
			}
		}
		graphics.disableScissor();
	}

	@Nullable
	private Mark rowAt(double x, double y) {
		if (x < 8 || x >= LIST - 8 || y < LIST_TOP || y >= LIST_TOP + this.listHeight()) {
			return null;
		}
		int index = (int)((y - LIST_TOP + this.listScroll) / ROW);
		return index < this.marks.size() ? this.marks.get(index) : null;
	}

	@Nullable
	private Mark markAt(double x, double y) {
		if (x < LIST) {
			return null;
		}
		for (Mark mark : this.marks.reversed()) {
			if (Math.abs(this.screenX(mark.pos().pos().getX() + 0.5) - x) <= 7 && Math.abs(this.screenY(mark.pos().pos().getZ() + 0.5) - y) <= 7) {
				return mark;
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		Mark row = this.rowAt(event.x(), event.y());
		if (row != null) {
			if (row.place() != null && (event.isRightMouse() || doubleClick && row.equals(this.chosen))) {
				this.edit(row);
			} else {
				this.chosen = row;
				this.middleX = row.pos().pos().getX() + 0.5;
				this.middleZ = row.pos().pos().getZ() + 0.5;
			}
			return true;
		}
		if (event.x() < LIST) {
			return false;
		}
		if (event.isRightMouse()) {
			Mark mark = this.markAt(event.x(), event.y());
			if (mark == null) {
				this.newPlace(this.at(event.x(), event.y()));
			} else if (mark.place() != null) {
				this.edit(mark);
			}
			return true;
		}
		this.dragging = event.isLeftMouse();
		return this.dragging;
	}

	private void edit(Mark mark) {
		this.minecraft.gui.setScreen(new PlaceScreen(this, mark.pos(), mark.place()));
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (!this.dragging) {
			return super.mouseDragged(event, dx, dy);
		}
		this.middleX -= dx / zoom;
		this.middleZ -= dy / zoom;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (x < LIST) {
			this.listScroll -= scrollY * ROW;
			return true;
		}
		// What is below the mouse stays there.
		double blockX = (x - this.mapMiddle()) / zoom + this.middleX;
		double blockZ = (y - this.height / 2.0) / zoom + this.middleZ;
		zoom = (float)Math.clamp(zoom * Math.pow(Math.sqrt(2), Math.signum(scrollY)), SMALLEST, LARGEST);
		this.middleX = blockX - (x - this.mapMiddle()) / zoom;
		this.middleZ = blockZ - (y - this.height / 2.0) / zoom;
		return true;
	}

	/** The key that opens the map also closes it. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (Keys.MAP.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
