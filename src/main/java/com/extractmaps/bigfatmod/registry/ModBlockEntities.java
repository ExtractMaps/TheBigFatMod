package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.extractmaps.bigfatmod.tech.MillstoneBlockEntity;
import com.extractmaps.bigfatmod.tech.ShaftBlockEntity;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static final BlockEntityType<ShaftBlockEntity> SHAFT = register("shaft", ShaftBlockEntity::new, ModBlocks.SHAFT);
	public static final BlockEntityType<HandCrankBlockEntity> HAND_CRANK = register("hand_crank", HandCrankBlockEntity::new, ModBlocks.HAND_CRANK);
	public static final BlockEntityType<MillstoneBlockEntity> MILLSTONE = register("millstone", MillstoneBlockEntity::new, ModBlocks.MILLSTONE);

	private ModBlockEntities() {
	}

	public static void init() {
	}

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, BigFatMod.id(name), new BlockEntityType<>(factory, Set.of(block)));
	}
}
