package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

/** Lines positions up in rows that run on across chunks, with some left out and some a step out of line. */
public record RowsPlacement(int spacing, float missing, float crooked) implements PlacementModifier {
	public static final MapCodec<RowsPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.intRange(2, 16).fieldOf("spacing").forGetter(RowsPlacement::spacing),
		Codec.floatRange(0.0F, 1.0F).fieldOf("missing").forGetter(RowsPlacement::missing),
		Codec.floatRange(0.0F, 1.0F).fieldOf("crooked").forGetter(RowsPlacement::crooked)
	).apply(i, RowsPlacement::new));

	@Override
	public void modify(PlacementContext context, RandomSource random, BlockPos origin, Consumer<BlockPos> output) {
		for (int x = first(origin.getX()); x < origin.getX() + 16; x += spacing) {
			for (int z = first(origin.getZ()); z < origin.getZ() + 16; z += spacing) {
				if (random.nextFloat() >= missing) {
					int aside = random.nextFloat() < crooked && x > origin.getX() ? -1 : 0;
					output.accept(new BlockPos(x + aside, origin.getY(), z));
				}
			}
		}
	}

	private int first(int start) {
		return start + Math.floorMod(-start, spacing);
	}

	@Override
	public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> domain) {
		return new InclusiveRange<>(domain.minInclusive(), domain.maxInclusive() + 15);
	}

	@Override
	public MapCodec<RowsPlacement> codec() {
		return CODEC;
	}
}
