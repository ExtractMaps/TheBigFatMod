package com.extractmaps.bigfatmod.qol.mixin;

import com.extractmaps.bigfatmod.qol.grave.Graves;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerMixin implements TrinketHolder {
	@Unique
	private TrinketContainer bigfatmod$trinkets;

	/** Made when it is first needed, because the inventory asks for it while the player is still being made. */
	@Override
	public TrinketContainer bigfatmod$trinkets() {
		if (this.bigfatmod$trinkets == null) {
			this.bigfatmod$trinkets = new TrinketContainer();
		}
		return this.bigfatmod$trinkets;
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void bigfatmod$save(ValueOutput output, CallbackInfo callback) {
		this.bigfatmod$trinkets().save(output);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void bigfatmod$load(ValueInput input, CallbackInfo callback) {
		this.bigfatmod$trinkets().load(input);
	}

	@Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V"))
	private void bigfatmod$grave(ServerLevel level, CallbackInfo callback) {
		if ((Object)this instanceof ServerPlayer player) {
			Graves.bury(player, level);
			for (ItemStack stack : this.bigfatmod$trinkets().removeAllItems()) {
				player.drop(stack, true, Prediction.SERVER_ONLY);
			}
		}
	}
}
