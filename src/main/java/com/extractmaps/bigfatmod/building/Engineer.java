package com.extractmaps.bigfatmod.building;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;

/** A villager who works at a cell workbench, and trades crystals and chips. The trades themselves are data. */
public final class Engineer {
	private static final int LEVELS = 5;
	public static final ResourceKey<VillagerProfession> KEY = ResourceKey.create(Registries.VILLAGER_PROFESSION, BigFatMod.id("engineer"));
	private static final ResourceKey<PoiType> WORKPLACE = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, BigFatMod.id("engineer"));

	private Engineer() {
	}

	public static void init() {
		PoiTypes.register(WORKPLACE, ImmutableSet.copyOf(ModBlocks.CELL_WORKBENCH.getStateDefinition().getPossibleStates()), 1, 1);
		Int2ObjectMap<ResourceKey<TradeSet>> trades = new Int2ObjectOpenHashMap<>();
		for (int level = 1; level <= LEVELS; level++) {
			trades.put(level, ResourceKey.create(Registries.TRADE_SET, BigFatMod.id("engineer/level_" + level)));
		}
		Registry.register(
			BuiltInRegistries.VILLAGER_PROFESSION,
			KEY,
			new VillagerProfession(
				Component.translatable("entity.bigfatmod.villager.engineer"),
				type -> type.is(WORKPLACE),
				type -> type.is(WORKPLACE),
				ImmutableSet.of(),
				ImmutableSet.of(),
				SoundEvents.VILLAGER_WORK_TOOLSMITH,
				trades
			)
		);
	}
}
