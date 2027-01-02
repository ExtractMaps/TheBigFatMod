package com.extractmaps.bigfatmod.network;

import net.minecraft.world.level.Level;
import com.extractmaps.bigfatmod.far.WormholeBlockEntity;
import com.extractmaps.bigfatmod.crafting.Crafting;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Everything that is joined by cables and by touching. It never changes: when a part does, the manager throws it away and searches again. */
public final class Network {
	/** How many devices work without a core. */
	public static final int CHANNELS_WITHOUT_CORE = 8;
	public static final int MAX_CORE_SIZE = 7;
	private static final int DEVICE_CHANNELS = 8;
	private static final int CORE_BLOCK_POWER_USE = 3;
	/** How much power a gate moves at once, twice a second. */
	private static final long MAX_SHARED_POWER = 20_000;
	private static final int SLOW_INTERVAL = 10;
	/** After a power cut it waits for this many ticks of power, or it would flicker. */
	private static final int TICKS_TO_RESTART = 20;

	private final ServerLevel level;
	/** Every part, with the one it was reached from. That is towards the core if there is one. */
	private final Map<BlockPos, @Nullable BlockPos> parts;
	private final Set<Long> chunks;
	private final List<NetworkDevice> devices = new ArrayList<>();
	private final List<PowerInletBlockEntity> inlets = new ArrayList<>();
	private final Set<BlockPos> cores = new HashSet<>();
	private final Map<BlockPos, Integer> load = new HashMap<>();
	private final Set<NetworkDevice> withoutChannel = new HashSet<>();
	private NetworkState problem = NetworkState.ONLINE;
	private boolean complete;
	private int channelsUsed;
	private boolean powered;
	private int powerUse;
	private long powerIn;
	private final Crafting crafting = new Crafting(this);
	private @Nullable NetworkStock stock;
	private @Nullable NetworkStock ownStock;
	private boolean closed;

	private Network(ServerLevel level, Map<BlockPos, @Nullable BlockPos> parts, Set<Long> chunks) {
		this.level = level;
		this.parts = parts;
		this.chunks = chunks;
	}

	static boolean isPart(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}

