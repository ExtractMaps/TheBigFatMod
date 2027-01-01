package com.extractmaps.bigfatmod.world.client;

import com.extractmaps.bigfatmod.world.WorldBlocks;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;

public class BigFatWorldClient implements ClientModInitializer {
	/** Keep in step with the item tint in tools/data.py. */
	private static final int WILLOW = 0xFF9DB858;

	@Override
	public void onInitializeClient() {
		BlockColorRegistry.register(List.of(BlockTintSources.constant(WILLOW)), WorldBlocks.WILLOW_LEAVES, WorldBlocks.WILLOW_STRANDS);
		BlockColorRegistry.register(
			List.of(BlockTintSources.foliage()),
			WorldBlocks.APPLE_LEAVES, WorldBlocks.PEAR_LEAVES, WorldBlocks.PLUM_LEAVES, WorldBlocks.HEDGE, WorldBlocks.FLOWERING_HEDGE
		);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(-1), BlockTintSources.grass()), WorldBlocks.CLOVER);
	}
}
