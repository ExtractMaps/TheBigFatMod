package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.advancements.AdvancementsSize;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AdvancementsScreen.class)
abstract class AdvancementsScreenMixin {
	@ModifyConstant(method = {"repositionElements", "mouseClicked"}, constant = @Constant(intValue = 252))
	private int bigfatmod$width(int normal) {
		return AdvancementsSize.width();
	}

	@ModifyConstant(method = {"repositionElements", "mouseClicked"}, constant = @Constant(intValue = 140))
	private int bigfatmod$height(int normal) {
		return AdvancementsSize.height();
	}

	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 234))
	private int bigfatmod$insideWidth(int normal) {
		return AdvancementsSize.insideWidth();
	}

	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 113))
	private int bigfatmod$insideHeight(int normal) {
		return AdvancementsSize.insideHeight();
	}

	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 117))
	private int bigfatmod$middleX(int normal) {
		return AdvancementsSize.insideWidth() / 2;
	}

	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 56))
	private int bigfatmod$middleY(int normal) {
		return AdvancementsSize.insideHeight() / 2;
	}

	@WrapOperation(
		method = "extractWindow",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
		)
	)
	private void bigfatmod$window(
		GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth,
		int textureHeight, Operation<Void> original
	) {
		AdvancementsSize.drawWindow(graphics, texture, x, y);
	}
}
