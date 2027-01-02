package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.map.WorldMapper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "sendBlockUpdated", at = @At("HEAD"))
	private void bigfatmod$changed(BlockPos pos, BlockState before, BlockState after, int flags, CallbackInfo callback) {
		WorldMapper.changed((ClientLevel)(Object)this, pos, before, after);
	}
}
