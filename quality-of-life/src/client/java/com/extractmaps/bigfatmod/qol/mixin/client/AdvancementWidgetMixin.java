package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.advancements.AdvancementsSize;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AdvancementWidget.class)
abstract class AdvancementWidgetMixin {
	@ModifyConstant(method = "extractHover", constant = @Constant(intValue = 113))
	private int bigfatmod$insideHeight(int normal) {
		return AdvancementsSize.insideHeight();
	}
}
