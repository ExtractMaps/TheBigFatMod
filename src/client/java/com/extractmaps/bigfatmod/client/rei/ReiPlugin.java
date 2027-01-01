package com.extractmaps.bigfatmod.client.rei;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.MillstoneScreen;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import com.extractmaps.bigfatmod.tech.MillstoneBlockEntity;
import com.extractmaps.bigfatmod.tech.MillstoneMenu;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;

/** Adds our machines to Roughly Enough Items. Only that mod loads this class, so players do not need to have it. */
public class ReiPlugin implements REIClientPlugin {
	public static final CategoryIdentifier<MillingDisplay> MILLING = CategoryIdentifier.of(BigFatMod.id("milling"));

	@Override
	public void registerCategories(CategoryRegistry registry) {
		registry.add(new MillingCategory());
		registry.addWorkstations(MILLING, EntryStacks.of(ModBlocks.MILLSTONE));
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		Minecraft.getInstance().level.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipes.MILLING)
			.forEach(holder -> registry.add(new MillingDisplay(holder)));
	}

	@Override
	public void registerScreens(ScreenRegistry registry) {
		Rectangle arrow = new Rectangle(MillstoneScreen.ARROW_X, MillstoneScreen.ARROW_Y, MillstoneScreen.ARROW_WIDTH, MillstoneScreen.ARROW_HEIGHT);
		registry.registerContainerClickArea(arrow, MillstoneScreen.class, MILLING);
	}

	@Override
	public void registerTransferHandlers(TransferHandlerRegistry registry) {
		registry.register(
			SimpleTransferHandler.create(
				MillstoneMenu.class,
				MILLING,
				new SimpleTransferHandler.IntRange(MillstoneBlockEntity.INPUT, MillstoneBlockEntity.INPUT + 1)
			)
		);
	}
}
