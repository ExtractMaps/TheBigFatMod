package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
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
import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.network.NetworkBlock;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;

/** What a mainframe makes, on the front of its monitor. */
public class MonitorRenderer implements BlockEntityRenderer<MainframeBlockEntity, MonitorRenderer.State> {
	private static final float TEXT_SIZE = 1.0F / 80.0F;

	private final ItemModelResolver items;
	private final Font font;

	public MonitorRenderer(BlockEntityRendererProvider.Context context) {
		this.items = context.itemModelResolver();
		this.font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(
		MainframeBlockEntity mainframe, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		BlockEntityRenderer.super.extractRenderState(mainframe, state, partialTicks, cameraPosition, breakProgress);
		state.facing = mainframe.getBlockState().getValue(NetworkBlock.FACING);
		state.item = null;
		Entry goal = mainframe.shownGoal();
		if (goal != null && mainframe.getBlockState().getValue(NetworkDevice.ONLINE)) {
			state.item = new ItemStackRenderState();
			this.items.updateForTopItem(state.item, Ghosts.show(goal).copyWithCount(1), ItemDisplayContext.GUI, mainframe.getLevel(), null, 0);
			state.text = mainframe.shownPercent() + "%";
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.item == null) {
			return;
		}

		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		poseStack.rotateDegrees(Axis.YP, -state.facing.toYRot());
		poseStack.translate(0.0F, 0.0F, 0.5F);
		poseStack.pushPose();
		poseStack.translate(0.0F, 0.09F, 0.01F);
		poseStack.scale(0.38F, 0.38F, 0.01F);
		state.item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
		poseStack.translate(0.0F, -0.15F, 0.005F);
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
