package com.extractmaps.bigfatmod.client.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The star in a starforge: glowing cubes that turn through each other. */
public class StarRenderer implements BlockEntityRenderer<StarforgeBlockEntity, StarRenderer.State> {
	private static final Identifier STAR = BigFatMod.id("textures/entity/star.png");
	private static final int CUBES = 3;

	public StarRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 160;
	}

	@Override
	public void extractRenderState(StarforgeBlockEntity forge, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(forge, state, partialTicks, cameraPosition, breakProgress);
		state.size = forge.starSize();
		if (state.size > 0.0F && forge.getLevel() != null) {
			BlockPos center = forge.center().subtract(forge.getBlockPos());
			state.offset = new Vec3(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
			state.time = forge.getLevel().getGameTime() % 7200 + partialTicks;
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.size <= 0.0F) {
			return;
		}
		float radius = 0.9F + state.size * 1.1F + 0.04F * (float)Math.sin(state.time * 0.1F);
		for (int i = 0; i < CUBES * 2; i++) {
			boolean glow = i >= CUBES;
			float half = glow ? radius * 1.22F : radius;
			poseStack.pushPose();
			poseStack.translate(state.offset.x, state.offset.y, state.offset.z);
			poseStack.rotateDegrees(Axis.YP, state.time * (0.5F + i % CUBES * 0.4F) + i * 37.0F);
			poseStack.rotateDegrees(Axis.XP, i % CUBES * 60.0F + state.time * 0.5F);
			poseStack.rotateDegrees(Axis.ZP, i % CUBES * 60.0F + 45.0F);
			poseStack.scale(half * 0.72F, half * 0.72F, half * 0.72F);
			int color = glow ? 0x30FF9830 : 0xFFFFFFFF;
			collector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(STAR, glow), (pose, buffer) -> cube(pose, buffer, color));
			poseStack.popPose();
		}
	}

	private static void cube(PoseStack.Pose pose, VertexConsumer buffer, int color) {
		float[][] sides = {
			{-1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1}, {1, -1, -1, -1, -1, -1, -1, 1, -1, 1, 1, -1}, {1, -1, 1, 1, -1, -1, 1, 1, -1, 1, 1, 1},
			{-1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1}, {-1, 1, 1, 1, 1, 1, 1, 1, -1, -1, 1, -1}, {-1, -1, -1, 1, -1, -1, 1, -1, 1, -1, -1, 1}
		};
		for (float[] side : sides) {
			for (int i = 0; i < 4; i++) {
				buffer.addVertex(pose, side[i * 3], side[i * 3 + 1], side[i * 3 + 2])
					.setColor(color)
					.setUv(i == 1 || i == 2 ? 1.0F : 0.0F, i < 2 ? 1.0F : 0.0F)
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT)
					.setNormal(pose, 0.0F, 1.0F, 0.0F);
			}
		}
	}

	public static class State extends BlockEntityRenderState {
		private float size;
		private float time;
		private Vec3 offset = Vec3.ZERO;
	}
}
