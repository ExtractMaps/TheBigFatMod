package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.machine.MachineInput;
import com.extractmaps.bigfatmod.machine.MachineRecipe;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.registry.ModRecipes;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Does the work of a press on a whole stack with one strike. */
public class SteamHammerBlockEntity extends StationBlockEntity {
	public static final long STEAM_PER_STRIKE = 2 * FluidConstants.BUCKET;
	private static final long CAPACITY = 2 * STEAM_PER_STRIKE;
	/** Ticks that the hammer takes to go up again. */
	public static final int STRIKE_TIME = 60;
	private static final int EVENT_STRIKE = 1;

	public static final int STATUS_IDLE = 0;
	public static final int STATUS_NO_STEAM = 1;
	public static final int STATUS_WORKING = 2;
	public static final int STATUS_FULL = 3;

	private final FluidTank steam = new FluidTank(CAPACITY, fluid -> fluid == ModFluids.STEAM, this::setChanged);
	private int progress;
	private int status;
	/** Game time of the last strike that the player saw. */
	private long lastStrike = -1000;

	public SteamHammerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.STEAM_HAMMER, Station.STEAM_HAMMER, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		ItemStack input = this.items.getFirst();
		MachineRecipe recipe = input.isEmpty() ? null : ModRecipes.PRESSING.find(level, new MachineInput(List.of(input)));
		if (recipe == null) {
			this.status = STATUS_IDLE;
			this.progress = 0;
			return;
		}

		ItemStack result = recipe.result().create();
		int needed = recipe.ingredients().getFirst().count();
		int room = this.hasRoomFor(result) ? (result.getMaxStackSize() - this.output().getCount()) / result.getCount() : 0;
		int times = Math.min(input.getCount() / needed, room);
		if (times == 0) {
			this.status = STATUS_FULL;
			return;
		} else if (this.steam.amount < STEAM_PER_STRIKE) {
			this.status = STATUS_NO_STEAM;
			return;
		}

		this.status = STATUS_WORKING;
		if (++this.progress < STRIKE_TIME) {
			return;
		}

		this.progress = 0;
		this.steam.use(STEAM_PER_STRIKE);
		input.shrink(times * needed);
		result.setCount(times * result.getCount());
		this.addToOutput(result);
		this.setChanged();
		BlockPos pos = this.worldPosition;
		level.blockEvent(pos, this.getBlockState().getBlock(), EVENT_STRIKE, 0);
		level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25F, 0.6F);
		level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0.02);
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id != EVENT_STRIKE) {
			return super.triggerEvent(id, value);
		}

		this.lastStrike = this.level.getGameTime();
		return true;
	}

	/** How far down the hammer is, from 0 to 1. It falls at once and rises slowly. */
	public float drop(double gameTime) {
		double since = gameTime - this.lastStrike;
		return since < 0.0 || since > STRIKE_TIME / 2.0 ? 0.0F : (float)(1.0 - since / (STRIKE_TIME / 2.0));
	}

	@Override
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return this.steam;
	}

	@Override
	protected List<FluidTank> shownTanks() {
		return List.of(this.steam);
	}

	@Override
	protected boolean hasWork() {
		return this.status != STATUS_IDLE;
	}

	@Override
	protected int menuNumber(int id) {
		return switch (id) {
			case StationMenu.DATA_PROGRESS -> this.progress * StationMenu.STEPS / STRIKE_TIME;
			case StationMenu.DATA_STATUS -> this.status;
			default -> 0;
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.steam.readValue(input);
		this.progress = input.getIntOr("progress", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.steam.writeValue(output);
		output.putInt("progress", this.progress);
	}
}
