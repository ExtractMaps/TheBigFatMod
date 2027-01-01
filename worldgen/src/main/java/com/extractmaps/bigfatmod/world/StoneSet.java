package com.extractmaps.bigfatmod.world;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** A kind of stone and its bricks, each with stairs, a slab and a wall. */
public final class StoneSet {
	public final String name;
	public final Block stone;
	public final Block bricks;
	private final List<Block> blocks;

	StoneSet(String name, MapColor color, float strength) {
		this.name = name;
		stone = WorldBlocks.register(name, Block::new, properties(color, strength));
		bricks = WorldBlocks.register(name + "_bricks", Block::new, properties(color, strength));
		blocks = List.of(
			stone, stairs(name, stone, color, strength), slab(name, color, strength), wall(name, color, strength),
			bricks, stairs(name + "_brick", bricks, color, strength), slab(name + "_brick", color, strength), wall(name + "_brick", color, strength)
		);
	}

	List<Block> blocks() {
		return blocks;
	}

	private static Block stairs(String name, Block full, MapColor color, float strength) {
		return WorldBlocks.register(name + "_stairs", p -> new StairBlock(full.defaultBlockState(), p), properties(color, strength));
	}

	private static Block slab(String name, MapColor color, float strength) {
		return WorldBlocks.register(name + "_slab", SlabBlock::new, properties(color, strength));
	}

	private static Block wall(String name, MapColor color, float strength) {
		return WorldBlocks.register(name + "_wall", WallBlock::new, properties(color, strength).forceSolidOn());
	}

	private static BlockBehaviour.Properties properties(MapColor color, float strength) {
		return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(strength, 6.0F);
	}
}
