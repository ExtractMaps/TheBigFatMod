package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.Setting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.FallingParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaves lie on the ground for a while before they go, and rain and storms blow them sideways. */
@Mixin(FallingParticle.class)
abstract class FallingParticleMixin extends SingleQuadParticle {
	@Unique
	private static final int bigfatmod$LIES = 60;
	@Unique
	private static final int bigfatmod$SHRINKS = 20;
	@Unique
	private int bigfatmod$lying;
	@Unique
	private float bigfatmod$size;

	private FallingParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
		super(level, x, y, z, sprite);
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$lie(CallbackInfo callback) {
		if (this.bigfatmod$lying > 0) {
			this.xo = this.x;
			this.yo = this.y;
			this.zo = this.z;
			this.oRoll = this.roll;
			this.bigfatmod$lying--;
			this.quadSize = this.bigfatmod$size * Math.min(1, (float)this.bigfatmod$lying / bigfatmod$SHRINKS);
			if (this.bigfatmod$lying == 0) {
				super.remove();
			}
			callback.cancel();
		} else if (this.bigfatmod$isLeaf() && !this.onGround) {
			float wind = this.level.getRainLevel(1) * 0.0012F + this.level.getThunderLevel(1) * 0.0028F;
			this.xd += wind;
			this.zd += wind * 0.4F;
		}
	}

	@Unique
	private boolean bigfatmod$isLeaf() {
		return Setting.FALLING_LEAVES.isOn() && (Object)this instanceof FallingLeavesParticle;
	}

	@Override
	public void remove() {
		if (this.bigfatmod$lying == 0 && this.onGround && this.bigfatmod$isLeaf()) {
			this.bigfatmod$lying = bigfatmod$LIES + this.random.nextInt(bigfatmod$LIES);
			this.bigfatmod$size = this.quadSize;
			return;
		}
		super.remove();
	}
}
