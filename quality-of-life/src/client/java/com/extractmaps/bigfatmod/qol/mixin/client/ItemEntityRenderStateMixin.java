package com.extractmaps.bigfatmod.qol.mixin.client;

import com.extractmaps.bigfatmod.qol.client.sparkle.TierSparkle;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements TierSparkle.State {
	@Unique
	@Nullable
	private ItemTier bigfatmod$sparkle;

	@Override
	public void bigfatmod$setSparkle(@Nullable ItemTier tier) {
		this.bigfatmod$sparkle = tier;
	}

	@Override
	@Nullable
	public ItemTier bigfatmod$sparkle() {
		return this.bigfatmod$sparkle;
	}
}
