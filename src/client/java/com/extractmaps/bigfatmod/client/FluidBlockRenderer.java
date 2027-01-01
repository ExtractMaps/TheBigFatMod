package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.fluid.SyncedBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Function;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the fluid inside a block, as high as the block is full. */
class FluidBlockRenderer<T extends SyncedBlockEntity> implements BlockEntityRenderer<T, FluidBlockRenderer.State> {
	/** The room inside the block, in sixteenths. It is as deep as it is wide. */
	record Room(float side, float bottom, float top) {
	}

	private final Function<BlockState, Room> rooms;
	private final boolean glowing;

	FluidBlockRenderer(Function<BlockState, Room> rooms, boolean glowing) {
		this.rooms = rooms;
		this.glowing = glowing;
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
		state.fill = Math.min(1.0F, blockEntity.shownFill());
		if (state.fill > 0.0F) {
			state.room = this.rooms.apply(blockEntity.getBlockState());
			state.sprite = FluidSprites.sprite(blockEntity.shownFluid());
			state.color = FluidSprites.color(blockEntity.shownFluid());
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.fill <= 0.0F) {
			return;
		}

		float low = state.room.side / 16.0F;
		float high = 1.0F - low;
		float bottom = state.room.bottom / 16.0F;
		float top = bottom + (state.room.top - state.room.bottom) / 16.0F * state.fill;
		int light = this.glowing ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
		TextureAtlasSprite sprite = state.sprite;
		int color = state.color;
		collector.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(), (pose, buffer) -> {
			Quads quads = new Quads(pose, buffer, sprite, color, light);
			quads.add(0, 1, 0, low, top, low, low, top, high, high, top, high, high, top, low, 0.0F, 1.0F);
			quads.add(0, 0, -1, high, top, low, high, bottom, low, low, bottom, low, low, top, low, 1.0F - top, 1.0F - bottom);
			quads.add(0, 0, 1, low, top, high, low, bottom, high, high, bottom, high, high, top, high, 1.0F - top, 1.0F - bottom);
			quads.add(-1, 0, 0, low, top, low, low, bottom, low, low, bottom, high, low, top, high, 1.0F - top, 1.0F - bottom);
			quads.add(1, 0, 0, high, top, high, high, bottom, high, high, bottom, low, high, top, low, 1.0F - top, 1.0F - bottom);
		});
	}

	private record Quads(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light) {
		void add(
			float nx, float ny, float nz,
			float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
			float v0, float v1
		) {
			this.vertex(x0, y0, z0, 0.0F, v0, nx, ny, nz);
			this.vertex(x1, y1, z1, 0.0F, v1, nx, ny, nz);
			this.vertex(x2, y2, z2, 1.0F, v1, nx, ny, nz);
			this.vertex(x3, y3, z3, 1.0F, v0, nx, ny, nz);
		}

		private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
			this.buffer.addVertex(this.pose, x, y, z)
				.setColor(this.color)
				.setUv(this.sprite.getU(u), this.sprite.getV(Math.clamp(v, 0.0F, 1.0F)))
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(this.light)
				.setNormal(this.pose, nx, ny, nz);
		}
	}

	static class State extends BlockEntityRenderState {
		private float fill;
		private Room room;
		private TextureAtlasSprite sprite;
		private int color;
	}
}
