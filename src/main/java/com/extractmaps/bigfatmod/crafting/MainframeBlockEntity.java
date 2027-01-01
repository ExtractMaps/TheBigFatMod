package com.extractmaps.bigfatmod.crafting;

import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.extractmaps.bigfatmod.storage.Keys;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import com.extractmaps.bigfatmod.storage.Stock;
import com.extractmaps.bigfatmod.logistics.Ghosts;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Runs one order at a time. In a finished box only one block does that, and the others add their memory and processors to it. */
public class MainframeBlockEntity extends NetworkDevice implements MenuProvider {
	/** Who may give it orders. */
	public enum Use {
		BOTH,
		PLAYERS,
		AUTOMATION;

		public boolean allows(boolean player) {
			return this == BOTH || player == (this == PLAYERS);
		}
	}

	/** So that results reach the job before they reach any cell. */
	private static final int FIRST = Integer.MAX_VALUE;
	private static final int DELIVERY_INTERVAL = 10;
	/** While every machine is busy, it asks less often. */
	private static final int STUCK_INTERVAL = 4;
	private static final int LARGE_JOB = 1000;
	private static final int POWER_PER_CRAFT = 10;

	private @Nullable MainframeBlockEntity main;
	private long memory;
	private int processors;
	private @Nullable CraftingJob job;
	private Use use = Use.BOTH;
	private final Results results = new Results();
	private boolean delivering;
	private int wait;
	/** What a monitor shows. */
	private @Nullable Entry shownGoal;
	private int shownPercent;

