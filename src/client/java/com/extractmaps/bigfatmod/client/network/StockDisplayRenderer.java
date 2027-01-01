package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.PanelBlock;
import com.extractmaps.bigfatmod.network.StockDisplayBlockEntity;
import com.extractmaps.bigfatmod.power.Power;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The item and its amount on the front of a stock display. */
public class StockDisplayRenderer implements BlockEntityRenderer<StockDisplayBlockEntity, StockDisplayRenderer.State> {
	private static final float TEXT_SIZE = 1.0F / 64.0F;

	private final ItemModelResolver items;
	private final Font font;

	public StockDisplayRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
		this.font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		StockDisplayBlockEntity display, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		BlockEntityRenderer.super.extractRenderState(display, state, partialTicks, cameraPosition, breakProgress);
		state.facing = display.getBlockState().getValue(PanelBlock.FACING);
		state.item = null;
		if (!display.item().isBlank()) {
			state.item = new ItemStackRenderState();
			this.items.updateForTopItem(state.item, display.item().toStack(), ItemDisplayContext.GUI, display.getLevel(), null, 0);
			state.text = display.getBlockState().getValue(NetworkDevice.ONLINE) ? Power.shortNumber(display.amount()) : "-";
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.item == null) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		if (state.facing.getAxis().isVertical()) {
			poseStack.rotateDegrees(Axis.XP, state.facing == Direction.UP ? -90.0F : 90.0F);
		} else {
			poseStack.rotateDegrees(Axis.YP, -state.facing.toYRot());
		}

		// The panel is 3 sixteenths deep, and its front looks along the z axis now.
		poseStack.translate(0.0F, 0.0F, -0.5F + 3.0F / 16.0F);
		poseStack.pushPose();
		poseStack.translate(0.0F, 0.11F, 0.01F);
		// Flat, so that blocks look as they do in the inventory.
		poseStack.scale(0.42F, 0.42F, 0.01F);
		state.item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
		poseStack.translate(0.0F, -0.17F, 0.005F);
		poseStack.scale(TEXT_SIZE, -TEXT_SIZE, TEXT_SIZE);
		Component text = Component.literal(state.text);
		collector.submitText(poseStack, -this.font.width(text) / 2.0F, 0.0F, text.getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
		poseStack.popPose();
	}

	public static class State extends BlockEntityRenderState {
		private Direction facing = Direction.NORTH;
		private @Nullable ItemStackRenderState item;
		private String text = "";
	}
}
