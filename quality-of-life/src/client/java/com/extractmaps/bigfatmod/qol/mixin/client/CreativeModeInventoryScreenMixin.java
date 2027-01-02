package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.trinket.TrinketSlots;
import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game puts every slot it doesn't know on top of the hotbar, so ours are moved to their own places. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	@Shadow
	private static CreativeModeTab selectedTab;

	@ModifyArg(
		method = "*",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V"),
		index = 2
	)
	private int bigfatmod$x(Slot slot, int index, int x, int y) {
		return slot instanceof Trinkets.InventorySlot trinket ? trinket.place.creativeX : x;
	}

	@ModifyArg(
		method = "*",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V"),
		index = 3
	)
	private int bigfatmod$y(Slot slot, int index, int x, int y) {
		return slot instanceof Trinkets.InventorySlot trinket ? trinket.place.creativeY : y;
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void bigfatmod$trinketSlots(GuiGraphicsExtractor graphics, CallbackInfo callback) {
		if (selectedTab.getType() == CreativeModeTab.Type.INVENTORY) {
			AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor)this;
			TrinketSlots.draw(graphics, screen.bigfatmod$left(), screen.bigfatmod$top(), true);
		}
	}
}
