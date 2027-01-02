package com.extractmaps.bigfatmod.logistics;

import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.card.CardSlots;
import com.extractmaps.bigfatmod.card.Configurable;
import com.extractmaps.bigfatmod.machine.RedstoneMode;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.NetworkBlock;
import com.extractmaps.bigfatmod.network.PanelBlock;
import com.extractmaps.bigfatmod.storage.CellContents;
import com.extractmaps.bigfatmod.storage.Keys;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What importers, exporters and the other devices at the edge of a network share: a list of things, cards and redstone control. */
public abstract class LogisticsBlockEntity extends NetworkDevice implements MenuProvider, Configurable {
	public static final int MAX_PRIORITY = 99;
	protected static final int INTERVAL = 10;
	/** With nothing to do it looks less and less often. */
	private static final int SLEEPY_INTERVAL = 40;

	protected final Logistics kind;
	/** Amounts only matter to the interface. */
	protected final CellContents.@Nullable Entry[] list = new CellContents.Entry[Logistics.MAX_FILTER];
	protected final CardSlots cards;
	private RedstoneMode mode = RedstoneMode.ALWAYS;
	protected int priority;
	protected int option;
	private int waited;
	private int interval = INTERVAL;

	protected LogisticsBlockEntity(Logistics kind, BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.kind = kind;
		this.cards = new CardSlots(kind.cardSlots(), kind.cards(), this::settingsChanged);
	}

	/** One round of work. Returns whether there was something to do. */
	protected boolean work(ServerLevel level, Network network) {
		return false;
	}

	/** Called after the player changed anything. */
	protected void settingsChanged() {
		this.interval = INTERVAL;
		this.setChanged();
	}

	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		if (++this.waited < this.interval) {
			return;
		}

		this.waited = 0;
		boolean worked = this.mode().allows(level.hasNeighborSignal(this.worldPosition)) && this.work(level, network);
		this.interval = worked ? this.workInterval() : Math.min(SLEEPY_INTERVAL, this.interval * 2);
	}

	protected int workInterval() {
		return INTERVAL;
	}

	/** A card is needed to listen to redstone. */
	protected RedstoneMode mode() {
		return this.cards.has(Card.REDSTONE) ? this.mode : RedstoneMode.ALWAYS;
	}

	/** How many entries of the list count. */
	public int listSize() {
		return this.kind.filter() + this.cards.count(Card.FILTER_SIZE) * 9;
	}

	protected List<TransferVariant<?>> listed() {
		List<TransferVariant<?>> keys = new ArrayList<>();
		for (int i = 0; i < this.listSize(); i++) {
			if (this.list[i] != null) {
				keys.add(this.list[i].key());
			}
		}

		return keys;
	}

	protected boolean lists(TransferVariant<?> key) {
		boolean anyState = this.cards.has(Card.MATCH_ANY);
		for (int i = 0; i < this.listSize(); i++) {
			if (this.list[i] != null && Keys.same(this.list[i].key(), key, anyState)) {
				return true;
			}
		}

		return false;
	}

	/** Without anything on the list, everything is fine. */
	protected boolean allows(TransferVariant<?> key) {
		return this.listed().isEmpty() || this.lists(key) != this.cards.has(Card.INVERT);
	}

	protected Direction front() {
		BlockState state = this.getBlockState();
		return state.getValue(state.getBlock() instanceof PanelBlock ? PanelBlock.FACING : NetworkBlock.FACING);
	}

	public BlockPos target() {
		return this.worldPosition.relative(this.front());
	}

	protected @Nullable Storage<ItemVariant> targetItems() {
		return this.level.isLoaded(this.target()) ? ItemStorage.SIDED.find(this.level, this.target(), this.front().getOpposite()) : null;
	}

	protected @Nullable Storage<FluidVariant> targetFluids() {
		return this.level.isLoaded(this.target()) ? FluidStorage.SIDED.find(this.level, this.target(), this.front().getOpposite()) : null;
	}

	// For the screen.

	void nextMode() {
		this.mode = this.mode.next();
		this.settingsChanged();
	}

	void nextOption() {
		this.option = (this.option + 1) % this.kind.options();
		this.settingsChanged();
	}

	void setPriority(long priority) {
		this.priority = (int)Math.clamp(priority, -MAX_PRIORITY, MAX_PRIORITY);
		this.settingsChanged();
	}

	void setLimit(long limit) {
	}

	void setEntry(int index, CellContents.@Nullable Entry entry) {
		this.list[index] = entry;
		this.settingsChanged();
	}

	void switchPower() {
	}

	/** One of the numbers that the screen shows. */
	protected long number(LogisticsMenu.Value value) {
		return switch (value) {
			case MODE -> this.mode.ordinal();
			case OPTION -> this.option;
			case PRIORITY -> this.priority;
			case STATE -> this.networkState().ordinal();
			case LIMIT, AMOUNT, POWER, SIGNAL -> 0;
		};
	}

	@Override
	public Component getDisplayName() {
		return com.extractmaps.bigfatmod.tool.NamePlateItem.nameOf(this);
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new LogisticsMenu(this.kind, containerId, inventory, this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.cards);
		}
	}

	@Override
	public String settingsType() {
		return this.kind.name();
	}

	@Override
	public void writeSettings(ValueOutput output) {
		output.putInt("redstone_mode", this.mode.ordinal());
		output.putInt("priority", this.priority);
		output.putInt("option", this.option);
		for (int i = 0; i < this.list.length; i++) {
			output.storeNullable("list_" + i, CellContents.Entry.CODEC, this.list[i]);
		}
	}

	@Override
	public void readSettings(ValueInput input) {
		this.loadSettings(input);
		this.settingsChanged();
	}

	protected void loadSettings(ValueInput input) {
		this.mode = RedstoneMode.values()[Math.floorMod(input.getIntOr("redstone_mode", 0), RedstoneMode.values().length)];
		this.priority = input.getIntOr("priority", 0);
		this.option = Math.floorMod(input.getIntOr("option", 0), this.kind.options());
		for (int i = 0; i < this.list.length; i++) {
			this.list[i] = input.read("list_" + i, CellContents.Entry.CODEC).orElse(null);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.loadSettings(input);
		this.cards.load(input);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.writeSettings(output);
		this.cards.write(output);
	}
}
