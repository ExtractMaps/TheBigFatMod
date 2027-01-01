package com.extractmaps.bigfatmod.terminal;

import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.BlueprintItem;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The part of a blueprint terminal where recipes are written. */
public class BlueprintDesk {
	public static final int BLANK = 0;
	public static final int WRITTEN = 1;

	private record Place(int slot, Entry entry) {
		static final Codec<Place> CODEC = RecordCodecBuilder.create(
			i -> i.group(Codec.INT.fieldOf("slot").forGetter(Place::slot), Entry.CODEC.fieldOf("entry").forGetter(Place::entry)).apply(i, Place::new)
		);
	}

	private final Runnable onChange;
	final @Nullable Entry[] inputs = new Entry[Blueprint.INPUTS];
	/** What players say that a machine makes. */
	final @Nullable Entry[] results = new Entry[Blueprint.OUTPUTS];
	final SimpleContainer papers = new SimpleContainer(2) {
		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return slot == WRITTEN ? BlueprintItem.read(stack) != null : stack.getItem() instanceof BlueprintItem;
		}

		@Override
		public void setChanged() {
			super.setChanged();
			BlueprintDesk.this.onChange.run();
		}
	};
	private Blueprint.Kind kind = Blueprint.Kind.CRAFTING;
	private int choice;
	/** Looked up once after every change. */
	private @Nullable List<Entry> shown;

	BlueprintDesk(Runnable onChange) {
		this.onChange = onChange;
	}

	Blueprint.Kind kind() {
		return this.kind;
	}

	void setKind(Blueprint.Kind kind) {
		this.kind = kind;
		this.changed();
	}

	void nextChoice() {
		this.choice = (this.choice + 1) % 10_000;
		this.changed();
	}

	void clear() {
		java.util.Arrays.fill(this.inputs, null);
		java.util.Arrays.fill(this.results, null);
		this.changed();
	}

	void changed() {
		this.shown = null;
		this.onChange.run();
	}

	@Nullable Blueprint make(ServerLevel level) {
		return Blueprint.write(level, this.kind, this.inputs, this.results, this.choice);
	}

	/** What the slots on the right show. */
	List<Entry> shownResults(ServerLevel level) {
		if (this.shown == null) {
			Blueprint blueprint = this.kind == Blueprint.Kind.MACHINE ? null : this.make(level);
			this.shown = blueprint == null ? List.of() : blueprint.outputs();
		}

		return this.shown;
	}

	/** Writes on a blank one, or again on the one that was written last. */
	boolean write(ServerLevel level, Player player) {
		Blueprint blueprint = this.make(level);
		ItemStack last = this.papers.getItem(WRITTEN);
		if (blueprint == null || last.isEmpty() && this.papers.getItem(BLANK).isEmpty()) {
			return false;
		}

		if (last.isEmpty()) {
			this.papers.getItem(BLANK).shrink(1);
			last = new ItemStack(ModItems.BLUEPRINT);
		}

		last.set(ModComponents.BLUEPRINT, blueprint);
		this.papers.setItem(WRITTEN, last);
		return true;
	}

	/** Shows a written one again, so that it can be changed. */
	void read(Blueprint blueprint) {
		this.clear();
		this.kind = blueprint.kind();
		blueprint.inputs().stream().filter(input -> input.slot() < this.inputs.length).forEach(input -> this.inputs[input.slot()] = input.entry());
		if (this.kind == Blueprint.Kind.MACHINE) {
			for (int i = 0; i < Math.min(this.results.length, blueprint.outputs().size()); i++) {
				this.results[i] = blueprint.outputs().get(i);
			}
		}

		this.changed();
	}

	private static List<Place> places(@Nullable Entry[] entries) {
		return IntStream.range(0, entries.length).filter(i -> entries[i] != null).mapToObj(i -> new Place(i, entries[i])).toList();
	}

	void load(ValueInput input) {
		java.util.Arrays.fill(this.inputs, null);
		java.util.Arrays.fill(this.results, null);
		input.read("inputs", Place.CODEC.listOf()).orElse(List.of()).stream().filter(place -> place.slot < this.inputs.length).forEach(place -> this.inputs[place.slot] = place.entry);
		input.read("results", Place.CODEC.listOf()).orElse(List.of()).stream().filter(place -> place.slot < this.results.length).forEach(place -> this.results[place.slot] = place.entry);
		this.kind = input.read("kind", Blueprint.Kind.CODEC).orElse(Blueprint.Kind.CRAFTING);
		this.choice = input.getIntOr("choice", 0);
		this.papers.getItems().clear();
		ContainerHelper.loadAllItems(input, this.papers.getItems());
	}

	void write(ValueOutput output) {
		output.store("inputs", Place.CODEC.listOf(), places(this.inputs));
		output.store("results", Place.CODEC.listOf(), places(this.results));
		output.store("kind", Blueprint.Kind.CODEC, this.kind);
		output.putInt("choice", this.choice);
		ContainerHelper.saveAllItems(output, this.papers.getItems());
	}
}
