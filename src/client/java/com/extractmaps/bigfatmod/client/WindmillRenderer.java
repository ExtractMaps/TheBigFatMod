package com.extractmaps.bigfatmod.client;

import com.extractmaps.bigfatmod.tech.WindmillHubBlock;
import com.extractmaps.bigfatmod.tech.WindmillHubBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the hub together with all the sails that turn with it. */
class WindmillRenderer extends RotatingBlockRenderer<WindmillHubBlockEntity> {
	WindmillRenderer() {
		super(state -> List.of(new Part(RotatingModels.WINDMILL_HUB, axle(state))), true);
	}

	private static Direction axle(BlockState state) {
		return Direction.fromAxisAndDirection(state.getValue(WindmillHubBlock.AXIS), Direction.AxisDirection.POSITIVE);
	}

	@Override
	public State createRenderState() {
		return new WindmillState();
	}

	@Override
	public void extractRenderState(
		WindmillHubBlockEntity hub, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
	) {
		super.extractRenderState(hub, state, partialTicks, cameraPosition, breakProgress);
		((WindmillState)state).sails = hub.sails();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		Part turning = new Part(RotatingModels.WINDMILL_SAIL, state.parts.getFirst().up());
		for (BlockPos sail : ((WindmillState)state).sails) {
			submitPart(state, turning, sail, poseStack, collector);
		}
	}

	private static class WindmillState extends State {
		private List<BlockPos> sails = List.of();
	}
}
