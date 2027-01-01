package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.extractmaps.bigfatmod.world.WorldBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** Draws the hedges and low walls between the fields of one chunk, and gives each field its own plants. */
public record FieldsFeature(List<Holder<BlockStateProvider>> crops, float cropDensity) implements Feature {
	public static final MapCodec<FieldsFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BlockStateProvider.CODEC.listOf().fieldOf("crops").forGetter(FieldsFeature::crops),
		Codec.floatRange(0.0F, 1.0F).fieldOf("crop_density").forGetter(FieldsFeature::cropDensity)
	).apply(i, FieldsFeature::new));
	private static final ResourceKey<Biome> HOME = ResourceKey.create(Registries.BIOME, BigFatWorld.id("hedgerow_vale"));

	@Override
	public MapCodec<FieldsFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int startX = origin.getX() & ~15;
		int startZ = origin.getZ() & ~15;
		List<BlockPos> walls = new ArrayList<>();
		boolean placed = false;
		for (int x = startX; x < startX + 16; x++) {
			for (int z = startZ; z < startZ + 16; z++) {
				Fields.Spot spot = Fields.at(level.getSeed(), x, z);
				BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
				if (!level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) || !level.getBlockState(pos).canBeReplaced() || !level.getBiome(pos).is(HOME)) {
					continue;
				}

				switch (spot.border()) {
					case HEDGE -> {
						Block hedge = random.nextInt(9) == 0 ? WorldBlocks.FLOWERING_HEDGE : WorldBlocks.HEDGE;
						level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 2);
						level.setBlock(pos, hedge.defaultBlockState(), 2);
					}
					case WALL -> {
						level.setBlock(pos, WorldBlocks.LOW_STONE_WALL.defaultBlockState(), 2);
						walls.add(pos);
					}
					case NONE -> plant(level, random, pos, spot.field());
				}
				placed = true;
			}
		}

		// The neighbouring chunks may still be empty, so the game joins the walls when the chunk is finished.
		for (BlockPos pos : walls) {
			level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), 2);
			level.getChunk(pos).markPosForPostProcessing(pos);
		}

		return placed;
	}

	/** About two in three fields are sown with one of the crops, the rest stay plain meadow. */
	private void plant(WorldGenLevel level, RandomSource random, BlockPos pos, long field) {
		int choice = Math.floorMod(field >>> 40, crops.size() + crops.size() / 2 + 1);
		if (choice < crops.size() && random.nextFloat() < cropDensity) {
			BlockState state = crops.get(choice).value().getOptionalState(level, random, pos);
			if (state != null && state.canSurvive(level, pos)) {
				level.setBlock(pos, state, 2);
			}
		}
	}
}
