package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Places one of several features, the same one for the whole of a square patch of land. Each orchard plot has one kind of fruit this way. */
public record PatchworkFeature(List<Holder<Feature>> features, int patchSize) implements Feature {
	public static final MapCodec<PatchworkFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		ExtraCodecs.nonEmptyList(Feature.CODEC.listOf()).fieldOf("features").forGetter(PatchworkFeature::features),
		Codec.intRange(1, 512).fieldOf("patch_size").forGetter(PatchworkFeature::patchSize)
	).apply(i, PatchworkFeature::new));

	@Override
	public MapCodec<PatchworkFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		long hash = Fields.hash(level.getSeed(), Math.floorDiv(origin.getX(), patchSize), Math.floorDiv(origin.getZ(), patchSize));
		return features.get(Math.floorMod(hash, features.size())).value().place(level, generator, random, origin);
	}

	@Override
	public Stream<Holder<Feature>> getSubFeatures() {
		return features.stream().flatMap(feature -> Stream.concat(Stream.of(feature), feature.value().getSubFeatures()));
	}
}
