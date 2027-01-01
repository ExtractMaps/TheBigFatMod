package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class SteamEngineBlockEntity extends RotationBlockEntity {
	public static final float SPEED = 64.0F;
	public static final int POWER = 256;
	/** Millibuckets a tick at full load. That is what two fireboxes make. */
	public static final int STEAM_PER_TICK = 40;
	/** Part of that which it uses when nothing is attached. */
	private static final float IDLE_LOAD = 0.1F;
	private static final long CAPACITY = 4 * FluidConstants.BUCKET;
	/** It starts with this much, so that it does not stop and go when there is too little. */
	private static final long START_AT = FluidConstants.BUCKET;
	private static final int PUFF_INTERVAL = 20;

	private final FluidTank steam = new FluidTank(CAPACITY, fluid -> fluid == ModFluids.STEAM, this::setChanged);
	private boolean running;

	public SteamEngineBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.STEAM_ENGINE, pos, state);
	}

	void serverTick(ServerLevel level) {
		long use = (long)(STEAM_PER_TICK * FluidTank.MILLIBUCKET * Math.clamp(this.load(), IDLE_LOAD, 1.0F));
		boolean before = this.running;
		this.running = this.running ? this.steam.amount >= use : this.steam.amount >= START_AT;
		if (this.running) {
			this.steam.use(use);
			if (level.getGameTime() % PUFF_INTERVAL == 0) {
				BlockPos pos = this.worldPosition;
				level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 2, 0.1, 0.0, 0.1, 0.01);
				level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.08F, 0.6F);
			}
		}

		if (this.running != before) {
			this.updateNetwork();
			this.setChanged();
		}
	}

	@Override
	public Component status() {
		return this.running ? super.status() : Component.translatable("message.bigfatmod.steam_engine.no_steam");
	}

	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return side == this.getBlockState().getValue(SteamEngineBlock.FACING) ? null : this.steam;
	}

	@Override
	public boolean connectsTo(Direction side) {
		return side == this.getBlockState().getValue(SteamEngineBlock.FACING);
	}

	@Override
	public float drivenSpeed() {
		return this.running ? SPEED : 0.0F;
	}

	@Override
	public int powerProvided() {
		return this.running ? POWER : 0;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.steam.readValue(input);
		this.running = input.getBooleanOr("running", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.steam.writeValue(output);
		output.putBoolean("running", this.running);
	}
}
