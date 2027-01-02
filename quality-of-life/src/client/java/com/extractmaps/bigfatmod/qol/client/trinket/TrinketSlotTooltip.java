package com.extractmaps.bigfatmod.qol.client.trinket;

import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.mixin.client.SlotWrapperAccessor;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import com.extractmaps.bigfatmod.qol.trinket.TrinketItem;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Tells what an empty trinket slot is for, and which items go in it. */
public final class TrinketSlotTooltip {
	private TrinketSlotTooltip() {
	}

	@Nullable
	public static Tooltip of(Slot slot) {
		if (slot instanceof SlotWrapperAccessor wrapper) {
			slot = wrapper.bigfatmod$target();
		}
		return slot instanceof Trinkets.InventorySlot trinket && !slot.hasItem() ? create(trinket.place.kind) : null;
	}

	private static Tooltip create(TrinketSlot.Kind kind) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("slot.bigfatmod." + kind.key()));
		lines.add(Component.translatable("slot.bigfatmod." + kind.key() + ".description", Keys.BACKPACK.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
		for (Item item : BuiltInRegistries.ITEM) {
			ItemStack stack = new ItemStack(item);
			if (kind.fits(stack)) {
				lines.add(line(item, stack));
			}
		}
		// The tooltip takes its frame from an item, and an empty slot has none.
		ItemStack frame = new ItemStack(Items.STONE);
		frame.set(DataComponents.TOOLTIP_STYLE, ItemTier.COMMON.style());
		return Tooltip.createForItem(lines, frame);
	}

	private static Component line(Item item, ItemStack stack) {
		MutableComponent name = Component.empty().append(stack.getHoverName()).withColor(ItemTier.of(stack).color());
		if (item instanceof TrinketItem) {
			return Component.translatable("slot.bigfatmod.item", name, Component.translatable(item.getDescriptionId() + ".effect")).withStyle(ChatFormatting.GRAY);
		}
		if (item instanceof BackpackItem backpack) {
			return Component.translatable("slot.bigfatmod.item", name, Component.translatable("slot.bigfatmod.size", 9 * backpack.rows())).withStyle(ChatFormatting.GRAY);
		}
		return name;
	}
}
