package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Hides a cable behind the look of another block. */
public class CoverPanelItem extends Item {
	public CoverPanelItem(Item.Properties properties) {
		super(properties);
	}

	public static ItemStack of(BlockState look, int count) {
		ItemStack stack = new ItemStack(ModItems.COVER_PANEL, count);
		stack.set(ModComponents.COVER, look);
		return stack;
	}

	/** What a cover made from this item looks like, or null if it can't be one. Only plain full blocks can. */
	public static @Nullable BlockState lookOf(ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem item) || item.getBlock() instanceof EntityBlock) {
			return null;
		}

		BlockState state = item.getBlock().defaultBlockState();
		return state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? state : null;
	}

	@Override
	public Component getName(ItemStack stack) {
		BlockState look = stack.get(ModComponents.COVER);
		return look == null ? super.getName(stack) : Component.translatable("item.bigfatmod.cover_panel.of", look.getBlock().getName());
	}
}
