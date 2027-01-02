package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.card.Configurable;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkManager;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.network.PanelBlock;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Two of these belong together once a settings card was used on one and then on the other. Both have to be in the same dimension. */
public class WormholeBlockEntity extends FarBlockEntity implements PowerHolder, Configurable {
	private static final int POWER_USE = 4;
	private static final int SIGNAL_INTERVAL = 2;
	/** Button ids from here on choose what it carries. */
	public static final int BUTTON_SWAP = 10;

	public enum Carries {
		ITEMS,
		FLUID,
		POWER,
		REDSTONE,
		LIGHT,
		CHANNELS;

		public Component text() {
			return Component.translatable("gui.bigfatmod.wormhole." + this.name().toLowerCase(Locale.ROOT));
		}
	}

	private Carries carries = Carries.ITEMS;
	private @Nullable BlockPos other;
	/** Whether redstone and light go in here and come out at the other end. Everything else goes both ways. */
	private boolean entrance = true;
	private int signal;
	private boolean wasOpen;
	/** Stops two wormholes that point at each other from asking each other for ever. */
	private boolean busy;

	public WormholeBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.WORMHOLE, ModBlockEntities.WORMHOLE_LINK, pos, state);
	}

	public static void registerStorages() {
		ItemStorage.SIDED.registerForBlockEntity((link, side) -> link.throughTo(ItemStorage.SIDED, Carries.ITEMS, side), ModBlockEntities.WORMHOLE_LINK);
		FluidStorage.SIDED.registerForBlockEntity((link, side) -> link.throughTo(FluidStorage.SIDED, Carries.FLUID, side), ModBlockEntities.WORMHOLE_LINK);
	}

	private Direction facing() {
		return this.getBlockState().getValue(PanelBlock.FACING);
	}

	private BlockPos front() {
		return this.worldPosition.relative(this.facing());
	}

	/** The other end, whether it works or not. */
	private @Nullable WormholeBlockEntity otherEnd() {
		return this.other != null
				&& this.level != null
				&& this.level.isLoaded(this.other)
				&& this.level.getBlockEntity(this.other) instanceof WormholeBlockEntity end
				&& this.worldPosition.equals(end.other)
			? end
			: null;
	}

	/** The other end if things can go through. */
	private @Nullable WormholeBlockEntity open(Carries what) {
		if (this.carries != what || !this.isOnline() || this.isRemoved()) {
			return null;
		}
		WormholeBlockEntity end = this.otherEnd();
		return end != null && end.carries == what && end.isOnline() && this.level.isLoaded(end.front()) ? end : null;
	}

	private <T> @Nullable Storage<T> throughTo(BlockApiLookup<Storage<T>, @Nullable Direction> lookup, Carries what, @Nullable Direction side) {
		WormholeBlockEntity end = side == this.facing() && !this.busy ? this.open(what) : null;
		if (end == null) {
			return null;
		}
		this.busy = true;
		end.busy = true;
		try {
			return lookup.find(this.level, end.front(), end.facing().getOpposite());
		} finally {
			this.busy = false;
			end.busy = false;
		}
	}

	/**
	 * Where a network goes on when it reaches the front of a wormhole.
	 *
	 * @param side from the last block to the wormhole
	 * @return the wormhole's far end, or null if the network ends here
	 */
	public static @Nullable WormholeBlockEntity channelsThrough(ServerLevel level, BlockPos pos, Direction side) {
		return level.getBlockState(pos).getBlock() instanceof WormholeBlock
				&& level.getBlockEntity(pos) instanceof WormholeBlockEntity link
				&& link.facing() == side.getOpposite()
			? link.open(Carries.CHANNELS)
			: null;
	}

	public BlockPos exit() {
		return this.front();
	}

	public Direction exitSide() {
		return this.facing();
	}

	/** Networks at both fronts have to look again. */
	private void joinChanged() {
		if (this.level instanceof ServerLevel serverLevel) {
			NetworkManager.of(serverLevel).changed(this.front());
		}
	}

	@Override
	protected void slowTick(ServerLevel level) {
		boolean open = this.open(Carries.CHANNELS) != null;
		if (open != this.wasOpen) {
			this.wasOpen = open;
			this.joinChanged();
		}
		WormholeBlockEntity end = this.entrance ? null : this.otherEnd();
		if (end == null || this.open(this.carries) == null || this.carries != Carries.REDSTONE) {
			this.setSignal(0);
		}
		if (end == null || this.open(Carries.LIGHT) == null) {
			this.setLight(0);
		}
	}

	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		if (!this.entrance || level.getGameTime() % SIGNAL_INTERVAL != 0) {
			return;
		}
		if (this.carries == Carries.REDSTONE) {
			WormholeBlockEntity end = this.open(Carries.REDSTONE);
			if (end != null) {
				end.setSignal(level.getSignal(this.front(), this.facing()));
			}
		} else if (this.carries == Carries.LIGHT) {
			WormholeBlockEntity end = this.open(Carries.LIGHT);
			if (end != null) {
				end.setLight(level.getMaxLocalRawBrightness(this.front()));
			}
		}
	}

	private void setSignal(int signal) {
		if (this.signal != signal && this.level != null) {
			this.signal = signal;
			this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
			this.level.updateNeighborsAt(this.front(), this.getBlockState().getBlock());
		}
	}

	private void setLight(int light) {
		BlockState state = this.getBlockState();
		if (state.getValue(WormholeBlock.LIGHT) != light) {
			this.level.setBlock(this.worldPosition, state.setValue(WormholeBlock.LIGHT, light), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	int signal() {
		return this.signal;
	}

	// Power

	@Override
	public Role role() {
		return Role.USES;
	}

	@Override
	public long stored() {
		return 0;
	}

	@Override
	public long capacity() {
		return 0;
	}

	@Override
	public boolean conducts() {
		return false;
	}

	@Override
	public long insert(long amount) {
		WormholeBlockEntity end = this.busy ? null : this.open(Carries.POWER);
		if (end == null || !(this.level instanceof ServerLevel serverLevel)) {
			return 0;
		}
		BlockPos exit = end.front();
		if (!PowerReach.holdsPower(serverLevel, exit)) {
			return 0;
		}
		this.busy = true;
		end.busy = true;
		try {
			return new PowerReach(exit).give(serverLevel, amount, true);
		} finally {
			this.busy = false;
			end.busy = false;
		}
	}

	// Linking

	@Override
	public String settingsType() {
		return "WORMHOLE_LINK";
	}

	@Override
	public void writeSettings(ValueOutput output) {
		output.store("from", GlobalPos.CODEC, GlobalPos.of(this.level.dimension(), this.worldPosition));
	}

	@Override
	public void readSettings(ValueInput input) {
		GlobalPos from = input.read("from", GlobalPos.CODEC).orElse(null);
		if (from != null
			&& from.dimension() == this.level.dimension()
			&& !from.pos().equals(this.worldPosition)
			&& this.level.isLoaded(from.pos())
			&& this.level.getBlockEntity(from.pos()) instanceof WormholeBlockEntity first) {
			this.unlink();
			first.unlink();
			first.other = this.worldPosition;
			this.other = first.worldPosition;
			first.entrance = true;
			this.entrance = false;
			this.carries = first.carries;
			first.setChangedQuietly();
			this.setChangedQuietly();
		}
	}

	private void unlink() {
		WormholeBlockEntity end = this.otherEnd();
		if (end != null) {
			end.other = null;
			end.setChangedQuietly();
		}
		this.other = null;
	}

	@Override
	public Component pastedText() {
		return Component.translatable(this.other == null ? "message.bigfatmod.wormhole.failed" : "message.bigfatmod.wormhole.linked");
	}

	// Screen

	@Override
	public void press(ServerPlayer player, int button) {
		WormholeBlockEntity end = this.otherEnd();
		if (button == BUTTON_SWAP) {
			this.entrance = !this.entrance;
			if (end != null) {
				end.entrance = !this.entrance;
				end.setChangedQuietly();
			}
		} else if (button >= 0 && button < Carries.values().length) {
			this.carries = Carries.values()[button];
			if (end != null) {
				end.carries = this.carries;
				end.setChangedQuietly();
			}
		}
		this.setChangedQuietly();
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.networkState().ordinal(),
			() -> this.carries.ordinal(),
			() -> this.otherEnd() == null ? 0 : 1,
			() -> this.other == null ? 0 : Math.round(Math.sqrt(this.other.distSqr(this.worldPosition))),
			() -> this.entrance ? 1 : 0,
			() -> this.otherEnd() instanceof WormholeBlockEntity end ? end.networkState().ordinal() : NetworkState.ONLINE.ordinal(),
			() -> this.other == null ? 0 : 1,
			() -> 0
		);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	public Component status() {
		return this.isOnline() ? this.otherEnd() == null ? Component.translatable("gui.bigfatmod.wormhole.alone") : this.carries.text() : super.status();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.carries = Carries.values()[Math.floorMod(input.getIntOr("carries", 0), Carries.values().length)];
		this.entrance = input.getBooleanOr("entrance", true);
		this.other = input.read("other", BlockPos.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("carries", this.carries.ordinal());
		output.putBoolean("entrance", this.entrance);
		output.storeNullable("other", BlockPos.CODEC, this.other);
	}
}
