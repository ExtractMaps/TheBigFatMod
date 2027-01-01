package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidPipes;
import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.machine.MachineInput;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Melts what is in its slots while a lit firebox is below it, and pours the metal out at its sides. */
public class CrucibleBlockEntity extends StationBlockEntity implements HeatUser {
	public static final int CAPACITY_INGOTS = 16;
	private static final int LOOKUP_INTERVAL = 20;
	private static final int POUR_INTERVAL = 10;
	private static final int INGOTS_AT_ONCE = 4;

	public static final int STATUS_IDLE = 0;
	public static final int STATUS_NO_HEAT = 1;
	public static final int STATUS_MELTING = 2;
	public static final int STATUS_FULL = 3;
	public static final int STATUS_OTHER_METAL = 4;

	private final FluidTank tank = new FluidTank(CAPACITY_INGOTS * FluidConstants.INGOT, fluid -> false, this::contentsChanged);
	private @Nullable MeltingRecipe recipe;
	private boolean inputChanged = true;
	private int progress;
	private int status;

	public CrucibleBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRUCIBLE, Station.CRUCIBLE, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		long time = level.getGameTime() + this.worldPosition.asLong();
		if (this.inputChanged || time % LOOKUP_INTERVAL == 0) {
			this.inputChanged = false;
			MeltingRecipe found = this.isEmpty() ? null : MeltingRecipe.find(level, this.input());
			if (found == null || this.recipe != null && found.metal() != this.recipe.metal()) {
				this.progress = 0;
			}

			this.recipe = found;
		}

		this.status = this.findStatus(level);
		if (this.status == STATUS_MELTING && ++this.progress >= this.recipe.time()) {
			this.finish(level);
		}

		if (this.tank.amount > 0 && time % POUR_INTERVAL == 0) {
			this.pour(level);
		}

		this.syncTick(level);
	}

	private int findStatus(ServerLevel level) {
		if (this.recipe == null) {
			return STATUS_IDLE;
		} else if (!this.fits(this.recipe.metal())) {
			return STATUS_OTHER_METAL;
		} else if (this.tank.room() < this.recipe.ingots() * FluidConstants.INGOT) {
			return STATUS_FULL;
		}

		BlockState below = level.getBlockState(this.worldPosition.below());
		return below.is(ModBlocks.FIREBOX) && below.getValue(FireboxBlock.LIT) ? STATUS_MELTING : STATUS_NO_HEAT;
	}

	private boolean fits(Fluid metal) {
		return this.tank.amount == 0 || this.tank.fluid() == metal;
	}

	private void finish(ServerLevel level) {
		this.progress = 0;
		this.inputChanged = true;
		MachineInput input = this.input();
		List<Integer> slots = this.recipe.slotsFor(input);
		if (slots == null) {
			return;
		}

		for (int i = 0; i < slots.size(); i++) {
			input.getItem(slots.get(i)).shrink(this.recipe.ingredients().get(i).count());
		}

		this.tank.add(this.recipe.metal(), this.recipe.ingots() * FluidConstants.INGOT);
		level.playSound(null, this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4F, 0.8F);
	}

	/** Only whole ingots, so that no table is left with half of one. */
	private void pour(ServerLevel level) {
		List<Storage<FluidVariant>> targets = new ArrayList<>();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			targets.addAll(FluidPipes.reach(level, this.worldPosition, side));
		}

		long amount = Math.min(this.tank.amount, INGOTS_AT_ONCE * FluidConstants.INGOT);
		long moved = FluidPipes.share(targets, this.tank.variant, amount, FluidConstants.INGOT);
		if (moved > 0) {
			this.tank.use(moved);
		}
	}

	private MachineInput input() {
		return new MachineInput(this.items);
	}

	@Override
	public boolean wantsHeat() {
		return this.status == STATUS_NO_HEAT || this.status == STATUS_MELTING;
	}

	@Override
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return this.tank;
	}

	@Override
	protected List<FluidTank> shownTanks() {
		return List.of(this.tank);
	}

	@Override
	protected boolean hasWork() {
		return this.recipe != null;
	}

	@Override
	protected int menuNumber(int id) {
		return switch (id) {
			case StationMenu.DATA_PROGRESS -> this.recipe == null ? 0 : this.progress * StationMenu.STEPS / this.recipe.time();
			case StationMenu.DATA_STATUS -> this.status;
			default -> 0;
		};
	}

	@Override
	protected boolean pressButton(int button) {
		if (button != StationMenu.BUTTON_EMPTY) {
			return false;
		}

		this.tank.clear();
		return true;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (!ItemStack.isSameItemSameComponents(stack, this.items.get(slot))) {
			this.progress = 0;
		}

		super.setItem(slot, stack);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.inputChanged = true;
	}

	@Override
	public Fluid shownFluid() {
		return this.tank.fluid();
	}

	@Override
	public float shownFill() {
		return (float)this.tank.amount / this.tank.getCapacity();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.tank.readValue(input);
		this.progress = input.getIntOr("progress", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.tank.writeValue(output);
		output.putInt("progress", this.progress);
	}
}
