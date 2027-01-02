package com.extractmaps.bigfatmod.qol.client.map;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/**
 * A square or round piece of a picture, turned by an angle.
 *
 * @param radius   half the width on the screen
 * @param u        the middle of the piece in the picture, from 0 to 1
 * @param perPixel how much of the picture is below one pixel
 * @param angle    by which the picture is turned clockwise
 */
record MapShape(
	TextureSetup textureSetup, Matrix3x2f pose, float x, float y, float radius, boolean round, float u, float v, float perPixel, float angle,
	@Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
	private static final int SIDES = 48;

	static MapShape of(TextureSetup texture, Matrix3x2f pose, float x, float y, float radius, boolean round, float u, float v, float perPixel, float angle) {
		ScreenRectangle bounds = new ScreenRectangle((int)(x - radius), (int)(y - radius), (int)Math.ceil(2 * radius) + 1, (int)Math.ceil(2 * radius) + 1).transformMaxBounds(pose);
		return new MapShape(texture, pose, x, y, radius, round, u, v, perPixel, angle, null, bounds);
	}

	@Override
	public GuiPipeline pipeline() {
		return GuiPipeline.TEXTURED;
	}

	@Override
	public void buildVertices(VertexConsumer vertices) {
		if (!this.round) {
			this.vertex(vertices, -this.radius, -this.radius);
			this.vertex(vertices, -this.radius, this.radius);
			this.vertex(vertices, this.radius, this.radius);
			this.vertex(vertices, this.radius, -this.radius);
			return;
		}
		// Each four-sided piece covers two sides of the circle.
		for (int i = 0; i < SIDES; i += 2) {
			this.vertex(vertices, 0, 0);
			this.corner(vertices, i + 2);
			this.corner(vertices, i + 1);
			this.corner(vertices, i);
		}
	}

	private void corner(VertexConsumer vertices, int side) {
		double turn = 2 * Math.PI * side / SIDES;
		this.vertex(vertices, (float)Math.cos(turn) * this.radius, (float)Math.sin(turn) * this.radius);
	}

	private void vertex(VertexConsumer vertices, float dx, float dy) {
		float cos = (float)Math.cos(this.angle);
		float sin = (float)Math.sin(this.angle);
		// From the screen back to the picture.
		float east = dx * cos + dy * sin;
		float south = -dx * sin + dy * cos;
		vertices.addVertexWith2DPose(this.pose, this.x + dx, this.y + dy).setUv(this.u + east * this.perPixel, this.v + south * this.perPixel).setColor(-1);
	}
}
