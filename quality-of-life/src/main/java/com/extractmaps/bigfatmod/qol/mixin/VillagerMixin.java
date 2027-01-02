package com.extractmaps.bigfatmod.qol.mixin;

import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Villager.class)
abstract class VillagerMixin {
	@ModifyArg(
		method = "startTrading",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;openTradingScreen(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;I)V"
		)
	)
	private Component bigfatmod$title(Component title) {
		return VillagerNames.title((Entity)(Object)this, title);
	}
}
