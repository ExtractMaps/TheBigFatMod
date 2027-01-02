package com.extractmaps.bigfatmod.tool;

import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.terminal.ChargedItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A tool that runs on power from a charger. */
public class PoweredItem extends Item implements ChargedItem {
	private final long capacity;
	protected final int cost;

	public PoweredItem(long capacity, int cost, Item.Properties properties) {
		super(properties);
		this.capacity = capacity;
		this.cost = cost;
	}

	@Override
	public long powerCapacity() {
		return this.capacity;
	}

	protected final boolean hasPower(Player player, ItemStack stack) {
		return player.isCreative() || ChargedItem.power(stack) >= this.cost;
	}

	/** Takes the power for one use, or says that there is not enough. */
	protected final boolean takePower(ServerPlayer player, ItemStack stack) {
		if (player.isCreative() || ChargedItem.use(stack, this.cost)) {
			return true;
		}
		player.sendOverlayMessage(Component.translatable("message.bigfatmod.tool.no_power"));
		return false;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return this.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Device.amountText(ChargedItem.power(stack), this.capacity).copy().withStyle(ChatFormatting.GRAY));
		builder.accept(Component.translatable(this.getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
	}
}
