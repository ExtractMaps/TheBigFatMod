package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.crafting.FabricatorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The item that a fabricator makes, turning slowly inside its glass. */
public class FabricatorRenderer implements BlockEntityRenderer<FabricatorBlockEntity, FabricatorRenderer.State> {
	private final ItemModelResolver items;

	public FabricatorRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		FabricatorBlockEntity fabricator, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		BlockEntityRenderer.super.extractRenderState(fabricator, state, partialTicks, cameraPosition, breakProgress);
		state.item = null;
		if (!fabricator.shown().isBlank() && fabricator.getLevel() != null) {
			state.item = new ItemStackRenderState();
			state.angle = (fabricator.getLevel().getGameTime() % 360 + partialTicks) * 3.0F;
			this.items.updateForTopItem(state.item, fabricator.shown().toStack(), ItemDisplayContext.GROUND, fabricator.getLevel(), null, 0);
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.item == null) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(0.5F, 0.34F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, state.angle);
		state.item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	public static class State extends BlockEntityRenderState {
		private @Nullable ItemStackRenderState item;
		private float angle;
	}
}
