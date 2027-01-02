package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In the freecam, clicks would hit what the player looks at and not what the camera looks at, so they do nothing. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$noAttack(CallbackInfoReturnable<Boolean> callback) {
		if (Freecam.isOn()) {
			callback.setReturnValue(false);
		}
	}

	@Inject(method = {"startUseItem", "pickBlockOrEntity"}, at = @At("HEAD"), cancellable = true)
	private void bigfatmod$noUse(CallbackInfo callback) {
		if (Freecam.isOn()) {
			callback.cancel();
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$noMining(boolean down, CallbackInfo callback) {
		if (down && Freecam.isOn()) {
			callback.cancel();
		}
	}
}
