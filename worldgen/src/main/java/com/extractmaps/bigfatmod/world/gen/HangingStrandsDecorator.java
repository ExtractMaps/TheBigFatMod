package com.extractmaps.bigfatmod.world.gen;

import com.extractmaps.bigfatmod.world.WorldGenTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** Hangs strands of different lengths under the leaves. They always end at least two blocks above the ground. */
public class HangingStrandsDecorator extends TreeDecorator {
	public static final MapCodec<HangingStrandsDecorator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(d -> d.block),
		Codec.floatRange(0.0F, 1.0F).fieldOf("probability").forGetter(d -> d.probability),
		Codec.intRange(1, 8).fieldOf("max_length").forGetter(d -> d.maxLength)
	).apply(i, HangingStrandsDecorator::new));
	private final Block block;
	private final float probability;
	private final int maxLength;

	public HangingStrandsDecorator(Block block, float probability, int maxLength) {
		this.block = block;
		this.probability = probability;
		this.maxLength = maxLength;
	}

	@Override
	protected TreeDecoratorType<?> type() {
		return WorldGenTypes.HANGING_STRANDS;
	}

	@Override
	public void place(Context context) {
		for (BlockPos leaf : context.leaves()) {
			if (!context.isAir(leaf.below()) || context.random().nextFloat() >= probability) {
				continue;
			}

			int wanted = 1 + context.random().nextInt(maxLength);
			int length = 0;
			while (length < wanted && context.isAir(leaf.below(length + 1)) && context.isAir(leaf.below(length + 2)) && context.isAir(leaf.below(length + 3))) {
				length++;
			}

			for (int i = 1; i <= length; i++) {
				context.setBlock(leaf.below(i), block.defaultBlockState().setValue(HangingMossBlock.TIP, i == length));
			}
		}
	}
}
