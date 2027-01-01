package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemContainerContents.class)
abstract class ItemContainerContentsMixin {
	/** The preview shows all of the items, so the normal list of the first five is not needed. */
	@Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$hideList(CallbackInfo callback) {
		if (Setting.CONTAINER_PREVIEW.isOn()) {
			callback.cancel();
		}
	}
}