	public MainframeBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MAINFRAME, pos, state);
	}

	// Finding the box.

	/** Called whenever the network changes, before it gives out channels. */
	public static void form(ServerLevel level, List<NetworkDevice> devices) {
		Map<BlockPos, MainframeBlockEntity> all = new LinkedHashMap<>();
		for (NetworkDevice device : devices) {
			if (device instanceof MainframeBlockEntity mainframe) {
				all.put(mainframe.worldPosition, mainframe);
			}
		}

		Set<BlockPos> seen = new HashSet<>();
		for (BlockPos start : all.keySet()) {
			if (seen.contains(start)) {
				continue;
			}

			List<MainframeBlockEntity> group = new ArrayList<>();
			ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
			seen.add(start);
			BlockPos min = start;
			BlockPos max = start;
			while (!open.isEmpty()) {
				BlockPos pos = open.poll();
				group.add(all.get(pos));
				min = BlockPos.min(min, pos);
				max = BlockPos.max(max, pos);
				for (Direction side : Direction.values()) {
					BlockPos next = pos.relative(side);
					if (all.containsKey(next) && seen.add(next)) {
						open.add(next);
					}
				}
			}

			long volume = (long)(max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
			long memory = group.stream().mapToLong(part -> part.block().memory()).sum();
			MainframeBlockEntity main = volume == group.size() && memory > 0 ? all.get(min) : null;
			for (MainframeBlockEntity part : group) {
				part.join(level, main);
			}

			if (main != null) {
				main.memory = memory;
				main.processors = group.stream().mapToInt(part -> part.block().processors()).sum();
			}
		}
	}

	private void join(ServerLevel level, @Nullable MainframeBlockEntity main) {
		this.main = main;
		if (main != null && main != this && this.job != null && main.job == null) {
			main.job = this.job;
			main.use = this.use;
			this.job = null;
			this.setChangedQuietly();
			main.setChangedQuietly();
		}

		BlockState state = this.getBlockState();
		if (state.getValue(MainframeBlock.FORMED) != (main != null)) {
			level.setBlock(this.worldPosition, state.setValue(MainframeBlock.FORMED, main != null), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			if (main == this) {
				Steps.finishNear(level, this.worldPosition, "autocrafting/mainframe");
			}
		}
	}

	private MainframeBlock block() {
		return (MainframeBlock)this.getBlockState().getBlock();
	}

	public @Nullable MainframeBlockEntity main() {
		return this.main == null || this.main.isRemoved() ? null : this.main;
	}

	public boolean isMain() {
		return this.main == this;
	}

	// What it can do.

	public long memory() {
		return this.memory;
	}

	public Use use() {
		return this.use;
	}

	void nextUse() {
		this.use = Use.values()[(this.use.ordinal() + 1) % Use.values().length];
		this.setChanged();
	}

	public boolean isFree() {
		return this.isMain() && this.job == null;
	}

	public boolean makes(TransferVariant<?> key) {
		return this.job != null && this.job.goal.key().equals(key);
	}

	public Set<TransferVariant<?>> awaited() {
		return this.job == null ? Set.of() : this.job.awaits.keySet();
	}

	public MainframeInfo info() {
		CraftingJob job = this.job;
		return new MainframeInfo(
			this.worldPosition, this.memory, this.processors, this.use.ordinal(), Optional.ofNullable(job).map(j -> j.goal), job == null ? 0 : job.sent, job == null ? 0 : job.total,
			job == null ? -1 : job.secondsLeft()
		);
	}

	@Override
	public int powerUse() {
		return 2;
	}

	/** The whole box needs one. */
	@Override
	public boolean usesChannel() {
		return this.isMain();
	}

	@Override
	protected List<NetworkStock.Source> cells() {
		return this.isMain() ? List.of(new NetworkStock.Source(this.results, FIRST)) : List.of();
	}

	// Working.

	/** Takes everything the plan needs out of the network. Returns whether it was all there. */
	boolean start(CraftingPlan plan, Stock stock, @Nullable ServerPlayer player) {
		try (Transaction transaction = Transaction.openOuter()) {
			for (Map.Entry<TransferVariant<?>, Long> entry : plan.taken().entrySet()) {
				if (stock.extract(entry.getKey(), entry.getValue(), transaction) < entry.getValue()) {
					return false;
				}
			}

			transaction.commit();
		}

		this.job = new CraftingJob(plan, Optional.ofNullable(player).map(ServerPlayer::getUUID));
		this.setChangedQuietly();
		return true;
	}

	/** What it holds goes back. Fabricators finish what they have, and what is in machines stays there. */
	public void cancel() {
		if (this.job != null) {
			this.job.cancelled = true;
			this.job.steps.clear();
			this.job.awaits.clear();
			this.setChangedQuietly();
		}
	}

	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		CraftingJob job = this.job;
		if (job == null || !this.isMain()) {
			return;
		}

		job.ticks++;
		if (--this.wait <= 0) {
			this.wait = this.sendOut(level, network, job) ? 1 : STUCK_INTERVAL;
		}

		boolean done = job.isDone();
		if (done || job.ticks % DELIVERY_INTERVAL == 0) {
			this.deliver(network.stock(), job, done);
			this.setChangedQuietly();
		}

		if (done && job.has.isEmpty()) {
			this.job = null;
			this.finish(level, job);
		}
	}

	private boolean sendOut(ServerLevel level, Network network, CraftingJob job) {
		int sends = 1 + this.processors;
		boolean sent = false;
		for (CraftingJob.Step step : job.steps) {
			while (sends > 0 && step.left > 0 && job.hasFor(step) && network.storedPower() >= POWER_PER_CRAFT && this.sendOne(level, network, step)) {
				network.usePower(POWER_PER_CRAFT);
				job.sent(step);
				sends--;
				sent = true;
			}
		}

		return sent;
	}

	private boolean sendOne(ServerLevel level, Network network, CraftingJob.Step step) {
		List<DispatcherBlockEntity> places = network.crafting().places(step.blueprint);
		// Each time another one starts, so that all of them get work.
		int first = places.isEmpty() ? 0 : (int)(step.left % places.size());
		for (int i = 0; i < places.size(); i++) {
			if (places.get((first + i) % places.size()).send(level, step.blueprint)) {
				return true;
			}
		}

		return false;
	}

	/** @param all whether leftovers go too. Before the end, only what was ordered does */
	private void deliver(Stock stock, CraftingJob job, boolean all) {
		for (TransferVariant<?> key : List.copyOf(job.has.keySet())) {
			if (all || key.equals(job.goal.key()) && job.steps.stream().allMatch(step -> step.left == 0 || !step.needs.containsKey(key))) {
				this.delivering = true;
				try (Transaction transaction = Transaction.openOuter()) {
					long moved = stock.insert(key, job.has.get(key), transaction);
					transaction.commit();
					if (moved > 0) {
						CraftingJob.add(job.has, key, -moved);
					}
				} finally {
					this.delivering = false;
				}
			}
		}
	}

	private void finish(ServerLevel level, CraftingJob job) {
		this.setChangedQuietly();
		if (job.cancelled) {
			return;
		}

		ServerPlayer player = job.player.map((UUID id) -> level.getServer().getPlayerList().getPlayer(id)).orElse(null);
		if (player != null) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.job_done", Ghosts.units(job.goal), Keys.name(job.goal.key())));
			Steps.finish(player, "autocrafting/order");
			if (job.goal.key() instanceof ItemVariant item && List.of(ModItems.SIGNAL_CHIP, ModItems.MEMORY_CHIP, ModItems.QUANTUM_CHIP).contains(item.getItem())) {
				Steps.finish(player, "autocrafting/chip");
			}

			if (job.total >= LARGE_JOB) {
				Steps.finish(player, "autocrafting/large_order");
			}
		} else if (job.player.isEmpty()) {
			Steps.finishNear(level, this.worldPosition, "autocrafting/in_stock");
		}
	}

	/** What the machines give back. It never has anything to take, so nobody sees it in a terminal. */
	private class Results extends SnapshotParticipant<List<Map<TransferVariant<?>, Long>>> implements Stock {
		@Override
		public Map<TransferVariant<?>, Long> amounts() {
			return Map.of();
		}

		@Override
		public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
			CraftingJob job = MainframeBlockEntity.this.job;
			long moved = job == null || MainframeBlockEntity.this.delivering ? 0 : Math.min(amount, job.awaits.getOrDefault(key, 0L));
			if (moved > 0) {
				this.updateSnapshots(transaction);
				CraftingJob.add(job.awaits, key, -moved);
				CraftingJob.add(job.has, key, moved);
			}

			return moved;
		}

		@Override
		public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
			return 0;
		}

		@Override
		public void watch(Consumer<TransferVariant<?>> watcher) {
		}

		@Override
		public void unwatch(Consumer<TransferVariant<?>> watcher) {
		}

		@Override
		protected List<Map<TransferVariant<?>, Long>> createSnapshot() {
			CraftingJob job = MainframeBlockEntity.this.job;
			return List.of(new LinkedHashMap<>(job.has), new LinkedHashMap<>(job.awaits));
		}

		@Override
		protected void readSnapshot(List<Map<TransferVariant<?>, Long>> snapshot) {
			MainframeBlockEntity.this.job.has = snapshot.get(0);
			MainframeBlockEntity.this.job.awaits = snapshot.get(1);
		}

		@Override
		protected void onFinalCommit() {
			MainframeBlockEntity.this.setChangedQuietly();
		}
	}

	// The monitor.

	@Override
	protected void slowTick(ServerLevel level) {
		if (!this.getBlockState().is(ModBlocks.MAINFRAME_MONITOR)) {
			return;
		}

		MainframeBlockEntity main = this.main();
		CraftingJob job = main == null || !this.isOnline() ? null : main.job;
		Entry goal = job == null ? null : job.goal;
		int percent = job == null ? 0 : (int)(job.sent * 100 / Math.max(1, job.total));
		if (!java.util.Objects.equals(goal, this.shownGoal) || percent != this.shownPercent) {
			this.shownGoal = goal;
			this.shownPercent = percent;
			level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	public @Nullable Entry shownGoal() {
		return this.shownGoal;
	}

	public int shownPercent() {
		return this.shownPercent;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Players only get what a monitor shows, because a job can be long. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = this.saveCustomOnly(registries);
		tag.remove("job");
		return tag;
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("gui.bigfatmod.mainframe");
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new MainframeMenu(containerId, this);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.job == null || this.level == null) {
			return;
		}

		// The items stay in the world, and fluids are lost.
		new HashMap<>(this.job.has).forEach((key, amount) -> {
			if (key instanceof ItemVariant item) {
				for (long left = amount; left > 0; left -= item.toStack().getMaxStackSize()) {
					Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), item.toStack((int)Math.min(left, item.toStack().getMaxStackSize())));
				}
			}
		});
		this.job = null;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.job = input.read("job", CraftingJob.CODEC).orElse(null);
		this.use = Use.values()[Math.floorMod(input.getIntOr("use", 0), Use.values().length)];
		this.shownGoal = input.read("shown_goal", Entry.CODEC).orElse(null);
		this.shownPercent = input.getIntOr("shown_percent", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("job", CraftingJob.CODEC, this.job);
		output.putInt("use", this.use.ordinal());
		output.storeNullable("shown_goal", Entry.CODEC, this.shownGoal);
		output.putInt("shown_percent", this.shownPercent);
	}
}
