package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.terminal.PortableCellItem;
import java.util.List;
import com.extractmaps.bigfatmod.card.Card;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Uses power to work on the items in its input slots. */
public class MachineBlockEntity extends DeviceBlockEntity {
	/** Recipes can change when a data pack is loaded, so they are looked up again now and then. */
	private static final int LOOKUP_INTERVAL = 40;
	/** The electric furnace is this many times as fast as a furnace. */
	private static final int FURNACE_SPEED = 2;

	/** What a lane is making. The counts are what it takes from each of the lane's input slots. */
	private record Job(ItemStack result, int time, int[] counts) {
	}

	private final @Nullable Job[] jobs;
	private final int[] progress;
	private boolean inputChanged = true;
	private int lanesAtWork;
	/** Which recipe to make when the items are enough for several. */
	private int choice;
	private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting = RecipeManager.createCheck(RecipeType.SMELTING);

	public MachineBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
		this.jobs = new Job[this.device.lanes()];
		this.progress = new int[this.device.lanes()];
	}

	@Override
	protected void serverTick(ServerLevel level) {
		this.lanesAtWork = 0;
		if (this.inputChanged || (level.getGameTime() + this.worldPosition.asLong()) % LOOKUP_INTERVAL == 0) {
			this.inputChanged = false;
			for (int lane = 0; lane < this.jobs.length; lane++) {
				Job found = this.findJob(level, lane);
				Job before = this.jobs[lane];
				if (found == null || before != null && !ItemStack.isSameItemSameComponents(found.result, before.result)) {
					this.progress[lane] = 0;
				}

				this.jobs[lane] = found;
			}
		}

		super.serverTick(level);
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		boolean full = false;
		boolean noPower = false;
		for (int lane = 0; lane < this.jobs.length; lane++) {
			Job job = this.jobs[lane];
			if (job == null) {
				continue;
			} else if (!this.hasRoomFor(lane, job.result)) {
				full = true;
				continue;
			} else if (this.power < this.rate()) {
				noPower = true;
				continue;
			}

			this.power -= this.rate();
			this.lanesAtWork++;
			this.progress[lane] += this.steps();
			if (this.progress[lane] >= job.time) {
				this.progress[lane] = 0;
				this.finish(lane, job);
			}
		}

		if (this.lanesAtWork > 0) {
			this.setChangedQuietly();
			return DeviceStatus.WORKING;
		}

		return noPower ? DeviceStatus.NO_POWER : full ? DeviceStatus.OUTPUT_FULL : DeviceStatus.IDLE;
	}

	private int steps() {
		return 1 + this.cards.count(Card.SPEED);
	}

	/** NV a tick for one lane. Working faster costs more for the same item, and a power card takes a fifth off. */
	private long rate() {
		int speed = this.cards.count(Card.SPEED);
		return Math.max(1, this.device.rate() * this.steps() * (4 + speed) * (5 - this.cards.count(Card.POWER)) / 20);
	}

	private void finish(int lane, Job job) {
		int output = this.device.inputs() + lane;
		if (this.items.get(output).isEmpty()) {
			ItemStack result = job.result.copy();
			if (result.is(ModItems.LINKED_SINGULARITY)) {
				// Made two at a time, and only those two belong together.
				result.set(ModComponents.LINK, this.level.getRandom().nextLong());
			}

			this.items.set(output, result);
		} else {
			this.items.get(output).grow(job.result.getCount());
		}

		for (int i = 0; i < job.counts.length; i++) {
			this.items.get(lane * this.device.inputsPerLane() + i).shrink(job.counts[i]);
		}

		this.setChanged();
	}

	private boolean hasRoomFor(int lane, ItemStack result) {
		ItemStack output = this.items.get(this.device.inputs() + lane);
		return output.isEmpty() || ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
	}

	private @Nullable Job findJob(ServerLevel level, int lane) {
		int first = lane * this.device.inputsPerLane();
		MachineInput input = new MachineInput(this.items.subList(first, first + this.device.inputsPerLane()));
		if (input.isEmpty()) {
			return null;
		}

		if (this.device == Device.CHARGER) {
			for (int slot = 0; slot < input.size(); slot++) {
				ItemStack stack = input.getItem(slot);
				if (stack.getItem() instanceof PortableCellItem) {
					ItemStack charged = stack.copy();
					charged.set(ModComponents.POWER, PortableCellItem.POWER_CAPACITY);
					int[] counts = new int[input.size()];
					counts[slot] = 1;
					return new Job(charged, (int)Math.max(1, (PortableCellItem.POWER_CAPACITY - PortableCellItem.power(stack)) / this.device.rate()), counts);
				}
			}
		}

		MachineRecipe.Kind recipes = this.device.recipes();
		if (recipes == null) {
			SingleRecipeInput single = new SingleRecipeInput(input.getItem(0));
			return this.smelting
				.getRecipeFor(single, level)
				.map(holder -> new Job(holder.value().assemble(single), Math.max(1, holder.value().cookingTime() / FURNACE_SPEED), new int[] {1}))
				.orElse(null);
		}

		List<MachineRecipe> found = recipes.findAll(level, input);
		if (found.isEmpty()) {
			return null;
		}

		MachineRecipe recipe = found.get(this.choice % found.size());
		List<Integer> slots = recipe.slotsFor(input);

		int[] counts = new int[input.size()];
		for (int i = 0; i < slots.size(); i++) {
			counts[slots.get(i)] = recipe.ingredients().get(i).count();
		}

		return new Job(recipe.assemble(input), recipe.time(), counts);
	}

	@Override
	protected float laneProgress(int lane) {
		Job job = this.jobs[lane];
		return job == null ? 0.0F : (float)this.progress[lane] / job.time;
	}

	/** Of the lane that is done first. */
	@Override
	public float progress() {
		float best = -1.0F;
		for (int lane = 0; lane < this.jobs.length; lane++) {
			if (this.jobs[lane] != null) {
				best = Math.max(best, this.laneProgress(lane));
			}
		}

		return best;
	}

	@Override
	protected long value(Value value) {
		return switch (value) {
			case IN -> this.lanesAtWork * this.rate();
			case CHOICE -> this.choice;
			default -> super.value(value);
		};
	}

	@Override
	boolean pressButton(int button) {
		if (button != DeviceMenu.BUTTON_CHOICE || this.device != Device.ETCHER) {
			return super.pressButton(button);
		}

		this.choice = (this.choice + 1) % DeviceMenu.CHOICES;
		this.setChanged();
		return true;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.inputChanged = true;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		this.inputChanged = true;
		return super.removeItemNoUpdate(slot);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.choice = Math.floorMod(input.getIntOr("choice", 0), DeviceMenu.CHOICES);
		for (int lane = 0; lane < this.progress.length; lane++) {
			this.progress[lane] = input.getIntOr("progress_" + lane, 0);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("choice", this.choice);
		for (int lane = 0; lane < this.progress.length; lane++) {
			output.putInt("progress_" + lane, this.progress[lane]);
		}
	}
}
