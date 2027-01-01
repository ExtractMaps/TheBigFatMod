package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.TankBlockEntity;
import com.extractmaps.bigfatmod.power.Fuel;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModMenus;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The blocks that make steam and have a screen. All their slots take fuel. */
public enum Station {
	FIREBOX(1),
	BOILER(0);

	private final int slots;

	Station(int slots) {
		this.slots = slots;
	}

	public int slots() {
		return this.slots;
	}

	/** Whether the item can go into the slots. */
	public boolean accepts(ItemStack stack) {
		return this == FIREBOX && Fuel.isFuel(stack);
	}

	/** What the block is doing, from the numbers of its {@link StationMenu}. */
	public Component statusText(int status, int extra) {
		if (this == BOILER && status == BoilerCasingBlockEntity.STATUS_BOILING) {
			return Component.translatable("gui.bigfatmod.boiler.making", TankBlockEntity.buckets(extra * 20 * FluidConstants.BUCKET / 1000));
		}

		return Component.translatable("gui.bigfatmod." + this.name().toLowerCase(Locale.ROOT) + "." + status);
	}

	public Block block() {
		return switch (this) {
			case FIREBOX -> ModBlocks.FIREBOX;
			case BOILER -> ModBlocks.BOILER_CASING;
		};
	}

	public MenuType<StationMenu> menu() {
		return switch (this) {
			case FIREBOX -> ModMenus.FIREBOX;
			case BOILER -> ModMenus.BOILER;
		};
	}
}
