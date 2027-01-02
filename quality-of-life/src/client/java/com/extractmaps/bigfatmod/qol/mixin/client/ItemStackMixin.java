package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.preview.ContainerPreview;
import com.extractmaps.bigfatmod.qol.client.tooltip.DurabilityBar;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
	@ModifyReturnValue(method = "getTooltipImage", at = @At("RETURN"))
	private Optional<TooltipComponent> bigfatmod$preview(Optional<TooltipComponent> own) {
		if (own.isPresent()) {
			return own;
		}
		ItemStack stack = (ItemStack)(Object)this;
		TooltipComponent preview = ContainerPreview.of(stack);
		return Optional.ofNullable(preview != null ? preview : DurabilityBar.of(stack));
	}
}
