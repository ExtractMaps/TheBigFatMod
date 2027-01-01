package com.extractmaps.bigfatmod.crystal;

import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Made in pairs that belong together. */
public class LinkedSingularityItem extends Item {
	private static final int CODE_LENGTH = 1 << 20;

	public LinkedSingularityItem(Item.Properties properties) {
		super(properties);
	}

	/** Shows a short code, so that players can tell their pairs apart. */
	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		Long link = stack.get(ModComponents.LINK);
		Component text = link == null
			? Component.translatable("item.bigfatmod.linked_singularity.alone")
			: Component.translatable("item.bigfatmod.linked_singularity.pair", String.format(Locale.ROOT, "%05X", Math.floorMod(link, CODE_LENGTH)));
		builder.accept(text.copy().withStyle(ChatFormatting.GRAY));
	}
}
