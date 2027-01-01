package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.glow.TierGlow;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements TierGlow.State {
	@Unique
	@Nullable
	private ItemTier bigfatmod$glow;

	@Override
	public void bigfatmod$setGlow(@Nullable ItemTier tier) {
		this.bigfatmod$glow = tier;
	}

	@Override
	@Nullable
	public ItemTier bigfatmod$glow() {
		return this.bigfatmod$glow;
	}
}
