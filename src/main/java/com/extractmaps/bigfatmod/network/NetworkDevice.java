package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.storage.NetworkStock;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

/** A block that does something in a network. It has no ticks of its own, because its network calls it. */
public abstract class NetworkDevice extends BlockEntity {
	/** Whether the device works. */
	public static final BooleanProperty ONLINE = BlockStateProperties.LIT;

	private NetworkState state = NetworkState.NO_POWER;

	protected NetworkDevice(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** NV that it uses each tick. */
	public abstract int powerUse();

	public boolean usesChannel() {
		return true;
	}

	/** The cells it adds to the network. */
	protected List<NetworkStock.Source> cells() {
		return List.of();
	}

	/** Whether its cells belong to another network. */
	public boolean sharesOtherNetwork() {
		return false;
	}

	/** Called each tick while the device works. */
	protected void onlineTick(ServerLevel level, Network network) {
	}

	/** Called twice a second, also without power. */
	protected void slowTick(ServerLevel level) {
	}

	public final boolean isOnline() {
		return this.state == NetworkState.ONLINE;
	}

	public final NetworkState networkState() {
		return this.state;
	}

	/** Null on the player's side. */
	public final @Nullable Network network() {
		return this.level instanceof ServerLevel serverLevel && !this.isRemoved() ? NetworkManager.of(serverLevel).at(this.worldPosition) : null;
	}

	/** What is stored in the network, or null while the device does not work. */
	public final @Nullable Stock stock() {
		Network network = this.network();
		return network != null && this.isOnline() ? network.stock() : null;
	}

	/** The network has to count its cells again. */
	protected final void cellsChanged() {
		Network network = this.network();
		if (network != null) {
			network.cellsChanged();
		}
	}

	void setNetworkState(NetworkState state) {
		if (this.state != state) {
			this.state = state;
			this.networkStateChanged();
		}

		BlockState block = this.getBlockState();
		if (block.hasProperty(ONLINE) && block.getValue(ONLINE) != this.isOnline()) {
			this.level.setBlock(this.worldPosition, block.setValue(ONLINE, this.isOnline()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	protected void networkStateChanged() {
	}

	/** The quality of life mod finds this by name. */
	public Component status() {
		return this.state.text();
	}

	/** Saves it later, without telling the blocks around it. */
	protected final void setChangedQuietly() {
		if (this.level != null) {
			this.level.blockEntityChanged(this.worldPosition);
		}
	}
}
