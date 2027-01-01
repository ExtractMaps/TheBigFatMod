package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.TankBlockEntity;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import java.util.Locale;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The blocks of the steam age that have a screen. Input slots come first, and the output slot after them. */
public enum Station {
	FIREBOX(1, false),
	BOILER(0, false),
	CRUCIBLE(2, false),
	CASTING_TABLE(0, true),
	STEAM_HAMMER(1, true);

	private final int inputs;
	private final boolean output;

	Station(int inputs, boolean output) {
		this.inputs = inputs;
		this.output = output;
	}

	public int inputs() {
		return this.inputs;
	}

	public boolean hasOutput() {
		return this.output;
	}

	public int slots() {
		return this.inputs + (this.output ? 1 : 0);
	}

	/** Whether the item can go into the input slots. Works on the server and on the player's side. */
	public boolean accepts(Level level, ItemStack stack) {
		return switch (this) {
			case FIREBOX -> stack.has(DataComponents.COOKING_FUEL);
			case CRUCIBLE -> MeltingRecipe.uses(level, stack);
			case STEAM_HAMMER -> ModRecipes.PRESSING.uses(level, stack);
			case BOILER, CASTING_TABLE -> false;
		};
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
			case CRUCIBLE -> ModBlocks.CRUCIBLE;
			case CASTING_TABLE -> ModBlocks.CASTING_TABLE;
			case STEAM_HAMMER -> ModBlocks.STEAM_HAMMER;
		};
	}

	public MenuType<StationMenu> menu() {
		return switch (this) {
			case FIREBOX -> ModMenus.FIREBOX;
			case BOILER -> ModMenus.BOILER;
			case CRUCIBLE -> ModMenus.CRUCIBLE;
			case CASTING_TABLE -> ModMenus.CASTING_TABLE;
			case STEAM_HAMMER -> ModMenus.STEAM_HAMMER;
		};
	}
}
