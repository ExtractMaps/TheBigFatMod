package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModFluids;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Lets molten metal cool down in the shape that the player chose. */
public class CastingTableBlockEntity extends StationBlockEntity {
	public static final int CAPACITY_INGOTS = 4;

	public static final int STATUS_NO_METAL = 0;
	public static final int STATUS_COOLING = 1;
	public static final int STATUS_FULL = 2;
	public static final int STATUS_NO_SHAPE = 3;

	private final FluidTank tank = new FluidTank(CAPACITY_INGOTS * FluidConstants.INGOT, ModFluids::isMetal, this::contentsChanged);
	private Mould mould = Mould.INGOT;
	private int progress;
	private int time = 1;
	private int status;

	public CastingTableBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CASTING_TABLE, Station.CASTING_TABLE, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		this.status = STATUS_NO_METAL;
		if (this.tank.amount > 0) {
			CastingRecipe recipe = CastingRecipe.find(level, this.tank.fluid(), this.mould);
			if (recipe == null) {
				this.status = STATUS_NO_SHAPE;
			} else if (this.tank.amount >= recipe.ingots() * FluidConstants.INGOT) {
				this.cool(level, recipe);
			}
		}

		if (this.status != STATUS_COOLING) {
			this.progress = 0;
		}

		this.syncTick(level);
	}

	private void cool(ServerLevel level, CastingRecipe recipe) {
		if (!this.hasRoomFor(recipe.result().create())) {
			this.status = STATUS_FULL;
			return;
		}

		this.status = STATUS_COOLING;
		this.time = recipe.time();
		if (++this.progress >= recipe.time()) {
			this.progress = 0;
			this.addToOutput(recipe.result().create());
			this.tank.use(recipe.ingots() * FluidConstants.INGOT);
			level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.15F, 1.4F);
		}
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
		return this.status == STATUS_COOLING;
	}

	@Override
	protected int menuNumber(int id) {
		return switch (id) {
			case StationMenu.DATA_PROGRESS -> this.progress * StationMenu.STEPS / this.time;
			case StationMenu.DATA_STATUS -> this.status;
			default -> this.mould.ordinal();
		};
	}

	@Override
	protected boolean pressButton(int button) {
		if (button == StationMenu.BUTTON_EMPTY) {
			this.tank.clear();
			return true;
		} else if (button < 0 || button >= Mould.values().length) {
			return false;
		}

		this.mould = Mould.values()[button];
		this.progress = 0;
		this.setChanged();
		return true;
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
		this.mould = input.read("mould", Mould.CODEC).orElse(Mould.INGOT);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.tank.writeValue(output);
		output.store("mould", Mould.CODEC, this.mould);
	}
}
