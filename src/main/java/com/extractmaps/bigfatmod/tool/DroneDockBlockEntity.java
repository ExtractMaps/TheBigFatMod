package com.extractmaps.bigfatmod.tool;

import net.minecraft.util.Prediction;
import com.extractmaps.bigfatmod.far.FarBlockEntity;
import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.network.CableBlock;
import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The home of a drone, which puts broken cables back and keeps its owner supplied. Only one trip at a time. */
public class DroneDockBlockEntity extends FarBlockEntity {
	public static final int RANGE = 48;
	private static final int POWER_USE = 10;
	private static final int POWER_PER_TRIP = 500;
	private static final double SPEED = 0.6;
	private static final int SHORTEST_TRIP = 10;
	private static final int REST = 10;
	public static final int BUTTON_REPAIR = 0;
	public static final int BUTTON_BRING = 1;

	private boolean repairs = true;
	private boolean brings = true;
	private @Nullable UUID owner;
	private String ownerName = "";

	/** Where the drone is going, and back again. Null while it is home. */
	private @Nullable Vec3 target;
	private long started;
	private int oneWay;
	private boolean arrived;
	private ItemStack cargo = ItemStack.EMPTY;
	private @Nullable BlockPos repairPos;
	private @Nullable BlockState repairState;
	private int broken;

