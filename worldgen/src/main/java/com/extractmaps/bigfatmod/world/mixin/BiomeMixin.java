package com.extractmaps.bigfatmod.world.mixin;

import com.extractmaps.bigfatmod.world.block.HotSpringStoneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hot springs stay liquid in the snow. */
@Mixin(Biome.class)
abstract class BiomeMixin {
	@Inject(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", at = @At("RETURN"), cancellable = true)
	private void bigfatmod$keepHotSpringsWarm(LevelReader level, BlockPos pos, boolean checkNeighbors, CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValueZ() && HotSpringStoneBlock.warms(level, pos)) {
			info.setReturnValue(false);
		}
	}
}
