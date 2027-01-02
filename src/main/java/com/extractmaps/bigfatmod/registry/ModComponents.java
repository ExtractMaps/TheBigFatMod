package com.extractmaps.bigfatmod.registry;

import com.extractmaps.bigfatmod.tool.SprayerItem;
import com.extractmaps.bigfatmod.far.SpaceRooms;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.GlobalPos;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.SettingsCardItem;
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.CellFilter;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.serialization.Codec;

public final class ModComponents {
	/** The NV in a battery that was picked up. */
	public static final DataComponentType<Long> POWER = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("power"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);

	/** Two linked singularities with the same number belong together. */
	public static final DataComponentType<Long> LINK = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("link"),
		DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build()
	);

	/** Chunks that a meteor compass no longer points to. */
	public static final DataComponentType<List<Long>> SKIPPED = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("skipped_chunks"),
		DataComponentType.<List<Long>>builder().persistent(Codec.LONG.listOf()).networkSynchronized(ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list())).build()
	);

	public static final DataComponentType<CellContents> CELL_CONTENTS = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("cell_contents"),
		DataComponentType.<CellContents>builder().persistent(CellContents.CODEC).networkSynchronized(CellContents.STREAM_CODEC).build()
	);

	public static final DataComponentType<CellFilter> CELL_FILTER = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("cell_filter"),
		DataComponentType.<CellFilter>builder().persistent(CellFilter.CODEC).networkSynchronized(CellFilter.STREAM_CODEC).build()
	);

	/** The block that a cover panel looks like. */
	public static final DataComponentType<BlockState> COVER = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("cover"),
		DataComponentType.<BlockState>builder().persistent(BlockState.CODEC).networkSynchronized(Block.BLOCK_STATE_REGISTRY_STREAM_CODEC).build()
	);

	/** The upgrade cards in a cell. */
	public static final DataComponentType<List<Card>> CARDS = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("cards"),
		DataComponentType.<List<Card>>builder().persistent(Card.CODEC.listOf()).networkSynchronized(Card.STREAM_CODEC.apply(ByteBufCodecs.list())).build()
	);
	/** What to craft, on a blueprint that is not blank. */
	public static final DataComponentType<Blueprint> BLUEPRINT = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("blueprint"),
		DataComponentType.<Blueprint>builder().persistent(Blueprint.CODEC).networkSynchronized(Blueprint.STREAM_CODEC).build()
	);
	/** The settings on a settings card. */
	public static final DataComponentType<SettingsCardItem.Settings> SETTINGS = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("settings"),
		DataComponentType.<SettingsCardItem.Settings>builder().persistent(SettingsCardItem.Settings.CODEC).networkSynchronized(SettingsCardItem.Settings.STREAM_CODEC).build()
	);

	/** The beacon that a wireless terminal is linked to. */
	public static final DataComponentType<GlobalPos> PLACE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("place"),
		DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build()
	);
	/** The room in a space cell. */
	public static final DataComponentType<SpaceRooms.Key> SPACE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("space"),
		DataComponentType.<SpaceRooms.Key>builder().persistent(SpaceRooms.Key.CODEC).networkSynchronized(SpaceRooms.Key.STREAM_CODEC).build()
	);
	/** Whose pocket realm a quantum ring goes to. */
	public static final DataComponentType<UUID> REALM = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("realm"),
		DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build()
	);

	/** What is in a colour sprayer. */
	public static final DataComponentType<SprayerItem.Paint> PAINT = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("paint"),
		DataComponentType.<SprayerItem.Paint>builder().persistent(SprayerItem.Paint.CODEC).networkSynchronized(SprayerItem.Paint.STREAM_CODEC).build()
	);
	/** Whether a heat and cold tool freezes things. */
	public static final DataComponentType<Boolean> COLD = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		BigFatMod.id("cold"),
		DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build()
	);

	private ModComponents() {
	}

	public static void init() {
	}
}
