package com.extractmaps.bigfatmod.client.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.tool.DroneDockBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The drone of a dock, on top of it or on its way. */
public class DroneRenderer implements BlockEntityRenderer<DroneDockBlockEntity, DroneRenderer.State> {
	private static final Identifier BODY = BigFatMod.id("textures/entity/drone.png");
	private static final Identifier ROTOR = BigFatMod.id("textures/entity/drone_rotor.png");
	private static final float PIXEL = 1 / 16.0F;

	public DroneRenderer(BlockEntityRendererProvider.Context context) {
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
	public void extractRenderState(DroneDockBlockEntity dock, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(dock, state, partialTicks, cameraPosition, breakProgress);
		long now = dock.getLevel() == null ? 0 : dock.getLevel().getGameTime();
		state.place = dock.dronePlace(now + partialTicks);
		state.flying = dock.isFlying();
		state.time = now % 7200 + partialTicks;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(state.place.x, state.place.y + (state.flying ? 0.04 * Math.sin(state.time * 0.4) : 0), state.place.z);
		if (state.flying) {
			poseStack.rotateDegrees(Axis.YP, state.time * 2);
		}
		RenderType body = RenderTypes.entityCutout(BODY);
		box(poseStack, collector, body, 0, 0, 0, 3, 1.5F, 3);
		for (int i = 0; i < 4; i++) {
			poseStack.pushPose();
			poseStack.rotateDegrees(Axis.YP, 45 + i * 90);
			box(poseStack, collector, body, 4.5F, 0.5F, 0, 2, 0.4F, 0.5F);
			poseStack.translate(6 * PIXEL, 1.5F * PIXEL, 0);
			poseStack.rotateDegrees(Axis.YP, state.flying ? state.time * 50 : 0);
			box(poseStack, collector, RenderTypes.entityCutout(ROTOR), 0, 0, 0, 2.5F, 0.2F, 0.5F);
			poseStack.popPose();
		}
		poseStack.popPose();
	}

	/** In pixels: where its middle is, and how far it goes to each side. */
	private static void box(PoseStack poseStack, SubmitNodeCollector collector, RenderType type, float x, float y, float z, float width, float height, float depth) {
		poseStack.pushPose();
		poseStack.translate(x * PIXEL, y * PIXEL, z * PIXEL);
		poseStack.scale(width * PIXEL, height * PIXEL, depth * PIXEL);
		collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> StarRenderer.cube(pose, buffer, 0xFFFFFFFF));
		poseStack.popPose();
	}

	public static class State extends BlockEntityRenderState {
		private Vec3 place = Vec3.ZERO;
		private boolean flying;
		private float time;
	}
}
