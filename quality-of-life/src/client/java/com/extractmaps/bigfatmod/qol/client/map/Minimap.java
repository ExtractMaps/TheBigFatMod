package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.client.Amount;
import com.extractmaps.bigfatmod.qol.client.Choice;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.hud.HudPart;
import com.extractmaps.bigfatmod.qol.client.hud.Small;
import com.extractmaps.bigfatmod.qol.mixin.client.GuiGraphicsExtractorAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Matrix3x2f;

/** The small map in the corner, with what is around the player. */
public final class Minimap implements HudPart.Content {
	static final Identifier ARROW = Identifier.withDefaultNamespace("textures/map/decorations/player.png");
	private static final int FRAME = 4;
	private static final int LINE = 9;
	private static final int NOT_SEEN = 0xFF141518;
	/** Mobs that are this much higher or lower are not on the map. */
	private static final int HEIGHT = 24;
	private final List<Component> lines = new ArrayList<>();
	private int size;
	/** For the map that turns with the player, in radians. */
	private float cos;
	private float sin;
	private float scale;
	private boolean round;

	@Override
	public int[] measure(Minecraft client, boolean example) {
		if (WorldMapper.window() == null) {
			return null;
		}
		this.size = (int)Amount.MINIMAP_SIZE.value();
		this.lines.clear();
		BlockPos pos = client.player.blockPosition();
		if (Setting.MINIMAP_COORDINATES.isOn()) {
			this.lines.add(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
		}
		Component biome = Setting.MINIMAP_BIOME.isOn() ? biome(client.level, pos) : null;
		Component time = Setting.MINIMAP_TIME.isOn() && client.level.dimensionType().hasSkyLight() ? time(client.level) : null;
		if (biome != null && time != null) {
			Component both = biome.copy().append("   ").append(time);
			if (client.font.width(both) * Small.SCALE <= this.size + 2 * FRAME) {
				this.lines.add(both);
			} else {
				this.lines.add(biome);
				this.lines.add(time);
			}
		} else if (biome != null) {
			this.lines.add(biome);
		} else if (time != null) {
			this.lines.add(time);
		}
		return new int[] {this.size + 2 * FRAME, this.size + 2 * FRAME + (this.lines.isEmpty() ? 0 : 2 + LINE * this.lines.size())};
	}

	static Component biome(ClientLevel level, BlockPos pos) {
		return level.getBiome(pos).unwrapKey().map(key -> (Component)Component.translatable(key.identifier().toLanguageKey("biome"))).orElse(Component.empty());
	}

	private static Component time(ClientLevel level) {
		// A day starts at six in the morning.
		long ticks = level.getOverworldClockTime();
		long ofDay = Math.floorMod(ticks + 6000, 24000L);
		String clock = String.format(Locale.ROOT, "%02d:%02d", ofDay / 1000, ofDay % 1000 * 60 / 1000);
		return Component.translatable("map.bigfatmod.time", Math.floorDiv(ticks, 24000L) + 1, clock);
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		long start = System.nanoTime();
		this.drawMap(graphics, client);
		WorldMapper.drawn(System.nanoTime() - start);
	}

	private void drawMap(GuiGraphicsExtractor graphics, Minecraft client) {
		LocalPlayer player = client.player;
		float partial = graphics.deltaTracker().getGameTimeDeltaPartialTick(false);
		double x = Mth.lerp(partial, player.xo, player.getX());
		double z = Mth.lerp(partial, player.zo, player.getZ());
		float yaw = player.getViewYRot(partial);
		this.round = Choice.MINIMAP_SHAPE.is("round");
		this.scale = (float)Amount.MINIMAP_ZOOM.value();
		if (WorldMapper.isInCave()) {
			// A cave is small, and only this much of it is known.
			this.scale = Math.max(this.scale, 2);
		}
		float angle = Choice.MINIMAP_TURNING.is("player") ? (float)Math.toRadians(180 - yaw) : 0;
		this.cos = Mth.cos(angle);
		this.sin = Mth.sin(angle);

		float radius = this.size / 2F;
		float middle = FRAME + radius;
		if (this.round) {
			disc(graphics, middle, radius + FRAME, 0xFF000000);
			disc(graphics, middle, radius + FRAME - 1, 0xFFC6C6C6);
			disc(graphics, middle, radius + 1, 0xFF373737);
			disc(graphics, middle, radius, NOT_SEEN);
		} else {
			panel(graphics, 0, 0, this.size + 2 * FRAME, this.size + 2 * FRAME);
			graphics.fill(FRAME - 1, FRAME - 1, FRAME + this.size + 1, FRAME + this.size + 1, 0xFF373737);
			graphics.fill(FRAME, FRAME, FRAME + this.size, FRAME + this.size, NOT_SEEN);
		}
		float picture = WorldMapper.isInCave() ? WorldMapper.CAVE_WINDOW : WorldMapper.WINDOW;
		float u = (float)(Mth.positiveModulo(x, picture) / picture);
		float v = (float)(Mth.positiveModulo(z, picture) / picture);
		((GuiGraphicsExtractorAccessor)graphics).bigfatmod$state().addGuiElement(
			MapShape.of(WorldMapper.window().setup(), new Matrix3x2f(graphics.pose()), middle, middle, radius, this.round, u, v, 1 / this.scale / picture, angle)
		);

		this.mobs(graphics, client, x, z, partial, middle, radius);
		this.marks(graphics, client, x, z, middle, radius);
		this.letters(graphics, client, middle, radius);

		graphics.pose().pushMatrix();
		graphics.pose().translate(middle, middle);
		graphics.pose().rotate((float)Math.toRadians(yaw + 180) + angle);
		graphics.blit(GuiPipeline.TEXTURED, ARROW, -4, -4, 0, 0, 8, 8, 8, 8);
		graphics.pose().popMatrix();

		for (int i = 0; i < this.lines.size(); i++) {
			Small.text(graphics, client.font, this.lines.get(i), middle, this.size + 2 * FRAME + 3 + i * LINE, i == 0 ? Small.WHITE : 0xFFD8DCE0, 0.5F);
		}
	}

	/** The plain light grey of the game's own screens. */
	static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		int right = x + width;
		int bottom = y + height;
		graphics.fill(x + 1, y, right - 1, bottom, 0xFF000000);
		graphics.fill(x, y + 1, right, bottom - 1, 0xFF000000);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFFC6C6C6);
		graphics.fill(x + 1, y + 1, right - 2, y + 2, 0xFFFFFFFF);
		graphics.fill(x + 1, y + 1, x + 2, bottom - 2, 0xFFFFFFFF);
		graphics.fill(x + 2, bottom - 2, right - 1, bottom - 1, 0xFF555555);
		graphics.fill(right - 2, y + 2, right - 1, bottom - 1, 0xFF555555);
	}

	private static void disc(GuiGraphicsExtractor graphics, float middle, float radius, int color) {
		int rows = Math.round(2 * radius);
		for (int row = 0; row < rows; row++) {
			double y = row + 0.5 - radius;
			int half = (int)Math.round(Math.sqrt(radius * radius - y * y));
			graphics.fill(Math.round(middle) - half, Math.round(middle - radius) + row, Math.round(middle) + half, Math.round(middle - radius) + row + 1, color);
		}
	}

	/** From blocks east and south of the player to pixels right and down of the middle. */
	private float right(double east, double south) {
		return (float)(east * this.cos - south * this.sin) * this.scale;
	}

	private float down(double east, double south) {
		return (float)(east * this.sin + south * this.cos) * this.scale;
	}

	private boolean isInside(float right, float down, float radius) {
		return this.round ? right * right + down * down <= radius * radius : Math.abs(right) <= radius && Math.abs(down) <= radius;
	}

	private void mobs(GuiGraphicsExtractor graphics, Minecraft client, double x, double z, float partial, float middle, float radius) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity.isInvisible() || Math.abs(entity.getY() - client.player.getY()) > HEIGHT) {
				continue;
			}
			int color = color(living);
			if (color == 0) {
				continue;
			}
			double east = Mth.lerp(partial, entity.xo, entity.getX()) - x;
			double south = Mth.lerp(partial, entity.zo, entity.getZ()) - z;
			float right = this.right(east, south);
			float down = this.down(east, south);
			if (!this.isInside(right, down, radius - 2) || !isInView(client.level, entity)) {
				continue;
			}
			graphics.pose().pushMatrix();
			graphics.pose().translate(middle + right, middle + down);
			graphics.fill(-2, -2, 2, 2, 0xFF000000);
			graphics.fill(-1, -1, 1, 1, color);
			graphics.pose().popMatrix();
		}
	}

	/** 0 for what is not shown. */
	private static int color(LivingEntity entity) {
		if (entity instanceof Enemy) {
			return Setting.MINIMAP_HOSTILE.isOn() && WorldMapper.marks().monsters() ? 0xFFFF5040 : 0;
		}
		if (entity instanceof AbstractVillager) {
			return Setting.MINIMAP_VILLAGERS.isOn() ? 0xFFFFD050 : 0;
		}
		return entity instanceof Mob && Setting.MINIMAP_ANIMALS.isOn() ? 0xFFFFFFFF : 0;
	}

	/** The map must not tell what is in the caves below, or behind the walls of this one. */
	private static boolean isInView(ClientLevel level, Entity entity) {
		BlockPos pos = entity.blockPosition();
		if (WorldMapper.isInCave() || WorldMapper.isNether(level)) {
			return WorldMapper.isInView(pos);
		}
		return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 2;
	}

	private void marks(GuiGraphicsExtractor graphics, Minecraft client, double x, double z, float middle, float radius) {
		boolean nearest = true;
		for (Mark mark : Mark.in(client.level.dimension(), client.player.blockPosition())) {
			if (!mark.isVisible()) {
				continue;
			}
			double east = mark.pos().pos().getX() + 0.5 - x;
			double south = mark.pos().pos().getZ() + 0.5 - z;
			float right = this.right(east, south);
			float down = this.down(east, south);
			float edge = radius - 5;
			if (!this.isInside(right, down, edge)) {
				// Of the waystones only the nearest sticks to the side, or there would be a whole row of them.
				if (mark.kind() == Mark.Kind.WAYSTONE && !nearest) {
					continue;
				}
				float by = this.round ? edge / Mth.sqrt(right * right + down * down) : edge / Math.max(Math.abs(right), Math.abs(down));
				right *= by;
				down *= by;
			}
			nearest &= mark.kind() != Mark.Kind.WAYSTONE;
			mark.draw(graphics, middle + right, middle + down, mark.place() == null ? 0.7F : 0.8F);
		}
	}

	private void letters(GuiGraphicsExtractor graphics, Minecraft client, float middle, float radius) {
		String[] names = {"N", "E", "S", "W"};
		int[][] directions = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
		for (int i = 0; i < 4; i++) {
			float right = (directions[i][0] * this.cos - directions[i][1] * this.sin) * (radius - 4);
			float down = (directions[i][0] * this.sin + directions[i][1] * this.cos) * (radius - 4);
			if (!this.round) {
				float by = (radius - 4) / Math.max(Math.abs(right), Math.abs(down));
				right *= by;
				down *= by;
			}
			Component letter = Component.translatable("map.bigfatmod.direction." + names[i].toLowerCase(Locale.ROOT));
			Small.text(graphics, client.font, letter, middle + right + 0.5F, middle + down - 3, i == 0 ? 0xFFFF8A78 : Small.WHITE, 0.5F);
		}
	}
}
