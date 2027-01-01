package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.Keys;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Gives a redstone signal that depends on how much of something there is. */
public class LevelSensorBlockEntity extends LogisticsBlockEntity {
	public static final int BELOW = 1;

	/** In items, buckets or NV. */
	private long limit = 64;
	private boolean watchesPower;
	private long amount;

	public LevelSensorBlockEntity(BlockPos pos, BlockState state) {
		super(Logistics.LEVEL_SENSOR, ModBlockEntities.LEVEL_SENSOR, pos, state);
	}

	@Override
	public int powerUse() {
		return 1;
	}

	@Override
	void setLimit(long limit) {
		this.limit = Math.max(0, limit);
		this.settingsChanged();
	}

	@Override
	void switchPower() {
		this.watchesPower = !this.watchesPower;
		this.settingsChanged();
	}

	@Override
	protected void slowTick(ServerLevel level) {
		Network network = this.network();
		CellContents.Entry entry = this.list[0];
		boolean on = false;
		if (network != null && this.isOnline() && (this.watchesPower || entry != null)) {
			this.amount = this.watchesPower ? network.storedPower() : this.count(network, entry.key());
			on = this.option == BELOW ? this.amount < this.limit : this.amount >= this.limit;
			if (!this.watchesPower && this.amount < this.limit && this.cards.has(Card.CRAFTING)) {
				network.crafting().keepMaking(level, entry.key(), (this.limit - this.amount) * Keys.unit(entry.key()));
			}
		}

		BlockState state = this.getBlockState();
		if (state.getValue(LevelSensorBlock.POWERED) != on) {
			level.setBlockAndUpdate(this.worldPosition, state.setValue(LevelSensorBlock.POWERED, on));
			LevelSensorBlock.tellNeighbors(level, this.worldPosition, state);
		}
	}

	private long count(Network network, TransferVariant<?> key) {
		long total = this.cards.has(Card.MATCH_ANY)
			? network.stock().amounts().entrySet().stream().filter(entry -> Keys.same(key, entry.getKey(), true)).mapToLong(java.util.Map.Entry::getValue).sum()
			: network.stock().amount(key);
		return total / Keys.unit(key);
	}

	@Override
	protected long number(LogisticsMenu.Value value) {
		return switch (value) {
			case LIMIT -> this.limit;
			case AMOUNT -> this.amount;
			case POWER -> this.watchesPower ? 1 : 0;
			case SIGNAL -> this.getBlockState().getValue(LevelSensorBlock.POWERED) ? 1 : 0;
			default -> super.number(value);
		};
	}

	@Override
	public void writeSettings(ValueOutput output) {
		super.writeSettings(output);
		output.putLong("limit", this.limit);
		output.putBoolean("watches_power", this.watchesPower);
	}

	@Override
	protected void loadSettings(ValueInput input) {
		super.loadSettings(input);
		this.limit = input.getLongOr("limit", 64);
		this.watchesPower = input.getBooleanOr("watches_power", false);
	}
}
