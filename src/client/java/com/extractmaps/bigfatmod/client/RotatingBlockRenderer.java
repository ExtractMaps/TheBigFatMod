package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws one model, made for a vertical axis, turned to each of the block's axes and spinning at the speed of its network. */
class RotatingBlockRenderer<T extends RotationBlockEntity> implements BlockEntityRenderer<T, RotatingBlockRenderer.State> {
	private final Function<BlockState, ExtraModelKey<BlockStateModel>> modelKey;
	private final Function<BlockState, List<Direction>> axes;
	private final boolean largerThanBlock;

	RotatingBlockRenderer(Function<BlockState, ExtraModelKey<BlockStateModel>> modelKey, Function<BlockState, List<Direction>> axes, boolean largerThanBlock) {
		this.largerThanBlock = largerThanBlock;
		this.modelKey = modelKey;
		this.axes = axes;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		T blockEntity, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		state.model = this.modelKey.apply(blockEntity.getBlockState());
		state.axes = this.axes.apply(blockEntity.getBlockState());
		state.angle = blockEntity.getLevel() != null ? blockEntity.angle((double)blockEntity.getLevel().getGameTime() + partialTicks) : 0.0F;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Direction up : state.axes) {
			submitTurned(state, state.model, up, BlockPos.ZERO, poseStack, collector);
		}
	}

	/** Draws a model that stands at the given offset and turns around the middle of this block. */
	static void submitTurned(
		State state, ExtraModelKey<BlockStateModel> modelKey, Direction up, BlockPos offset, PoseStack poseStack, SubmitNodeCollector collector
	) {
		BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(modelKey);
		if (model == null) {
			return;
		}

		List<BlockStateModelPart> parts = new ArrayList<>();
		model.collectParts(RandomSource.create(0L), parts);
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		// Turn around the world axis, so that blocks facing opposite ways along one line still spin the same way.
		poseStack.rotateDegrees(switch (up.getAxis()) {
			case X -> Axis.XP;
			case Y -> Axis.YP;
			case Z -> Axis.ZP;
		}, state.angle);
		poseStack.translate(offset.getX(), offset.getY(), offset.getZ());
		poseStack.rotate(up.getRotation());
		poseStack.translate(-0.5F, -0.5F, -0.5F);
		collector.submitBlockModel(
			poseStack, Sheets.cutoutBlockItemSheet(), parts, BlockModelRenderState.EMPTY_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0
		);
		if (state.breakProgress != null) {
			collector.submitBreakingBlockModel(poseStack, parts, state.breakProgress.progress(), false);
		}

		poseStack.popPose();
	}

	/** Keeps large models visible when only their edge is on the screen. */
	@Override
	public boolean shouldRenderOffScreen() {
		return this.largerThanBlock;
	}

	@Override
	public int getViewDistance() {
		return 96;
	}

	static class State extends BlockEntityRenderState {
		private @Nullable ExtraModelKey<BlockStateModel> model;
		List<Direction> axes = List.of();
		private float angle;
	}
}
