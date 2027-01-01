package com.extractmaps.bigfatmod.world.client;

import com.extractmaps.bigfatmod.world.WorldBlocks;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.world.level.block.Block;

public class BigFatWorldClient implements ClientModInitializer {
	/** Keep in step with the item tints in tools/data.py. */
	private static final Map<Block, Integer> LEAF_COLORS = Map.of(
		WorldBlocks.WILLOW_LEAVES, 0xFF9DB858, WorldBlocks.WILLOW_STRANDS, 0xFF9DB858,
		WorldBlocks.RED_MAPLE_LEAVES, 0xFFD0432B, WorldBlocks.ORANGE_MAPLE_LEAVES, 0xFFEE8A2C, WorldBlocks.LARCH_LEAVES, 0xFFE3B23A,
		WorldBlocks.HOARFROST_LEAVES, 0xFFE4F1F7, WorldBlocks.PALM_LEAVES, 0xFF9BBF4A,
		WorldBlocks.RUBBERWOOD_LEAVES, 0xFF3F8038, WorldBlocks.JUNIPER_LEAVES, 0xFF8AA878
	);

	@Override
	public void onInitializeClient() {
		LEAF_COLORS.forEach((block, color) -> BlockColorRegistry.register(List.of(BlockTintSources.constant(color)), block));
		BlockColorRegistry.register(
			List.of(BlockTintSources.foliage()),
			WorldBlocks.APPLE_LEAVES, WorldBlocks.PEAR_LEAVES, WorldBlocks.PLUM_LEAVES, WorldBlocks.HEDGE, WorldBlocks.FLOWERING_HEDGE
		);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(-1), BlockTintSources.grass()), WorldBlocks.CLOVER);
	}
}
