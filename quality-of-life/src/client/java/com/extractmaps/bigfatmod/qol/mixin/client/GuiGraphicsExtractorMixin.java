package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.tooltip.TooltipEffects;
import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	@ModifyExpressionValue(
		method = {
			"setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
			"setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V"
		},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;")
	)
	private Object bigfatmod$style(Object own, @Local(argsOnly = true) ItemStack stack) {
		return Tooltips.style((Identifier)own, stack);
	}

	/** The corners of our frames stick out further than those of the normal one, so keep them on the screen. */
	@WrapOperation(
		method = "tooltip",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"
		)
	)
	private Vector2ic bigfatmod$keepOnScreen(
		ClientTooltipPositioner positioner, int screenWidth, int screenHeight, int x, int y, int width, int height, Operation<Vector2ic> original,
		@Local(argsOnly = true) @Nullable Identifier style
	) {
		Vector2ic position = original.call(positioner, screenWidth, screenHeight, x, y, width, height);
		if (positioner instanceof DefaultTooltipPositioner) {
			position = new Vector2i(TooltipEffects.besideCursor(position.x(), x, width, screenWidth, style), position.y());
		}
		return TooltipEffects.keepOnScreen(position, width, height, screenWidth, screenHeight, style);
	}

	@WrapOperation(
		method = "tooltip",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V"
		)
	)
	private void bigfatmod$effects(
		GuiGraphicsExtractor graphics, int x, int y, int width, int height, Identifier style, Operation<Void> original,
		@Local(argsOnly = true) Font font, @Local(argsOnly = true) List<ClientTooltipComponent> lines, @Local(argsOnly = true, ordinal = 2) int titleLines
	) {
		original.call(graphics, x, y, width, height, style);
		int titleHeight = 0;
		if (titleLines < lines.size()) {
			for (int i = 0; i < titleLines; i++) {
				titleHeight += lines.get(i).getHeight(font);
			}
		}
		TooltipEffects.draw(graphics, x, y, width, height, titleHeight, style);
	}
}
