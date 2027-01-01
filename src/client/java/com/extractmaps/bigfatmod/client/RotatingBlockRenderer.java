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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws one model, made for a vertical axis, turned to each of the block's axes and spinning at the speed of its network. */
class RotatingBlockRenderer<T extends RotationBlockEntity> implements BlockEntityRenderer<T, RotatingBlockRenderer.State> {
	private static final float PUMP_DISTANCE = 5.0F / 16.0F;

	/**
	 * One model that moves with the rotation.
	 *
	 * @param up   where the top of the model points
	 * @param axle middle of the turning, counted from the middle of the block
	 * @param pump goes down and up once in a turn, where others turn around
	 */
	record Part(ExtraModelKey<BlockStateModel> model, Direction up, Vec3 axle, boolean pump) {
		Part(ExtraModelKey<BlockStateModel> model, Direction up) {
			this(model, up, Vec3.ZERO, false);
		}
	}

	private final Function<BlockState, List<Part>> parts;
	private final boolean largerThanBlock;

	RotatingBlockRenderer(Function<BlockState, List<Part>> parts, boolean largerThanBlock) {
		this.parts = parts;
		this.largerThanBlock = largerThanBlock;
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
		state.parts = this.parts.apply(blockEntity.getBlockState());
		state.angle = blockEntity.getLevel() != null ? blockEntity.angle((double)blockEntity.getLevel().getGameTime() + partialTicks) : 0.0F;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Part part : state.parts) {
			submitPart(state, part, BlockPos.ZERO, poseStack, collector);
		}
	}

	/** Draws a part that stands at the given offset from its axle and turns around it. */
	static void submitPart(State state, Part part, BlockPos offset, PoseStack poseStack, SubmitNodeCollector collector) {
		BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(part.model);
		if (model == null) {
			return;
		}

		List<BlockStateModelPart> modelParts = new ArrayList<>();
		model.collectParts(RandomSource.create(0L), modelParts);
		poseStack.pushPose();
		poseStack.translate(0.5 + part.axle.x, 0.5 + part.axle.y, 0.5 + part.axle.z);
		if (part.pump) {
			poseStack.translate(0.0F, (Mth.cos(state.angle * Mth.DEG_TO_RAD) - 1.0F) / 2.0F * PUMP_DISTANCE, 0.0F);
		} else {
			// Turn around the world axis, so that blocks facing opposite ways along one line still spin the same way.
			poseStack.rotateDegrees(switch (part.up.getAxis()) {
				case X -> Axis.XP;
				case Y -> Axis.YP;
				case Z -> Axis.ZP;
			}, state.angle);
		}

		poseStack.translate(offset.getX(), offset.getY(), offset.getZ());
		poseStack.rotate(part.up.getRotation());
		poseStack.translate(-0.5F, -0.5F, -0.5F);
		collector.submitBlockModel(
			poseStack, Sheets.cutoutBlockItemSheet(), modelParts, BlockModelRenderState.EMPTY_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, 0
		);
		if (state.breakProgress != null) {
			collector.submitBreakingBlockModel(poseStack, modelParts, state.breakProgress.progress(), false);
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
		List<Part> parts = List.of();
		private float angle;
	}
}
