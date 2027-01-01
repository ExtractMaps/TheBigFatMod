package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.chat.SmoothChat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@Shadow
	private List<GuiMessage.Line> trimmedMessages;
	@Shadow
	private int chatScrollbarPos;

	@WrapOperation(
		method = "addMessage",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"
		)
	)
	private void bigfatmod$added(ChatComponent chat, GuiMessage message, Operation<Void> original) {
		GuiMessage.Line newest = this.trimmedMessages.isEmpty() ? null : this.trimmedMessages.getFirst();
		original.call(chat, message);
		int lines = newest == null ? this.trimmedMessages.size() : this.trimmedMessages.indexOf(newest);
		if (this.chatScrollbarPos == 0 && lines > 0) {
			SmoothChat.added(lines);
		}
	}

	@Inject(
		method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
		at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;", shift = At.Shift.AFTER)
	)
	private void bigfatmod$glide(
		GuiGraphicsExtractor graphics, Font font, int ticks, ChatComponent.DisplayMode mode, boolean changeCursor, CallbackInfo callback
	) {
		graphics.pose().translate(0, SmoothChat.offset());
	}
}
