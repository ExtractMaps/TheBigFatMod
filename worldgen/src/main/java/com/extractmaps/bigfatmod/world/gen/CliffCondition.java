package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;

/** True where the ground drops or climbs by at least this much over two blocks, on every side. The game's own check only covers two sides. */
public record CliffCondition(int rise) implements MaterialCondition {
	public static final MapCodec<CliffCondition> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(Codec.intRange(1, 64).fieldOf("rise").forGetter(CliffCondition::rise)).apply(i, CliffCondition::new)
	);

	@Override
	public MapCodec<CliffCondition> codec() {
		return CODEC;
	}

	@Override
	public ConditionEvaluator compile(MaterialRuleContext context) {
		return new MaterialRuleContext.LazyXZCondition(context) {
			@Override
			protected boolean compute() {
				return Math.abs(context.surfaceGradientX()) >= rise || Math.abs(context.surfaceGradientZ()) >= rise;
			}
		};
	}
}
