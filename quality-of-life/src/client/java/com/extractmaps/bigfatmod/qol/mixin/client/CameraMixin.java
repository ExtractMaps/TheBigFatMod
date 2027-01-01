package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.camera.Zoom;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private boolean detached;
	@Shadow
	private boolean isPanoramicMode;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float bigfatmod$zoom(float fov) {
		return this.isPanoramicMode ? fov : fov / Zoom.nextFrame();
	}

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void bigfatmod$freecam(float partialTicks, CallbackInfo callback) {
		if (Freecam.isOn()) {
			this.setRotation(Freecam.yRot(), Freecam.xRot());
			this.setPosition(Freecam.position(partialTicks));
			this.detached = true;
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void bigfatmod$steady(CameraRenderState state, DeltaTracker deltaTracker, CallbackInfo callback) {
		if (Freecam.isOn()) {
			state.entityRenderState.bob = 0;
			state.smartCull &= !Freecam.isInBlock();
		} else {
			state.entityRenderState.bob /= (float)Zoom.factor();
		}
	}
}
