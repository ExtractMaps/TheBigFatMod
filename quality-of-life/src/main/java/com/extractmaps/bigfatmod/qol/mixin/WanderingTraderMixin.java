package com.extractmaps.bigfatmod.qol.mixin;

import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(WanderingTrader.class)
abstract class WanderingTraderMixin {
	@ModifyArg(
		method = "mobInteract",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/wanderingtrader/WanderingTrader;openTradingScreen(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;I)V"
		)
	)
	private Component bigfatmod$title(Component title) {
		return VillagerNames.title((Entity)(Object)this, title);
	}
}
