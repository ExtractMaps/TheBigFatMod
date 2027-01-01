package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModMenus;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The turning machines that work on items in their screen. */
public enum Machine {
	MILLSTONE(1, 8),
	PRESS(1, 12),
	MIXER(4, 16),
	SAW(1, 8);

	private final int inputs;
	private final int power;

	Machine(int inputs, int power) {
		this.inputs = inputs;
		this.power = power;
	}

	/** Number of input slots. They come first, and the output slot after them. */
	public int inputs() {
		return this.inputs;
	}

	public int output() {
		return this.inputs;
	}

	public int power() {
		return this.power;
	}

	public MachineRecipe.Kind recipes() {
		return switch (this) {
			case MILLSTONE -> ModRecipes.MILLING;
			case PRESS -> ModRecipes.PRESSING;
			case MIXER -> ModRecipes.MIXING;
			case SAW -> ModRecipes.SAWING;
		};
	}

	public Block block() {
		return switch (this) {
			case MILLSTONE -> ModBlocks.MILLSTONE;
			case PRESS -> ModBlocks.PRESS;
			case MIXER -> ModBlocks.MIXER;
			case SAW -> ModBlocks.SAW;
		};
	}

	public MenuType<ProcessingMenu> menu() {
		return switch (this) {
			case MILLSTONE -> ModMenus.MILLSTONE;
			case PRESS -> ModMenus.PRESS;
			case MIXER -> ModMenus.MIXER;
			case SAW -> ModMenus.SAW;
		};
	}

	BlockEntityType<? extends ProcessingBlockEntity> blockEntity() {
		return switch (this) {
			case MILLSTONE -> ModBlockEntities.MILLSTONE;
			case PRESS -> ModBlockEntities.PRESS;
			case MIXER -> ModBlockEntities.MIXER;
			case SAW -> ModBlockEntities.SAW;
		};
	}

	SoundEvent sound() {
		return switch (this) {
			case MILLSTONE -> SoundEvents.GRINDSTONE_USE;
			case PRESS -> SoundEvents.ANVIL_LAND;
			case MIXER -> SoundEvents.GENERIC_SWIM;
			case SAW -> SoundEvents.UI_STONECUTTER_TAKE_RESULT;
		};
	}
}
