package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.client.RotatingBlockRenderer.Part;
import com.extractmaps.bigfatmod.steam.SteamHammerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The head of the steam hammer, which falls with each strike. */
class SteamHammerRenderer implements BlockEntityRenderer<SteamHammerBlockEntity, SteamHammerRenderer.State> {
	private static final float FALL = 4.0F / 16.0F;
	private static final Part HEAD = new Part(RotatingModels.STEAM_HAMMER_HEAD, Direction.UP);

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		SteamHammerBlockEntity hammer, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		BlockEntityRenderer.super.extractRenderState(hammer, state, partialTicks, cameraPosition, breakProgress);
		state.drop = hammer.getLevel() != null ? hammer.drop((double)hammer.getLevel().getGameTime() + partialTicks) : 0.0F;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, -state.drop * FALL, 0.0F);
		RotatingBlockRenderer.submitPart(state, HEAD, BlockPos.ZERO, poseStack, collector);
		poseStack.popPose();
	}

	static class State extends RotatingBlockRenderer.State {
		private float drop;
	}
}
