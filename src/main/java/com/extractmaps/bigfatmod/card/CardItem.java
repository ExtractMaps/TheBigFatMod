package com.extractmaps.bigfatmod.card;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An upgrade card. Its tooltip says what it does. */
public class CardItem extends Item {
	private final Card card;

	public CardItem(Card card, Item.Properties properties) {
		super(properties);
		this.card = card;
	}

	public Card card() {
		return this.card;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Component.translatable("item.bigfatmod.card." + this.card.getSerializedName()).withStyle(ChatFormatting.GRAY));
	}
}
