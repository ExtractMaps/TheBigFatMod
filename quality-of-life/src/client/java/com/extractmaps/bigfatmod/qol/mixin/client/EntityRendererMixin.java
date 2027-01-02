package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the name of a villager who is close. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
	@Unique
	private static final double bigfatmod$DISTANCE = 6;

	@Shadow
	private void setNameTagAttachment(T entity, S state, float partialTicks) {
	}

	@Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At("RETURN"))
	private void bigfatmod$villagerName(T entity, S state, float partialTicks, double distance, double belowDistance, CallbackInfo callback) {
		if (!Setting.VILLAGER_NAMES.isOn() || state.nameTag != null || state.distanceToCameraSq > bigfatmod$DISTANCE * bigfatmod$DISTANCE) {
			return;
		}
		String name = VillagerNames.of(entity);
		Minecraft client = Minecraft.getInstance();
		if (name != null && !entity.isInvisible() && client.player != null && client.player.hasLineOfSight(entity) && !client.gui.hud.isHidden()) {
			state.nameTag = Component.literal(name);
			this.setNameTagAttachment(entity, state, partialTicks);
		}
	}
}
