package com.extractmaps.bigfatmod.world.gen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;

/**
 * Picks the ground by biome. A list of biome conditions does the same, but asks every one of them for every block of the world.
 * This looks the biome up once, and leaves out the biomes that a chunk does not have.
 */
public record ByBiomeRule(List<Entry> rules) implements MaterialRule {
	public static final MapCodec<ByBiomeRule> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Entry.CODEC.listOf().fieldOf("rules").forGetter(ByBiomeRule::rules)
	).apply(i, ByBiomeRule::new));

	@Override
	public MapCodec<ByBiomeRule> codec() {
		return CODEC;
	}

	@Override
	public RuleEvaluator compile(MaterialRuleContext context) {
		Set<Holder<Biome>> possible = context.possibleBiomes();
		List<Holder<Biome>> biomes = new ArrayList<>();
		List<RuleEvaluator> evaluators = new ArrayList<>();
		for (Entry entry : rules) {
			RuleEvaluator evaluator = null;
			for (Holder<Biome> biome : entry.biomes()) {
				if (possible == null || possible.contains(biome)) {
					evaluator = evaluator == null ? entry.rule().compile(context) : evaluator;
					biomes.add(biome);
					evaluators.add(evaluator);
				}
			}
		}
		if (biomes.isEmpty()) {
			return (x, y, z) -> null;
		}

		Holder<?>[] keys = biomes.toArray(Holder[]::new);
		RuleEvaluator[] values = evaluators.toArray(RuleEvaluator[]::new);
		return (x, y, z) -> {
			Holder<Biome> biome = context.getBiome();
			for (int i = 0; i < keys.length; i++) {
				if (keys[i] == biome) {
					return values[i].tryApply(x, y, z);
				}
			}
			return null;
		};
	}

	/** Each biome may stand in one entry only. */
	public record Entry(HolderSet<Biome> biomes, MaterialRule rule) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			RegistryCodecs.holderSet(Registries.BIOME).fieldOf("biome_is").forGetter(Entry::biomes),
			MaterialRule.CODEC.fieldOf("then_run").forGetter(Entry::rule)
		).apply(i, Entry::new));
	}
}
