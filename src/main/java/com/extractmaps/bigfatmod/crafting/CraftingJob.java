package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.UUIDUtil;

/** An order that a mainframe works on. */
class CraftingJob {
	/** Rounds of a blueprint that still have to be sent out. */
	static class Step {
		static final Codec<Step> CODEC = RecordCodecBuilder.create(
			i -> i.group(Blueprint.CODEC.fieldOf("blueprint").forGetter(step -> step.blueprint), Codec.LONG.fieldOf("left").forGetter(step -> step.left)).apply(i, Step::new)
		);

		final Blueprint blueprint;
		final Map<TransferVariant<?>, Long> needs;
		long left;

		Step(Blueprint blueprint, long left) {
			this.blueprint = blueprint;
			this.needs = blueprint.needs();
			this.left = left;
		}
	}

	static final Codec<CraftingJob> CODEC = RecordCodecBuilder.create(
		i -> i.group(
			Entry.CODEC.fieldOf("goal").forGetter(job -> job.goal),
			Step.CODEC.listOf().fieldOf("steps").forGetter(job -> job.steps),
			Entry.CODEC.listOf().fieldOf("has").forGetter(job -> entries(job.has)),
			Entry.CODEC.listOf().fieldOf("awaits").forGetter(job -> entries(job.awaits)),
			Codec.LONG.fieldOf("total").forGetter(job -> job.total),
			Codec.LONG.fieldOf("sent").forGetter(job -> job.sent),
			Codec.LONG.fieldOf("ticks").forGetter(job -> job.ticks),
			Codec.BOOL.optionalFieldOf("cancelled", false).forGetter(job -> job.cancelled),
			UUIDUtil.CODEC.optionalFieldOf("player").forGetter(job -> job.player)
		).apply(i, CraftingJob::new)
	);

	final Entry goal;
	final List<Step> steps;
	/** What it holds. */
	Map<TransferVariant<?>, Long> has;
	/** What has been sent out and not come back. */
	Map<TransferVariant<?>, Long> awaits;
	final long total;
	long sent;
	long ticks;
	boolean cancelled;
	final Optional<UUID> player;

	private CraftingJob(
		Entry goal, List<Step> steps, List<Entry> has, List<Entry> awaits, long total, long sent, long ticks, boolean cancelled, Optional<UUID> player
	) {
		this.goal = goal;
		this.steps = new ArrayList<>(steps);
		this.has = map(has);
		this.awaits = map(awaits);
		this.total = total;
		this.sent = sent;
		this.ticks = ticks;
		this.cancelled = cancelled;
		this.player = player;
	}

	CraftingJob(CraftingPlan plan, Optional<UUID> player) {
		this(
			plan.goal(),
			plan.rounds().entrySet().stream().map(entry -> new Step(entry.getKey(), entry.getValue())).toList(),
			entries(plan.taken()), List.of(), plan.crafts(), 0, 0, false, player
		);
	}

	private static List<Entry> entries(Map<TransferVariant<?>, Long> map) {
		return map.entrySet().stream().map(entry -> new Entry(entry.getKey(), entry.getValue())).toList();
	}

	private static Map<TransferVariant<?>, Long> map(List<Entry> entries) {
		Map<TransferVariant<?>, Long> map = new LinkedHashMap<>();
		entries.forEach(entry -> map.merge(entry.key(), entry.amount(), Long::sum));
		return map;
	}

	static void add(Map<TransferVariant<?>, Long> map, TransferVariant<?> key, long amount) {
		if (map.merge(key, amount, Long::sum) == 0) {
			map.remove(key);
		}
	}

	boolean hasFor(Step step) {
		return step.needs.entrySet().stream().allMatch(need -> this.has.getOrDefault(need.getKey(), 0L) >= need.getValue());
	}

	/** One round went out. */
	void sent(Step step) {
		step.needs.forEach((key, amount) -> add(this.has, key, -amount));
		step.blueprint.gives().forEach((key, amount) -> add(this.awaits, key, amount));
		step.left--;
		this.sent++;
	}

	boolean isDone() {
		return this.awaits.isEmpty() && this.steps.stream().allMatch(step -> step.left == 0);
	}

	/** A guess from how long it took so far, or -1. */
	int secondsLeft() {
		return this.sent == 0 ? -1 : (int)Math.min(Integer.MAX_VALUE, this.ticks * (this.total - this.sent) / this.sent / 20);
	}
}
