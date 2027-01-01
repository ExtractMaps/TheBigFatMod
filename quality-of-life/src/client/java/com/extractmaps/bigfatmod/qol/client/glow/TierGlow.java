package com.extractmaps.bigfatmod.qol.client.glow;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A soft beam over dropped items that are rare or better, taller for every tier. */
public final class TierGlow {
	private static final float LIFT = 0.02F;
	private static final int ROUND = 12;

	private TierGlow() {
	}

	/** What the renderer keeps about a dropped item between looking at it and drawing it. */
	public interface State {
		void bigfatmod$setGlow(@Nullable ItemTier tier);

		@Nullable
		ItemTier bigfatmod$glow();
	}

	@Nullable
	public static ItemTier of(ItemStack stack) {
		if (!Setting.TIER_GLOW.isOn() || stack.isEmpty()) {
			return null;
		}
		ItemTier tier = ItemTier.of(stack);
		return tier.compareTo(ItemTier.RARE) >= 0 ? tier : null;
	}

	public static void submit(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		ItemTier tier = ((State)state).bigfatmod$glow();
		if (tier == null) {
			return;
		}

		int step = tier.ordinal() - ItemTier.RARE.ordinal();
		float height = 1.3F + 0.5F * step;
		float halfWidth = 0.13F + 0.02F * step;
		float radius = 0.4F + 0.05F * step;
		int alpha = (int)(120 + 20 * Mth.sin(state.ageInTicks / 12.0F + state.bobOffset));
		int color = alpha << 24 | tier.color();
		int clear = tier.color();

		// The beam is flat and always turned to the player.
		double toX = camera.pos.x - state.x;
		double toZ = camera.pos.z - state.z;
		double distance = Math.max(Math.sqrt(toX * toX + toZ * toZ), 0.001);
		float sideX = (float)(-toZ / distance) * halfWidth;
		float sideZ = (float)(toX / distance) * halfWidth;

		collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
			for (int side = -1; side <= 1; side += 2) {
				quad(
					pose, buffer, side > 0,
					0, LIFT, 0, color,
					side * sideX, LIFT, side * sideZ, clear,
					side * sideX, height, side * sideZ, clear,
					0, height, 0, clear
				);
			}
			for (int i = 0; i < ROUND; i++) {
				float from = Mth.TWO_PI * i / ROUND;
				float middle = Mth.TWO_PI * (i + 0.5F) / ROUND;
				float to = Mth.TWO_PI * (i + 1) / ROUND;
				quad(
					pose, buffer, false,
					0, LIFT, 0, color,
					Mth.sin(from) * radius, LIFT, Mth.cos(from) * radius, clear,
					Mth.sin(middle) * radius, LIFT, Mth.cos(middle) * radius, clear,
					Mth.sin(to) * radius, LIFT, Mth.cos(to) * radius, clear
				);
			}
		});
	}

	/** Four corners with a colour each. Turned around, it can be seen from the other side. */
	private static void quad(
		PoseStack.Pose pose, VertexConsumer buffer, boolean turned,
		float x0, float y0, float z0, int c0, float x1, float y1, float z1, int c1,
		float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3
	) {
		buffer.addVertex(pose, x0, y0, z0).setColor(c0);
		if (turned) {
			buffer.addVertex(pose, x3, y3, z3).setColor(c3);
		} else {
			buffer.addVertex(pose, x1, y1, z1).setColor(c1);
		}
		buffer.addVertex(pose, x2, y2, z2).setColor(c2);
		if (turned) {
			buffer.addVertex(pose, x1, y1, z1).setColor(c1);
		} else {
			buffer.addVertex(pose, x3, y3, z3).setColor(c3);
		}
	}
}
