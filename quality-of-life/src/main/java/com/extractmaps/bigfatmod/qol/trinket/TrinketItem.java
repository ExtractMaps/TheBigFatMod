package com.extractmaps.bigfatmod.qol.trinket;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Jewellery and belts, which make the player a little better at one thing while worn. */
public class TrinketItem extends Item {
	private final TrinketSlot.Kind kind;
	private final Holder<Attribute> attribute;
	private final double amount;
	private final Operation operation;

	public TrinketItem(TrinketSlot.Kind kind, Holder<Attribute> attribute, double amount, Operation operation, Properties properties) {
		super(properties);
		this.kind = kind;
		this.attribute = attribute;
		this.amount = amount;
		this.operation = operation;
	}

	public TrinketSlot.Kind kind() {
		return this.kind;
	}

	Holder<Attribute> attribute() {
		return this.attribute;
	}

	double amount() {
		return this.amount;
	}

	Operation operation() {
		return this.operation;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!Trinkets.wear(player, player.getItemInHand(hand))) {
			return InteractionResult.PASS;
		}
		player.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1, 1.2F);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(CommonComponents.EMPTY);
		lines.accept(Component.translatable("tooltip.bigfatmod.worn." + this.kind.key()).withStyle(ChatFormatting.GRAY));
		lines.accept(CommonComponents.space().append(Component.translatable(this.getDescriptionId() + ".effect").withStyle(ChatFormatting.BLUE)));
	}
}
