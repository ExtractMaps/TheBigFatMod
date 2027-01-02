package com.extractmaps.bigfatmod.qol.client.look;

import com.extractmaps.bigfatmod.qol.client.hud.Small;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Which tool a block needs so that it drops something. */
final class NeededTool {
	/** @param tools of wood, stone, iron and diamond */
	private record Kind(TagKey<Block> blocks, List<Item> tools) {
	}

	private static final List<Kind> KINDS = List.of(
		new Kind(BlockTags.MINEABLE_WITH_PICKAXE, List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE)),
		new Kind(BlockTags.MINEABLE_WITH_SHOVEL, List.of(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL)),
		new Kind(BlockTags.MINEABLE_WITH_AXE, List.of(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE)),
		new Kind(BlockTags.MINEABLE_WITH_HOE, List.of(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Items.DIAMOND_HOE))
	);

	private NeededTool() {
	}

	/** Null if it also drops without a tool, or never. */
	@Nullable
	static Component of(Player player, BlockState state) {
		if (!state.requiresCorrectToolForDrops() || player.hasInfiniteMaterials()) {
			return null;
		}
		for (Kind kind : KINDS) {
			if (state.is(kind.blocks)) {
				int level = state.is(BlockTags.NEEDS_DIAMOND_TOOL) ? 3 : state.is(BlockTags.NEEDS_IRON_TOOL) ? 2 : state.is(BlockTags.NEEDS_STONE_TOOL) ? 1 : 0;
				boolean held = player.hasCorrectToolForDrops(state);
				Component tool = Component.translatable("look.bigfatmod.tool", new ItemStack(kind.tools.get(level)).getHoverName());
				return Component.literal(held ? "\u2714 " : "\u2718 ").append(tool).withColor((held ? Small.GREEN : Small.RED) & 0xFFFFFF);
			}
		}
		return null;
	}
}
