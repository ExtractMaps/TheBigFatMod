package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.trinket.TrinketSlotTooltip;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Empty slots have no tooltip in the normal game. Ours do, also for the narrator. */
@Mixin(SlotWidget.class)
abstract class SlotWidgetMixin {
	@Shadow
	@Final
	private Slot slot;

	@ModifyExpressionValue(
		method = {"updateTooltip", "updateTooltipNarration"},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget$TooltipProvider;forSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/client/gui/components/Tooltip;"
		)
	)
	@Nullable
	private Tooltip bigfatmod$emptyTrinketSlot(@Nullable Tooltip tooltip) {
		return tooltip == null ? TrinketSlotTooltip.of(this.slot) : tooltip;
	}
}
