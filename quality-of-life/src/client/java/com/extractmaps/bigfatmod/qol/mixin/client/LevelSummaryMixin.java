package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelSummary.class)
abstract class LevelSummaryMixin {
	@ModifyReturnValue(method = "canDelete", at = @At("RETURN"))
	private boolean bigfatmod$protectFavourite(boolean canDelete) {
		return canDelete && !FavouriteWorlds.isFavourite(((LevelSummary)(Object)this).getLevelId());
	}
}
