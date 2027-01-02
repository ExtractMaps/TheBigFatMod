package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.chat.SmoothChat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The box for typing glides up when it opens. */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
	@Inject(method = "init", at = @At("HEAD"))
	private void bigfatmod$opened(CallbackInfo callback) {
		SmoothChat.opened((ChatScreen)(Object)this);
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void bigfatmod$glide(GuiGraphicsExtractor graphics, CallbackInfo callback) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(0, SmoothChat.boxOffset());
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void bigfatmod$glideEnd(GuiGraphicsExtractor graphics, CallbackInfo callback) {
		graphics.pose().popMatrix();
	}
}
