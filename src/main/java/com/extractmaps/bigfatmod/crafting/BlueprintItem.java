package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.logistics.Ghosts;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.Keys;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Blank until a blueprint terminal writes a recipe on it. */
public class BlueprintItem extends Item {
	public BlueprintItem(Item.Properties properties) {
		super(properties);
	}

	public static @Nullable Blueprint read(ItemStack stack) {
		return stack.get(ModComponents.BLUEPRINT);
	}

	/** Sneaking wipes it clean. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown() || read(stack) == null) {
			return super.use(level, player, hand);
		}

		stack.remove(ModComponents.BLUEPRINT);
		return InteractionResult.SUCCESS;
	}

	@Override
	public Component getName(ItemStack stack) {
		Blueprint blueprint = read(stack);
		return blueprint == null ? super.getName(stack) : Component.translatable("item.bigfatmod.blueprint.of", Keys.name(blueprint.main().key()));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		Blueprint blueprint = read(stack);
		if (blueprint == null) {
			builder.accept(Component.translatable("item.bigfatmod.blueprint.blank").withStyle(ChatFormatting.GRAY));
			return;
		}

		builder.accept(Component.translatable("gui.bigfatmod.blueprint." + blueprint.kind().getSerializedName()).withStyle(ChatFormatting.BLUE));
		blueprint.gives().forEach((key, amount) -> builder.accept(line(key, amount).withStyle(ChatFormatting.GRAY)));
		builder.accept(Component.translatable("item.bigfatmod.blueprint.needs").withStyle(ChatFormatting.DARK_GRAY));
		blueprint.needs().forEach((key, amount) -> builder.accept(line(key, amount).withStyle(ChatFormatting.DARK_GRAY)));
	}

	private static net.minecraft.network.chat.MutableComponent line(TransferVariant<?> key, long amount) {
		return Component.translatable("item.bigfatmod.cell.entry", Ghosts.units(new CellContents.Entry(key, amount)), Keys.name(key));
	}
}
