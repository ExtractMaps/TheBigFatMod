package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.advancements.AdvancementsSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "net.minecraft.client.gui.screens.advancements.AdvancementTabType")
abstract class AdvancementTabTypeMixin {
	@ModifyConstant(method = "getX", constant = @Constant(intValue = 248))
	private int bigfatmod$right(int normal) {
		return AdvancementsSize.width() - 4;
	}

	@ModifyConstant(method = "getY", constant = @Constant(intValue = 136))
	private int bigfatmod$bottom(int normal) {
		return AdvancementsSize.height() - 4;
	}
}
