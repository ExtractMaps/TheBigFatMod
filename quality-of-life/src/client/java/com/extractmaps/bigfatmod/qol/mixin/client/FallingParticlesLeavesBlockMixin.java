package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Amount;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.FallingParticlesLeavesBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game drops only a few leaves from most trees. Trees that already drop many, such as the cherry, stay as they are. */
@Mixin(FallingParticlesLeavesBlock.class)
abstract class FallingParticlesLeavesBlockMixin {
	@ModifyExpressionValue(
		method = "makeFallingLeavesParticles",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/FallingParticlesLeavesBlock;leafParticleChance:F", opcode = Opcodes.GETFIELD)
	)
	private float bigfatmod$moreLeaves(float chance) {
		if (!Setting.FALLING_LEAVES.isOn()) {
			return chance;
		}
		float more = chance > 0 && chance < 0.06F ? Math.min(chance * 6, 0.06F) : chance;
		return more * (float)Amount.LEAVES_AMOUNT.value() / 100;
	}
}
