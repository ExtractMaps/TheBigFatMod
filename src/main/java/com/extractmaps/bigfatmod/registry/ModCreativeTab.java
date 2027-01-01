package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {
	private ModCreativeTab() {
	}

	public static void init() {
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			BigFatMod.id("technology"),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.bigfatmod.technology"))
				.icon(() -> new ItemStack(ModItems.FUEL_GENERATOR))
				.displayItems((parameters, output) -> ModItems.all().forEach(output::accept))
				.build()
		);
	}
}
