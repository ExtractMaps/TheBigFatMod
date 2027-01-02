package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Holds a room. The room itself is saved with the world, and the cell only knows its number. */
public class SpaceCellItem extends Item {
	private final int size;

	public SpaceCellItem(int size, Item.Properties properties) {
		super(properties);
		this.size = size;
	}

	/** The longest side of a room that fits. */
	public int size() {
		return this.size;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, builder, flag);
		builder.accept(Component.translatable("item.bigfatmod.space_cell.size", this.size).withStyle(ChatFormatting.GRAY));
		SpaceRooms.Key key = stack.get(ModComponents.SPACE);
		if (key != null) {
			Vec3i room = key.size();
			builder.accept(Component.translatable("item.bigfatmod.space_cell.room", room.getX(), room.getY(), room.getZ()).withStyle(ChatFormatting.GRAY));
		}
	}
}
