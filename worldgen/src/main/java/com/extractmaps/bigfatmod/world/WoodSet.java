package com.extractmaps.bigfatmod.world;

import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** All blocks made from one kind of wood, except its leaves and saplings. */
public final class WoodSet {
	public final String name;
	public final Block log;
	public final Block wood;
	public final Block strippedLog;
	public final Block strippedWood;
	public final Block planks;
	public final Block stairs;
	public final Block slab;
	public final Block fence;
	public final Block fenceGate;
	public final Block door;
	public final Block trapdoor;
	public final Block pressurePlate;
	public final Block button;
	public final Block shelf;
	public final Block sign;
	public final Block wallSign;
	public final Block hangingSign;
	public final Block wallHangingSign;
	private final MapColor color;

	WoodSet(String name, MapColor color, MapColor bark) {
		this.name = name;
		this.color = color;
		WoodType type = new WoodTypeBuilder().build(BigFatWorld.id(name), BlockSetType.DEFAULT_WOOD);
		log = WorldBlocks.register(name + "_log", RotatedPillarBlock::new, Blocks.logProperties(color, bark, BlockSoundSets.WOOD));
		wood = WorldBlocks.register(name + "_wood", RotatedPillarBlock::new, properties().mapColor(bark).strength(2.0F));
		strippedLog = WorldBlocks.register("stripped_" + name + "_log", RotatedPillarBlock::new, Blocks.logProperties(color, color, BlockSoundSets.WOOD));
		strippedWood = WorldBlocks.register("stripped_" + name + "_wood", RotatedPillarBlock::new, properties().strength(2.0F));
		planks = WorldBlocks.register(name + "_planks", Block::new, properties());
		stairs = WorldBlocks.register(name + "_stairs", p -> new StairBlock(planks.defaultBlockState(), p), properties());
		slab = WorldBlocks.register(name + "_slab", SlabBlock::new, properties());
		fence = WorldBlocks.register(name + "_fence", FenceBlock::new, properties());
		fenceGate = WorldBlocks.register(name + "_fence_gate", p -> new FenceGateBlock(type, p), properties().forceSolidOn());
		door = WorldBlocks.register(
			name + "_door", p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p), properties().strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED)
		);
		trapdoor = WorldBlocks.register(
			name + "_trapdoor", p -> new TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p),
			properties().strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, entity) -> false)
		);
		pressurePlate = WorldBlocks.register(
			name + "_pressure_plate", p -> new PressurePlateBlock(BlockSetType.DEFAULT_WOOD, p),
			properties().forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED)
		);
		button = WorldBlocks.register(name + "_button", p -> new ButtonBlock(BlockSetType.DEFAULT_WOOD, 30, p), Blocks.buttonProperties());
		shelf = WorldBlocks.register(name + "_shelf", ShelfBlock::new, properties().sound(BlockSoundSets.SHELF));
		sign = WorldBlocks.register(name + "_sign", p -> new StandingSignBlock(type, p), properties().forceSolidOn().noCollision().strength(1.0F));
		wallSign = WorldBlocks.register(name + "_wall_sign", p -> new WallSignBlock(type, p), onWall(sign));
		hangingSign = WorldBlocks.register(name + "_hanging_sign", p -> new CeilingHangingSignBlock(type, p), properties().forceSolidOn().noCollision().strength(1.0F));
		wallHangingSign = WorldBlocks.register(name + "_wall_hanging_sign", p -> new WallHangingSignBlock(type, p), onWall(hangingSign));
	}

	void addBlockEntities() {
		BlockEntityTypes.SIGN.addValidBlock(sign);
		BlockEntityTypes.SIGN.addValidBlock(wallSign);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(hangingSign);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(wallHangingSign);
		BlockEntityTypes.SHELF.addValidBlock(shelf);
	}

	/** The blocks that are plain items without anything special. */
	List<Block> simpleBlocks() {
		return List.of(log, wood, strippedLog, strippedWood, planks, stairs, slab, fence, fenceGate, trapdoor, pressurePlate, button);
	}

	private BlockBehaviour.Properties properties() {
		return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD).ignitedByLava();
	}

	private static BlockBehaviour.Properties onWall(Block standing) {
		return BlockBehaviour.Properties.ofFullCopy(standing).overrideLootTable(standing.getLootTable()).overrideDescription(standing.getDescriptionId());
	}
}
