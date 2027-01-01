package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.trinket.TrinketSlots;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void bigfatmod$trinketSlots(GuiGraphicsExtractor graphics, CallbackInfo callback) {
		AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor)this;
		TrinketSlots.draw(graphics, screen.bigfatmod$left(), screen.bigfatmod$top(), false);
	}
}
