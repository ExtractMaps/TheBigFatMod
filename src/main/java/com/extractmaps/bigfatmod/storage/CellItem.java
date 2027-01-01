package com.extractmaps.bigfatmod.storage;

import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.extractmaps.bigfatmod.card.Card;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Holds many items or fluids in little room. */
public class CellItem extends Item {
	private static final int ITEMS_IN_A_BYTE = 8;
	private static final int SHOWN_KINDS = 4;

	private final int kilobytes;
	private final boolean fluids;
	private final List<Supplier<Item>> parts;

	/** @param parts what an empty cell comes apart into, or nothing */
	public CellItem(int kilobytes, boolean fluids, List<Supplier<Item>> parts, Item.Properties properties) {
		super(properties);
		this.kilobytes = kilobytes;
		this.fluids = fluids;
		this.parts = parts;
	}

	public boolean isForFluids() {
		return this.fluids;
	}

	/** In items or droplets. A byte holds 8 items or one bucket. */
	public long capacity() {
		return this.kilobytes * 1024L * (this.fluids ? FluidConstants.BUCKET : ITEMS_IN_A_BYTE);
	}

	public static boolean isEmpty(ItemStack cell) {
		return cell.getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY).entries().isEmpty();
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (this.parts.isEmpty() || !player.isShiftKeyDown()) {
			return super.use(level, player, hand);
		} else if (!isEmpty(stack)) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("message.bigfatmod.cell_not_empty"));
			}

			return InteractionResult.FAIL;
		}

		if (!level.isClientSide()) {
			List<Card> cards = stack.getOrDefault(ModComponents.CARDS, List.of());
			for (Card card : cards) {
				player.getInventory().placeItemBackInInventory(new ItemStack(card.item()), Prediction.SERVER_ONLY);
			}

			stack.shrink(1);
			for (Supplier<Item> part : this.parts) {
				player.getInventory().placeItemBackInInventory(new ItemStack(part.get()), Prediction.SERVER_ONLY);
			}
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		List<CellContents.Entry> entries = stack.getOrDefault(ModComponents.CELL_CONTENTS, CellContents.EMPTY).entries();
		long unit = this.fluids ? FluidConstants.BUCKET : 1;
		long total = entries.stream().mapToLong(CellContents.Entry::amount).sum();
		String key = "item.bigfatmod.cell.";
		builder.accept(
			Component.translatable(key + (this.fluids ? "buckets" : "items"), Power.shortNumber(total / unit), Power.shortNumber(this.capacity() / unit)).withStyle(ChatFormatting.GRAY)
		);
		builder.accept(Component.translatable(key + "kinds", entries.size(), CellStock.MAX_KINDS).withStyle(ChatFormatting.GRAY));
		CellFilter filter = stack.getOrDefault(ModComponents.CELL_FILTER, CellFilter.NONE);
		if (!filter.keys().isEmpty()) {
			builder.accept(Component.translatable(key + (filter.except() ? "except" : "only"), filter.keys().size()).withStyle(ChatFormatting.BLUE));
		}

		entries.stream().sorted((a, b) -> Long.compare(b.amount(), a.amount())).limit(SHOWN_KINDS).forEach(
			entry -> builder.accept(Component.translatable(key + "entry", Power.shortNumber(entry.amount() / unit), Keys.name(entry.key())).withStyle(ChatFormatting.DARK_GRAY))
		);
	}
}
