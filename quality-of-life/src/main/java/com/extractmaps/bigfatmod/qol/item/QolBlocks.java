package com.extractmaps.bigfatmod.qol.item;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.grave.GraveBlockEntity;
import com.extractmaps.bigfatmod.qol.grave.GravestoneBlock;
import com.extractmaps.bigfatmod.qol.waystone.WaystoneBlock;
import com.extractmaps.bigfatmod.qol.waystone.WaystoneBlockEntity;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class QolBlocks {
	/** Nothing but its owner may open a grave, so explosions can't either. */
	public static final Block GRAVESTONE = register(
		"gravestone",
		GravestoneBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 3600000).lightLevel(state -> state.getValue(GravestoneBlock.FILLED) ? 6 : 0).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
	);
	public static final Block WAYSTONE = register(
		"waystone",
		WaystoneBlock::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3, 1200).requiresCorrectToolForDrops().lightLevel(state -> 9).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
	);

	public static final BlockEntityType<GraveBlockEntity> GRAVE_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, QualityOfLife.id("gravestone"), new BlockEntityType<>(GraveBlockEntity::new, Set.of(GRAVESTONE))
	);
	public static final BlockEntityType<WaystoneBlockEntity> WAYSTONE_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, QualityOfLife.id("waystone"), new BlockEntityType<>(WaystoneBlockEntity::new, Set.of(WAYSTONE))
	);

	private QolBlocks() {
	}

	public static void init() {
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, QualityOfLife.id(name)), factory, properties);
	}
}
