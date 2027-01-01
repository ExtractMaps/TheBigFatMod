package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

public class FireboxBlockEntity extends StationBlockEntity {
	/** Fuel burns this many times as long as in a furnace. */
	private static final int BURN_FACTOR = 2;
	public static final int STATUS_IDLE = 0;
	public static final int STATUS_NO_FUEL = 1;
	public static final int STATUS_BURNING = 2;

	private int burnLeft;
	private int burnTotal;

	public FireboxBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FIREBOX, Station.FIREBOX, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (this.burnLeft > 0) {
			this.burnLeft--;
			this.setChanged();
		}

		if (this.burnLeft == 0 && !this.items.getFirst().isEmpty() && this.isHeatWanted()) {
			this.light(level);
		}

		boolean lit = this.burnLeft > 0;
		if (lit != this.getBlockState().getValue(FireboxBlock.LIT)) {
			level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(FireboxBlock.LIT, lit));
		}
	}

	private boolean isHeatWanted() {
		return this.level.getBlockEntity(this.worldPosition.above()) instanceof HeatUser user && user.wantsHeat();
	}

	private void light(ServerLevel level) {
		ItemStack fuel = this.items.getFirst();
		LootContext context = new LootContext.Builder(
				new LootParams.Builder(level)
					.withParameter(LootContextParams.BLOCK_STATE, this.getBlockState())
					.withParameter(LootContextParams.BLOCK_ENTITY, this)
					.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition))
					.withParameter(LootContextParams.CONTAINER, this)
					.create(LootContextParamSets.CONTAINER_PROCESS)
			)
			.create(Optional.empty());
		int time = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0) * BURN_FACTOR;
		if (time <= 0) {
			return;
		}

		this.burnLeft = time;
		this.burnTotal = time;
		ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);
		if (fuel.isEmpty()) {
			this.items.set(0, remainder == null ? ItemStack.EMPTY : remainder.create());
		}

		this.setChanged();
	}

	/** An empty bucket can go, so that lava keeps coming by hopper. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction side) {
		return !this.station.accepts(this.level, stack);
	}

	@Override
	protected boolean hasWork() {
		return this.burnLeft > 0;
	}

	@Override
	protected int menuNumber(int id) {
		return switch (id) {
			case StationMenu.DATA_PROGRESS -> this.burnTotal == 0 ? 0 : (int)((long)this.burnLeft * StationMenu.STEPS / this.burnTotal);
			case StationMenu.DATA_STATUS -> this.burnLeft > 0 ? STATUS_BURNING : this.isHeatWanted() ? STATUS_NO_FUEL : STATUS_IDLE;
			default -> 0;
		};
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.burnLeft = input.getIntOr("burn_left", 0);
		this.burnTotal = input.getIntOr("burn_total", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("burn_left", this.burnLeft);
		output.putInt("burn_total", this.burnTotal);
	}
}
