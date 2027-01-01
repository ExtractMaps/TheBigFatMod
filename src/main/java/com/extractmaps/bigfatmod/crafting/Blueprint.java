package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import org.jspecify.annotations.Nullable;

/**
 * One recipe for the network.
 *
 * @param outputs what comes out, with the thing it is for first. Empty buckets and such are in there too
 */
public record Blueprint(Kind kind, List<Input> inputs, List<Entry> outputs) {
	public static final int INPUTS = 9;
	public static final int OUTPUTS = 6;

	public enum Kind implements StringRepresentable {
		CRAFTING,
		/** Goes into a machine beside the dispatcher. Players write down what comes out. */
		MACHINE,
		SMITHING,
		STONECUTTING;

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
		public static final StreamCodec<ByteBuf, Kind> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Kind::ordinal);

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(Locale.ROOT);
		}

		public int inputs() {
			return this == SMITHING ? 3 : this == STONECUTTING ? 1 : INPUTS;
		}
	}

	public record Input(int slot, Entry entry) {
		public static final Codec<Input> CODEC = RecordCodecBuilder.create(
			i -> i.group(Codec.INT.fieldOf("slot").forGetter(Input::slot), Entry.CODEC.fieldOf("entry").forGetter(Input::entry)).apply(i, Input::new)
		);
		public static final StreamCodec<RegistryFriendlyByteBuf, Input> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Input::slot, Entry.STREAM_CODEC, Input::entry, Input::new
		);
	}

	public static final Codec<Blueprint> CODEC = RecordCodecBuilder.create(
		i -> i.group(
			Kind.CODEC.fieldOf("kind").forGetter(Blueprint::kind),
			Input.CODEC.listOf(1, INPUTS).fieldOf("inputs").forGetter(Blueprint::inputs),
			Entry.CODEC.listOf(1, INPUTS + OUTPUTS).fieldOf("outputs").forGetter(Blueprint::outputs)
		).apply(i, Blueprint::new)
	);
	public static final StreamCodec<RegistryFriendlyByteBuf, Blueprint> STREAM_CODEC = StreamCodec.composite(
		Kind.STREAM_CODEC, Blueprint::kind,
		Input.STREAM_CODEC.apply(ByteBufCodecs.list()), Blueprint::inputs,
		Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Blueprint::outputs,
		Blueprint::new
	);

	public Blueprint {
		inputs = List.copyOf(inputs);
		outputs = List.copyOf(outputs);
	}

	/** What it is for. */
	public Entry main() {
		return this.outputs.getFirst();
	}

	/** Everything for one round, with equal things added up. */
	public Map<TransferVariant<?>, Long> needs() {
		return sum(this.inputs.stream().map(Input::entry).toList());
	}

	public Map<TransferVariant<?>, Long> gives() {
		return sum(this.outputs);
	}

	private static Map<TransferVariant<?>, Long> sum(List<Entry> entries) {
		Map<TransferVariant<?>, Long> sum = new LinkedHashMap<>();
		entries.forEach(entry -> sum.merge(entry.key(), entry.amount(), Long::sum));
		return sum;
	}

	/** The items as they lie in the grid. */
	public NonNullList<ItemStack> grid() {
		NonNullList<ItemStack> grid = NonNullList.withSize(INPUTS, ItemStack.EMPTY);
		for (Input input : this.inputs) {
			if (input.entry.key() instanceof ItemVariant item && input.slot >= 0 && input.slot < INPUTS) {
				grid.set(input.slot, item.toStack((int)input.entry.amount()));
			}
		}

		return grid;
	}

	/**
	 * What the items in a grid make, with what is left over after it. Empty if there is no such recipe.
	 *
	 * @param choice which one to take where several fit
	 */
	public static List<ItemStack> craft(ServerLevel level, Kind kind, List<ItemStack> grid, int choice) {
		List<ItemStack> made = new ArrayList<>();
		switch (kind) {
			case CRAFTING -> {
				CraftingInput input = CraftingInput.of(3, 3, grid.stream().map(stack -> stack.copyWithCount(Math.min(1, stack.getCount()))).toList());
				level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).ifPresent(recipe -> {
					made.add(recipe.value().assemble(input));
					made.addAll(recipe.value().getRemainingItems(input));
				});
			}
			case SMITHING -> {
				SmithingRecipeInput input = new SmithingRecipeInput(grid.get(0), grid.get(1), grid.get(2));
				level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).ifPresent(recipe -> made.add(recipe.value().assemble(input)));
			}
			case STONECUTTING -> {
				SingleRecipeInput input = new SingleRecipeInput(grid.getFirst());
				List<ItemStack> results = level.recipeAccess()
					.stonecutterRecipes()
					.selectByInput(grid.getFirst())
					.entries()
					.stream()
					.flatMap(entry -> entry.recipe().recipe().stream())
					.map(recipe -> recipe.value().assemble(input))
					.toList();
				if (!results.isEmpty()) {
					made.add(results.get(Math.floorMod(choice, results.size())));
				}
			}
			case MACHINE -> {
			}
		}

		if (made.isEmpty() || made.getFirst().isEmpty()) {
			return List.of();
		}

		made.removeIf(ItemStack::isEmpty);
		return made;
	}

	/** Null if the grid does not make anything. */
	public static @Nullable Blueprint write(ServerLevel level, Kind kind, @Nullable Entry[] grid, @Nullable Entry[] results, int choice) {
		List<Input> inputs = new ArrayList<>();
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < INPUTS; i++) {
			Entry entry = i < kind.inputs() ? grid[i] : null;
			if (entry != null && kind != Kind.MACHINE) {
				if (!(entry.key() instanceof ItemVariant)) {
					return null;
				}

				entry = new Entry(entry.key(), 1);
			}

			stacks.add(entry != null && entry.key() instanceof ItemVariant item ? item.toStack() : ItemStack.EMPTY);
			if (entry != null) {
				inputs.add(new Input(i, entry));
			}
		}

		List<Entry> outputs = new ArrayList<>();
		if (kind == Kind.MACHINE) {
			for (Entry entry : results) {
				if (entry != null) {
					outputs.add(entry);
				}
			}
		} else {
			craft(level, kind, stacks, choice).forEach(stack -> outputs.add(new Entry(ItemVariant.of(stack), stack.getCount())));
		}

		return inputs.isEmpty() || outputs.isEmpty() ? null : new Blueprint(kind, inputs, outputs);
	}
}
