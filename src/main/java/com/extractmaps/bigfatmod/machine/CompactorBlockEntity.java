package com.extractmaps.bigfatmod.machine;

import com.extractmaps.bigfatmod.machine.DeviceMenu.Value;
import com.extractmaps.bigfatmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Squeezes any items into dense matter, and dense matter into singularities. What goes in decides which. */
public class CompactorBlockEntity extends DeviceBlockEntity {
	public static final int ITEMS_FOR_DENSE_MATTER = 256;
	public static final int DENSE_MATTER_FOR_SINGULARITY = 64;
	private static final int ITEMS_A_TICK = 4;

	/** What it has squeezed so far. The two are counted apart, so changing the input never loses anything. */
	private int matter;
	private int denseMatter;
	private boolean makesSingularity;

	public CompactorBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state);
	}

	/** These would only be thrown away. */
	static boolean takes(ItemStack stack) {
		return !stack.isEmpty() && !stack.is(ModItems.SINGULARITY) && !stack.is(ModItems.LINKED_SINGULARITY);
	}

	private int amount() {
		return this.makesSingularity ? this.denseMatter : this.matter;
	}

	private int needed() {
		return this.makesSingularity ? DENSE_MATTER_FOR_SINGULARITY : ITEMS_FOR_DENSE_MATTER;
	}

	@Override
	protected DeviceStatus work(ServerLevel level) {
		ItemStack input = this.items.getFirst();
		if (!input.isEmpty()) {
			this.makesSingularity = input.is(ModItems.DENSE_MATTER);
		}

		if (this.amount() >= this.needed() && !this.finish()) {
			return DeviceStatus.OUTPUT_FULL;
		} else if (input.isEmpty()) {
			return DeviceStatus.IDLE;
		} else if (this.power < this.device.rate()) {
			return DeviceStatus.NO_POWER;
		}

		this.power -= this.device.rate();
		int taken = Math.min(Math.min(ITEMS_A_TICK, input.getCount()), this.needed() - this.amount());
		input.shrink(taken);
		if (this.makesSingularity) {
			this.denseMatter += taken;
		} else {
			this.matter += taken;
		}

		this.setChanged();
		return DeviceStatus.WORKING;
	}

	/** Returns false when the output has no room. */
	private boolean finish() {
		Item made = this.makesSingularity ? ModItems.SINGULARITY : ModItems.DENSE_MATTER;
		ItemStack output = this.items.get(1);
		if (output.isEmpty()) {
			this.items.set(1, new ItemStack(made));
		} else if (output.is(made) && output.getCount() < output.getMaxStackSize()) {
			output.grow(1);
		} else {
			return false;
		}

		if (this.makesSingularity) {
			this.denseMatter = 0;
		} else {
			this.matter = 0;
		}

		this.setChanged();
		return true;
	}

	@Override
	protected float laneProgress(int lane) {
		return (float)this.amount() / this.needed();
	}

	@Override
	public float progress() {
		return this.amount() == 0 ? -1.0F : this.laneProgress(0);
	}

	@Override
	protected long value(Value value) {
		return switch (value) {
			case IN -> this.deviceStatus() == DeviceStatus.WORKING ? this.device.rate() : 0;
			case AMOUNT -> this.amount();
			case NEEDED -> this.needed();
			default -> super.value(value);
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.matter = Math.clamp(input.getIntOr("matter", 0), 0, ITEMS_FOR_DENSE_MATTER);
		this.denseMatter = Math.clamp(input.getIntOr("dense_matter", 0), 0, DENSE_MATTER_FOR_SINGULARITY);
		this.makesSingularity = input.getBooleanOr("makes_singularity", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("matter", this.matter);
		output.putInt("dense_matter", this.denseMatter);
		output.putBoolean("makes_singularity", this.makesSingularity);
	}
}