	public DroneDockBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.DOCK, ModBlockEntities.DRONE_DOCK, pos, state);
	}

	public void setOwner(Player player) {
		this.owner = player.getUUID();
		this.ownerName = player.getGameProfile().name();
		this.setChangedQuietly();
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	@Override
	protected void slowTick(ServerLevel level) {
		this.fly(level);
		if (this.target != null) {
			return;
		}
		Map<BlockPos, BlockState> cables = RepairMemory.cables(level);
		Network network = this.network();
		if (!this.isOnline() || network == null) {
			return;
		}
		this.broken = 0;
		BlockPos next = null;
		for (Map.Entry<BlockPos, BlockState> cable : cables.entrySet()) {
			BlockPos pos = cable.getKey();
			if (pos.closerThan(this.worldPosition, RANGE) && level.isLoaded(pos) && level.getBlockState(pos).canBeReplaced()) {
				this.broken++;
				if (next == null || pos.distSqr(this.worldPosition) < next.distSqr(this.worldPosition)) {
					next = pos;
				}
			}
		}
		if (this.repairs && next != null && this.sendToRepair(level, network, next, cables.get(next))) {
			return;
		}
		for (BlockPos pos : network.cablePlaces()) {
			if (pos.closerThan(this.worldPosition, RANGE)) {
				cables.put(pos, level.getBlockState(pos));
			}
		}
		if (this.brings && this.owner != null && level.getPlayerByUUID(this.owner) instanceof ServerPlayer player && player.isAlive() && player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) < RANGE * RANGE) {
			this.sendToPlayer(level, network, player);
		}
	}

	private static long take(Stock stock, ItemStack what, int amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long taken = stock.extract(ItemVariant.of(what), amount, transaction);
			transaction.commit();
			return taken;
		}
	}

	private boolean sendToRepair(ServerLevel level, Network network, BlockPos pos, BlockState cable) {
		ItemStack item = new ItemStack(cable.getBlock());
		if (network.storedPower() < POWER_PER_TRIP || take(network.stock(), item, 1) == 0) {
			return false;
		}
		this.repairPos = pos;
		this.repairState = cable;
		this.send(level, network, Vec3.atCenterOf(pos), item);
		return true;
	}

	private void sendToPlayer(ServerLevel level, Network network, ServerPlayer player) {
		for (ItemStack wanted : this.slots) {
			if (wanted.isEmpty()) {
				continue;
			}
			int missing = wanted.getCount() - player.getInventory().countItem(wanted.getItem());
			if (missing > 0 && network.storedPower() >= POWER_PER_TRIP) {
				long taken = take(network.stock(), wanted, missing);
				if (taken > 0) {
					this.send(level, network, player.position().add(0, 2.2, 0), wanted.copyWithCount((int)taken));
					return;
				}
			}
		}
	}

	private void send(ServerLevel level, Network network, Vec3 target, ItemStack cargo) {
		network.usePower(POWER_PER_TRIP);
		this.target = target;
		this.cargo = cargo;
		this.started = level.getGameTime();
		this.oneWay = Math.max(SHORTEST_TRIP, (int)(target.distanceTo(Vec3.atCenterOf(this.worldPosition)) / SPEED));
		this.arrived = false;
		level.playSound(null, this.worldPosition, SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.BLOCKS, 0.4F, 1.8F);
		this.sync(level);
	}

	/** Also flies home after its network stopped. */
	private void fly(ServerLevel level) {
		if (this.target == null) {
			return;
		}
		long flown = level.getGameTime() - this.started;
		if (!this.arrived && flown >= this.oneWay) {
			this.arrived = true;
			this.deliver(level);
			this.sync(level);
		}
		if (flown >= this.oneWay * 2L + REST || flown < 0) {
			this.target = null;
			this.dropCargo(level);
			this.sync(level);
		}
	}

	private void deliver(ServerLevel level) {
		if (this.repairPos != null) {
			BlockPos pos = this.repairPos;
			if (level.isLoaded(pos) && level.getBlockState(pos).canBeReplaced()) {
				level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(this.repairState.getBlock().defaultBlockState(), level, pos));
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);
				level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1.0F, 1.2F);
				this.cargo = ItemStack.EMPTY;
				Steps.finishNear(level, this.worldPosition, "far_end/repair_drone");
			}
			this.repairPos = null;
			this.repairState = null;
		} else if (this.owner != null && level.getPlayerByUUID(this.owner) instanceof ServerPlayer player && player.isAlive() && player.distanceToSqr(Vec3.atCenterOf(this.worldPosition)) < 4 * RANGE * RANGE) {
			player.getInventory().placeItemBackInInventory(this.cargo, Prediction.SERVER_ONLY);
			this.cargo = ItemStack.EMPTY;
			level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
		}
	}

	/** What it could not deliver goes back into the network, or falls out of the dock. */
	private void dropCargo(ServerLevel level) {
		if (!this.cargo.isEmpty()) {
			Stock stock = this.stock();
			if (stock != null) {
				try (Transaction transaction = Transaction.openOuter()) {
					this.cargo.shrink((int)stock.insert(ItemVariant.of(this.cargo), this.cargo.getCount(), transaction));
					transaction.commit();
				}
			}
			if (!this.cargo.isEmpty()) {
				level.addFreshEntity(new ItemEntity(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, this.cargo));
			}
			this.cargo = ItemStack.EMPTY;
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		// The items in its list were never really there.
		this.slots.clearContent();
		super.preRemoveSideEffects(pos, state);
		if (this.level instanceof ServerLevel serverLevel && !this.cargo.isEmpty()) {
			Block.popResource(serverLevel, pos, this.cargo);
			this.cargo = ItemStack.EMPTY;
		}
	}

	private void sync(ServerLevel level) {
		this.setChangedQuietly();
		level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Where the drone is, seen from the corner of the dock. */
	public Vec3 dronePlace(double now) {
		Vec3 home = new Vec3(0.5, 1.15, 0.5);
		if (this.target == null) {
			return home;
		}
		double flown = now - this.started;
		double part = flown < this.oneWay ? flown / this.oneWay : flown < this.oneWay + REST ? 1 : 1 - (flown - this.oneWay - REST) / this.oneWay;
		part = Math.clamp(part, 0, 1);
		part = part * part * (3 - 2 * part);
		Vec3 there = this.target.subtract(Vec3.atLowerCornerOf(this.worldPosition)).add(0, 0.4, 0);
		return home.lerp(there, part).add(0, Math.sin(part * Math.PI) * 1.5, 0);
	}

	public boolean isFlying() {
		return this.target != null;
	}

	@Override
	public void press(ServerPlayer player, int button) {
		if (button == BUTTON_REPAIR) {
			this.repairs = !this.repairs;
		} else if (button == BUTTON_BRING) {
			this.brings = !this.brings;
		}
		this.setChangedQuietly();
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.networkState().ordinal(), () -> this.repairs ? 1 : 0, () -> this.brings ? 1 : 0, () -> this.broken, () -> this.target == null ? 0 : this.repairPos == null ? 2 : 1
		);
	}

	@Override
	public List<Component> lines() {
		return List.of(Component.literal(this.ownerName));
	}

	@Override
	public Component status() {
		return this.isOnline() ? Component.translatable("gui.bigfatmod.dock." + (this.target == null ? "home" : "flying")) : super.status();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.repairs = input.getBooleanOr("repairs", true);
		this.brings = input.getBooleanOr("brings", true);
		this.owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		this.ownerName = input.getStringOr("owner_name", "");
		this.target = input.read("target", Vec3.CODEC).orElse(null);
		this.started = input.getLongOr("started", 0);
		this.oneWay = input.getIntOr("one_way", SHORTEST_TRIP);
		this.arrived = input.getBooleanOr("arrived", false);
		this.cargo = input.read("cargo", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		this.repairPos = input.read("repair_pos", BlockPos.CODEC).orElse(null);
		this.repairState = input.read("repair_state", BlockState.CODEC).orElse(null);
		if (this.repairState == null || !(this.repairState.getBlock() instanceof CableBlock)) {
			this.repairPos = null;
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("repairs", this.repairs);
		output.putBoolean("brings", this.brings);
		output.storeNullable("owner", UUIDUtil.CODEC, this.owner);
		output.putString("owner_name", this.ownerName);
		output.storeNullable("target", Vec3.CODEC, this.target);
		output.putLong("started", this.started);
		output.putInt("one_way", this.oneWay);
		output.putBoolean("arrived", this.arrived);
		output.store("cargo", ItemStack.OPTIONAL_CODEC, this.cargo);
		output.storeNullable("repair_pos", BlockPos.CODEC, this.repairPos);
		output.storeNullable("repair_state", BlockState.CODEC, this.repairState);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
