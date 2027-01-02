package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The coloured line to the left of a message, which says where it comes from. */
@Mixin(targets = {
	"net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess",
	"net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess"
})
abstract class ChatLineMixin {
	@Inject(method = "handleTag", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$hide(int x0, int y0, int x1, int y1, float opacity, GuiMessageTag tag, CallbackInfo callback) {
		if (!Setting.CHAT_LINE.isOn()) {
			callback.cancel();
		}
	}
}
