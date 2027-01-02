package com.extractmaps.bigfatmod.far;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Makes a pocket realm one size bigger. */
public class RealmExpansionItem extends Item {
	private final int size;

	public RealmExpansionItem(int size, Item.Properties properties) {
		super(properties);
		this.size = size;
	}

	/** How wide a realm is after that, or 0 if it is something else. */
	public static int sizeOf(ItemStack stack) {
		return stack.getItem() instanceof RealmExpansionItem item ? item.size : 0;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Component.translatable("item.bigfatmod.realm_expansion.size", this.size).withStyle(ChatFormatting.GRAY));
	}
}
