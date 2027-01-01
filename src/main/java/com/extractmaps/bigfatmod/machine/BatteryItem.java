package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Tells how much power a battery holds. */
public class BatteryItem extends BlockItem {
	public BatteryItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		Device device = ((DeviceBlock)this.getBlock()).device();
		if (device != Device.CREATIVE_BATTERY) {
			builder.accept(Device.amountText(stack.getOrDefault(ModComponents.POWER, 0L), device.capacity()).copy().withStyle(ChatFormatting.GRAY));
		}
	}
}
