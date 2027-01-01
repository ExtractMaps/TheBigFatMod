package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.camera.Zoom;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$scrollZoom(long window, double x, double y, CallbackInfo callback) {
		if (y != 0 && Zoom.scroll(y)) {
			callback.cancel();
		}
	}

	/** Zoomed in, the same movement of the mouse would turn the view too far. */
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void bigfatmod$turn(LocalPlayer player, double x, double y, Operation<Void> original) {
		double zoom = Zoom.factor();
		if (Freecam.isOn()) {
			Freecam.turn(x / zoom, y / zoom);
		} else {
			original.call(player, x / zoom, y / zoom);
		}
	}
}
