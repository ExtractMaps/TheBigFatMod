package com.extractmaps.bigfatmod.world.client;

import com.extractmaps.bigfatmod.world.WorldBlocks;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.world.level.block.Block;

public class BigFatWorldClient implements ClientModInitializer {
	/** Keep in step with the item tints in tools/data.py. */
	private static final Map<Block, Integer> LEAF_COLORS = Map.ofEntries(
		Map.entry(WorldBlocks.WILLOW_LEAVES, 0xFF9DB858),
		Map.entry(WorldBlocks.WILLOW_STRANDS, 0xFF9DB858),
		Map.entry(WorldBlocks.RED_MAPLE_LEAVES, 0xFFD0432B),
		Map.entry(WorldBlocks.ORANGE_MAPLE_LEAVES, 0xFFEE8A2C),
		Map.entry(WorldBlocks.LARCH_LEAVES, 0xFFE3B23A),
		Map.entry(WorldBlocks.HOARFROST_LEAVES, 0xFFE4F1F7),
		Map.entry(WorldBlocks.PALM_LEAVES, 0xFF9BBF4A),
		Map.entry(WorldBlocks.RUBBERWOOD_LEAVES, 0xFF3F8038),
		Map.entry(WorldBlocks.JUNIPER_LEAVES, 0xFF8AA878),
		Map.entry(WorldBlocks.WISTERIA_LEAVES, 0xFFB48CE0),
		Map.entry(WorldBlocks.LUMEN_LEAVES, 0xFF5A78F0)
	);

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(Ambience::tick);
		LEAF_COLORS.forEach((block, color) -> BlockColorRegistry.register(List.of(BlockTintSources.constant(color)), block));
		BlockColorRegistry.register(
			List.of(BlockTintSources.foliage()),
			WorldBlocks.APPLE_LEAVES, WorldBlocks.PEAR_LEAVES, WorldBlocks.PLUM_LEAVES, WorldBlocks.HEDGE, WorldBlocks.FLOWERING_HEDGE
		);
		BlockColorRegistry.register(List.of(BlockTintSources.constant(-1), BlockTintSources.grass()), WorldBlocks.CLOVER);
	}
}
