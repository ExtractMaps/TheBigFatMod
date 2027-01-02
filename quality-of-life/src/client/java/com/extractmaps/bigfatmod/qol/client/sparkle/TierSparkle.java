package com.extractmaps.bigfatmod.qol.client.sparkle;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Small stars that twinkle around dropped items that are rare or better, in the colour of their tier and more of them for every tier. */
public final class TierSparkle {
	/** The size of one pixel of a star, the same as one of an item on the ground. */
	private static final float PIXEL = 0.03125F;
	/** In ticks: how long a star is seen, and how long until the next one in its place. */
	private static final float LIFE = 16;
	private static final float PERIOD = 28;
	private static final int WHITE = 0xFFFFFF;

	private TierSparkle() {
	}

	/** What the renderer keeps about a dropped item between looking at it and drawing it. */
	public interface State {
		void bigfatmod$setSparkle(@Nullable ItemTier tier);

		@Nullable
		ItemTier bigfatmod$sparkle();
	}

	@Nullable
	public static ItemTier of(ItemStack stack) {
		if (!Setting.TIER_SPARKLE.isOn() || stack.isEmpty()) {
			return null;
		}
		ItemTier tier = ItemTier.of(stack);
		return tier.compareTo(ItemTier.RARE) >= 0 ? tier : null;
	}

	public static void submit(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		ItemTier tier = ((State)state).bigfatmod$sparkle();
		if (tier == null) {
			return;
		}

		int stars = 2 + tier.ordinal() - ItemTier.RARE.ordinal();
		float time = state.ageInTicks + state.bobOffset * 20;
		float bob = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.1F + 0.1F;
		Vector3f right = new Vector3f(1, 0, 0).rotate(camera.orientation);
		Vector3f up = new Vector3f(0, 1, 0).rotate(camera.orientation);
		Vector3f near = new Vector3f(0, 0, 1).rotate(camera.orientation);

		collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
			for (int i = 0; i < stars; i++) {
				float moved = time + PERIOD * i / stars;
				int round = Mth.floor(moved / PERIOD);
				float age = moved - round * PERIOD;
				if (age >= LIFE) {
					continue;
				}
				// Every star has its own side of the item, and another spot there each time.
				float angle = Mth.TWO_PI * (i + random(round, i, 0)) / stars;
				float distance = 0.2F + 0.14F * random(round, i, 1);
				Vector3f middle = new Vector3f(0, 0.28F + bob + 0.05F * age / LIFE, 0)
					.fma(Mth.cos(angle) * distance, right)
					.fma(Mth.sin(angle) * distance, up)
					.fma(0.25F, near);
				star(pose, buffer, middle, right, up, size(age), tier.color());
			}
		});
	}

	/** A star starts as a dot, opens and closes again. */
	private static int size(float age) {
		float part = age / LIFE;
		return part < 0.18F || part >= 0.82F ? 0 : part < 0.36F || part >= 0.64F ? 1 : 2;
	}

	private static void star(PoseStack.Pose pose, VertexConsumer buffer, Vector3f middle, Vector3f right, Vector3f up, int size, int color) {
		pixel(pose, buffer, middle, right, up, 0, 0, size == 0 ? color : WHITE);
		for (int i = 1; i <= size; i++) {
			int shade = i == size ? color : ARGB.srgbLerp(0.55F, color, WHITE);
			pixel(pose, buffer, middle, right, up, i, 0, shade);
			pixel(pose, buffer, middle, right, up, -i, 0, shade);
			pixel(pose, buffer, middle, right, up, 0, i, shade);
			pixel(pose, buffer, middle, right, up, 0, -i, shade);
		}
	}

	private static void pixel(PoseStack.Pose pose, VertexConsumer buffer, Vector3f middle, Vector3f right, Vector3f up, int x, int y, int color) {
		corner(pose, buffer, middle, right, up, x - 0.5F, y - 0.5F, color);
		corner(pose, buffer, middle, right, up, x + 0.5F, y - 0.5F, color);
		corner(pose, buffer, middle, right, up, x + 0.5F, y + 0.5F, color);
		corner(pose, buffer, middle, right, up, x - 0.5F, y + 0.5F, color);
	}

	private static void corner(PoseStack.Pose pose, VertexConsumer buffer, Vector3f middle, Vector3f right, Vector3f up, float x, float y, int color) {
		Vector3f at = new Vector3f(middle).fma(x * PIXEL, right).fma(y * PIXEL, up);
		buffer.addVertex(pose, at.x, at.y, at.z).setColor(0xFF000000 | color);
	}

	/** From 0 to 1, always the same for the same numbers. */
	private static float random(int round, int star, int salt) {
		int mixed = Mth.murmurHash3Mixer(round * 31 + star * 7919 + salt * 104729);
		return (mixed & 0xFFFF) / 65536.0F;
	}
}
