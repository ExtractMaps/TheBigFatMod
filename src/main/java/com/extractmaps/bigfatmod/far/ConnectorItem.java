package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** Crafted two at a time. The two get a number in common as soon as a player has them. */
public class ConnectorItem extends BlockItem {
	private static final int CODE_LENGTH = 1 << 20;

	public ConnectorItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (!stack.has(ModComponents.LINK)) {
			stack.set(ModComponents.LINK, level.getRandom().nextLong() | 1);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		Long link = stack.get(ModComponents.LINK);
		if (link != null) {
			builder.accept(
				Component.translatable("item.bigfatmod.linked_singularity.pair", String.format(Locale.ROOT, "%05X", Math.floorMod(link, CODE_LENGTH))).withStyle(ChatFormatting.GRAY)
			);
		}
	}
}