		Block block = level.getBlockState(pos).getBlock();
		return block instanceof NetworkPart || block instanceof CableBlock cable && cable.kind() != CableBlock.Kind.LINK;
	}

	/** Whether a block belongs to networks at all. Works on both sides. */
	public static boolean isPartOfAny(Level level, BlockPos pos) {
		Block block = level.getBlockState(pos).getBlock();
		return block instanceof NetworkPart || block instanceof CableBlock cable && cable.kind() != CableBlock.Kind.LINK;
	}

	private static boolean goesThrough(BlockState state, Direction side) {
		return switch (state.getBlock()) {
			case CableBlock cable -> cable.kind() != CableBlock.Kind.LINK && cable.isOn(state) && state.getValue(CableBlock.SIDES.get(side));
			case NetworkPart part -> part.joinsNetwork(state, side);
			default -> false;
		};
	}

	static Network search(ServerLevel level, BlockPos start) {
		Network network = spread(level, List.of(start));
		List<BlockPos> cores = network.parts.keySet().stream().filter(pos -> level.getBlockState(pos).getBlock() instanceof NexusCoreBlock).toList();
		// The second time starts at the core, so that every device finds the shortest way there.
		return cores.isEmpty() ? network : spread(level, cores);
	}

	private static Network spread(ServerLevel level, List<BlockPos> starts) {
		Map<BlockPos, @Nullable BlockPos> found = new LinkedHashMap<>();
		Set<Long> chunks = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>(starts);
		starts.forEach(pos -> found.put(pos, null));
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			BlockState state = level.getBlockState(pos);
			chunks.add(ChunkPos.pack(pos));
			for (Direction way : Direction.values()) {
				Direction side = way;
				if (!goesThrough(state, side)) {
					continue;
				}

				BlockPos next = pos.relative(side);
				WormholeBlockEntity end = level.isLoaded(next) ? WormholeBlockEntity.channelsThrough(level, next, side) : null;
				if (end != null) {
					chunks.add(ChunkPos.pack(end.getBlockPos()));
					side = end.exitSide();
					next = end.exit();
				}
				if (!level.isLoaded(next)) {
					// Searched again once that chunk is there.
					chunks.add(ChunkPos.pack(next));
				} else if (!found.containsKey(next) && goesThrough(level.getBlockState(next), side.getOpposite())) {
					found.put(next, pos);
					open.add(next);
				}
			}
		}

		return new Network(level, found, chunks);
	}

	/** Gives out the channels, and tells every part. */
	void start() {
		for (BlockPos pos : this.parts.keySet()) {
			if (this.level.getBlockState(pos).getBlock() instanceof NexusCoreBlock) {
				this.cores.add(pos);
			} else if (this.level.getBlockEntity(pos) instanceof NetworkDevice device) {
				this.devices.add(device);
				if (device instanceof PowerInletBlockEntity inlet) {
					this.inlets.add(inlet);
				}
			}
		}

		this.checkCore();
		MainframeBlockEntity.form(this.level, this.devices);
		this.giveChannels();
		this.countPowerUse();
		this.powered = this.storedPower() >= this.powerUse;
		this.updateParts();
	}

	private void checkCore() {
		if (this.cores.isEmpty()) {
			return;
		}

		Set<BlockPos> together = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(this.cores.iterator().next()));
		BlockPos min = open.peek();
		BlockPos max = min;
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			if (together.add(pos)) {
				min = BlockPos.min(min, pos);
				max = BlockPos.max(max, pos);
				for (Direction side : Direction.values()) {
					if (this.cores.contains(pos.relative(side))) {
						open.add(pos.relative(side));
					}
				}
			}
		}

		int width = max.getX() - min.getX() + 1;
		int height = max.getY() - min.getY() + 1;
		int depth = max.getZ() - min.getZ() + 1;
		if (together.size() < this.cores.size()) {
			this.problem = NetworkState.TWO_CORES;
		} else if (Math.max(width, Math.max(height, depth)) > MAX_CORE_SIZE) {
			this.problem = NetworkState.CORE_TOO_BIG;
		}

		this.complete = this.problem == NetworkState.ONLINE
			&& width == height && height == depth && width >= 3 && width % 2 == 1 && together.size() == width * height * depth;
	}

	private void giveChannels() {
		ChannelRule rule = this.level.getGameRules().get(ChannelRule.RULE);
		List<NetworkDevice> waiting = this.devices.stream().filter(NetworkDevice::usesChannel).toList();
		if (this.cores.isEmpty()) {
			this.channelsUsed = waiting.size();
			if (waiting.size() > rule.channels(CHANNELS_WITHOUT_CORE)) {
				this.problem = NetworkState.NEEDS_CORE;
			}
		}

		for (NetworkDevice device : waiting) {
			List<BlockPos> way = new ArrayList<>();
			for (BlockPos pos = device.getBlockPos(); pos != null && !this.cores.contains(pos); pos = this.parts.get(pos)) {
				way.add(pos);
			}

			if (this.cores.isEmpty() || way.stream().allMatch(pos -> this.load.getOrDefault(pos, 0) < rule.channels(this.channelsAt(pos)))) {
				way.forEach(pos -> this.load.merge(pos, 1, Integer::sum));
				if (!this.cores.isEmpty()) {
					this.channelsUsed++;
				}
			} else {
				this.withoutChannel.add(device);
			}
		}
	}

	private int channelsAt(BlockPos pos) {
		return this.level.getBlockState(pos).getBlock() instanceof CableBlock cable ? cable.kind().channels() : DEVICE_CHANNELS;
	}

	private void countPowerUse() {
		this.powerUse = this.cores.size() * CORE_BLOCK_POWER_USE;
		for (NetworkDevice device : this.devices) {
			if (!this.withoutChannel.contains(device)) {
				this.powerUse += device.powerUse();
			}
		}
	}

	/** Sets what every block looks like. None of this changes the network. */
	private void updateParts() {
		boolean works = this.state() == NetworkState.ONLINE;
		for (NetworkDevice device : this.devices) {
			device.setNetworkState(works && this.withoutChannel.contains(device) ? NetworkState.NO_CHANNEL : this.state());
		}

		BlockPos finished = null;
		for (BlockPos pos : this.parts.keySet()) {
			BlockState before = this.level.getBlockState(pos);
			BlockState after = before;
			if (before.getBlock() instanceof NexusCoreBlock) {
				finished = this.complete && !before.getValue(NexusCoreBlock.COMPLETE) ? pos : finished;
				after = before.setValue(NexusCoreBlock.COMPLETE, this.complete).setValue(NexusCoreBlock.LIT, works);
			} else if (before.hasProperty(CableBlock.LOAD)) {
				int lights = works ? Math.min(4, Math.ceilDiv(this.load.getOrDefault(pos, 0) * 4, this.channelsAt(pos))) : 0;
				after = before.setValue(CableBlock.LOAD, lights);
			}

			if (after != before) {
				this.level.setBlock(pos, after, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}

		if (finished != null) {
			Steps.finishNear(this.level, finished, "network/large_core");
		}

		this.cellsChanged();
		this.crafting.blueprintsChanged();
	}

	void tick() {
		long now = this.level.getGameTime();
		if (now % SLOW_INTERVAL == 0) {
			this.devices.forEach(device -> device.slowTick(this.level));
			this.countPowerUse();
			this.powerIn = this.inlets.stream().mapToLong(PowerInletBlockEntity::takeReceived).sum() / SLOW_INTERVAL;
		}

		boolean enough = this.storedPower() >= (long)this.powerUse * (this.powered ? 1 : TICKS_TO_RESTART);
		if (enough) {
			this.takePower(this.powerUse);
		}

		if (enough != this.powered) {
			this.powered = enough;
			this.updateParts();
		}

		if (this.state() == NetworkState.ONLINE) {
			for (NetworkDevice device : this.devices) {
				if (!this.closed && device.isOnline()) {
					device.onlineTick(this.level, this);
				}
			}
		}
	}

	private void takePower(long amount) {
		long left = amount;
		for (PowerInletBlockEntity inlet : this.inlets) {
			left -= inlet.take(left);
		}
	}

	/** Power for a single job, such as moving items. Takes all of it or nothing. */
	public boolean usePower(long amount) {
		if (this.storedPower() < amount) {
			return false;
		}

		this.takePower(amount);
		return true;
	}

	/** Everything in the cells of devices that work. */
	public NetworkStock stock() {
		if (this.stock == null) {
			this.stock = new NetworkStock(this.devices.stream().filter(NetworkDevice::isOnline).flatMap(device -> device.cells().stream()).toList());
		}

		return this.stock;
	}

	/** The same without what other networks share with this one. */
	public NetworkStock ownStock() {
		if (this.ownStock == null) {
			this.ownStock = new NetworkStock(
				this.devices.stream().filter(device -> device.isOnline() && !device.sharesOtherNetwork()).flatMap(device -> device.cells().stream()).toList()
			);
		}
		return this.ownStock;
	}

	/** Takes power from another network, for a gate between the two. */
	public void sharePower(Network other) {
		long difference = other.storedPower() - this.storedPower();
		long amount = Math.min(Math.min(difference / 2, MAX_SHARED_POWER), this.powerCapacity() - this.storedPower());
		if (amount > 0 && other.usePower(amount)) {
			for (PowerInletBlockEntity inlet : this.inlets) {
				amount -= inlet.insert(amount);
			}
		}
	}

	public Crafting crafting() {
		return this.crafting;
	}

	/** Only what another network shares with this one is different now. */
	public void sharedCellsChanged() {
		if (this.stock != null) {
			this.stock.close();
			this.stock = null;
		}
	}

	void cellsChanged() {
		this.sharedCellsChanged();
		if (this.ownStock != null) {
			this.ownStock.close();
			this.ownStock = null;
		}
	}

	void close() {
		this.closed = true;
		this.cellsChanged();
	}

	public NetworkState state() {
		return this.problem != NetworkState.ONLINE ? this.problem : this.powered ? NetworkState.ONLINE : NetworkState.NO_POWER;
	}

	Set<BlockPos> parts() {
		return this.parts.keySet();
	}

	/** Where to search after this is gone. Cables without any device do nothing, except for showing that they do nothing. */
	List<BlockPos> startingPoints() {
		List<BlockPos> places = new ArrayList<>(this.cores);
		this.devices.forEach(device -> places.add(device.getBlockPos()));
		this.load.keySet().stream().filter(pos -> this.load.get(pos) > 0).forEach(places::add);
		return places;
	}

	/** Where its cables are, without the links that only carry power. */
	public List<BlockPos> cablePlaces() {
		return this.parts.keySet().stream().filter(pos -> this.level.getBlockState(pos).getBlock() instanceof CableBlock).toList();
	}

	public Set<Long> chunks() {
		return this.chunks;
	}

	public List<NetworkDevice> devices() {
		return this.devices;
	}

	public int coreBlocks() {
		return this.cores.size();
	}

	public boolean isCoreComplete() {
		return this.complete;
	}

	public int channelsUsed() {
		return this.channelsUsed;
	}

	public int powerUse() {
		return this.powerUse;
	}

	public long powerIn() {
		return this.powerIn;
	}

	public long storedPower() {
		return this.inlets.stream().mapToLong(PowerInletBlockEntity::stored).sum();
	}

	public long powerCapacity() {
		return this.inlets.stream().mapToLong(PowerInletBlockEntity::capacity).sum();
	}
}
