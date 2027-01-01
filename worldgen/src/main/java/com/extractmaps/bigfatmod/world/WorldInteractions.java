package com.extractmaps.bigfatmod.world;

import com.extractmaps.bigfatmod.world.block.HotSpringStoneBlock;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

final class WorldInteractions {
	private static final Map<Block, Block> STRIPPED = new HashMap<>();

	private WorldInteractions() {
	}

	static void init() {
		for (WoodSet set : WorldBlocks.WOODS) {
			STRIPPED.put(set.log, set.strippedLog);
			STRIPPED.put(set.wood, set.strippedWood);
		}

		// The game keeps its own list of strippable logs in one data file, which mods would overwrite for each other. So ours is separate.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			var stack = player.getItemInHand(hand);
			BlockState state = level.getBlockState(hit.getBlockPos());
			Block stripped = STRIPPED.get(state.getBlock());
			if (stripped == null || player.isSpectator() || !stack.is(ItemTags.AXES)) {
				return InteractionResult.PASS;
			}

			level.playSound(player, hit.getBlockPos(), SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
			if (!level.isClientSide()) {
				level.setBlock(hit.getBlockPos(), stripped.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), 11);
				stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
			}

			return InteractionResult.SUCCESS;
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 0) {
				server.getPlayerList().getPlayers().forEach(HotSpringStoneBlock::soak);
			}
		});

		FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
		for (WoodSet set : WorldBlocks.WOODS) {
			for (Block block : new Block[] {set.log, set.wood, set.strippedLog, set.strippedWood}) {
				fire.add(block, 5, 5);
			}
			for (Block block : new Block[] {set.planks, set.stairs, set.slab, set.fence, set.fenceGate}) {
				fire.add(block, 5, 20);
			}
		}
		for (Block block : new Block[] {
			WorldBlocks.WILLOW_LEAVES, WorldBlocks.RED_MAPLE_LEAVES, WorldBlocks.ORANGE_MAPLE_LEAVES, WorldBlocks.LARCH_LEAVES,
			WorldBlocks.APPLE_LEAVES, WorldBlocks.PEAR_LEAVES, WorldBlocks.PLUM_LEAVES, WorldBlocks.PALM_LEAVES, WorldBlocks.RUBBERWOOD_LEAVES, WorldBlocks.JUNIPER_LEAVES,
			WorldBlocks.HOARFROST_LEAVES, WorldBlocks.HEDGE, WorldBlocks.FLOWERING_HEDGE,
			WorldBlocks.THATCH, WorldBlocks.THATCH_STAIRS, WorldBlocks.THATCH_SLAB
		}) {
			fire.add(block, 30, 60);
		}
		for (Block block : new Block[] {WorldBlocks.WILLOW_STRANDS, WorldBlocks.BLUEBELLS, WorldBlocks.CLOVER, WorldBlocks.THATCH_GRASS, WorldBlocks.HEATHER, WorldBlocks.GIANT_FERN}) {
			fire.add(block, 60, 100);
		}
	}
}
