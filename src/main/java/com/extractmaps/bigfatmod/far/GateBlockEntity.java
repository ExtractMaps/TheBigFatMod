package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.NetworkStock;
import com.extractmaps.bigfatmod.storage.Stock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One block of a gate's ring. The lowest corner is its heart, which does all of the work for the others.
 *
 * <p>Both networks see everything that the other one stores, and share their power. Each keeps its own channels and crafting.
 */
public class GateBlockEntity extends FarBlockEntity {
	public static final int SIZE = 5;
	private static final String LINK = "gate";
	private static final int POWER_USE = 2;
	private static final int OPEN_POWER_USE = 200;
	public static final int BUTTON_WALK = 0;

	/** The lowest corner, and the direction in which it is wide. */
	private record Ring(BlockPos corner, Direction.Axis axis) {
		BlockPos at(int across, int up) {
			return this.corner.relative(this.axis, across).above(up);
		}

		boolean isWhole(Level level) {
			for (int across = 0; across < SIZE; across++) {
				for (int up = 0; up < SIZE; up++) {
					if (isEdge(across, up) && !(level.isLoaded(this.at(across, up)) && level.getBlockState(this.at(across, up)).is(ModBlocks.QUANTUM_GATE))) {
						return false;
					}
				}
			}
			return true;
		}

		static boolean isEdge(int across, int up) {
			return across == 0 || up == 0 || across == SIZE - 1 || up == SIZE - 1;
		}
	}

	private @Nullable Ring ring;
	private boolean open;
	private boolean blocked;
	private boolean walkThrough = true;
	private @Nullable FarStock shared;

	public GateBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.GATE, ModBlockEntities.QUANTUM_GATE, pos, state);
	}

	private @Nullable Ring findRing() {
		if (this.ring != null && this.ring.isWhole(this.level)) {
			return this.ring;
		}
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			for (int across = 0; across < SIZE; across++) {
				for (int up = 0; up < SIZE; up++) {
					if (Ring.isEdge(across, up)) {
						Ring ring = new Ring(this.worldPosition.relative(axis, -across).below(up), axis);
						if (ring.isWhole(this.level)) {
							return ring;
						}
					}
				}
			}
		}
		return null;
	}

	/** The one that does the work, which is this one while there is no whole ring. */
	public GateBlockEntity heart() {
		return this.ring != null && this.level.getBlockEntity(this.ring.corner) instanceof GateBlockEntity heart ? heart : this;
	}

	private boolean isHeart() {
		return this.ring != null && this.ring.corner.equals(this.worldPosition);
	}

	@Override
	public boolean usesChannel() {
		return this.ring == null || this.isHeart();
	}

	@Override
	public int powerUse() {
		return this.isHeart() ? this.open ? OPEN_POWER_USE : POWER_USE : 0;
	}

	private GlobalPos place() {
		return GlobalPos.of(this.level.dimension(), this.worldPosition);
	}

	private FarLinks.@Nullable End otherEnd() {
		Long link = this.slots.getItem(0).get(ModComponents.LINK);
		return link == null || !(this.level instanceof ServerLevel serverLevel) ? null : FarLinks.of(serverLevel.getServer()).other(LINK, link, this.place());
	}

	/** Null while the other side is not loaded. */
	private @Nullable GateBlockEntity otherGate() {
		FarLinks.End end = this.otherEnd();
		ServerLevel level = end == null ? null : ((ServerLevel)this.level).getServer().getLevel(end.place().dimension());
		return level != null && level.isLoaded(end.place().pos()) && level.getBlockEntity(end.place().pos()) instanceof GateBlockEntity gate ? gate : null;
	}

	@Override
	protected void slowTick(ServerLevel level) {
		Ring before = this.ring;
		this.ring = this.findRing();
		if (this.ring != before && (this.ring == null || !this.ring.equals(before))) {
			com.extractmaps.bigfatmod.network.NetworkManager.of(level).changed(this.worldPosition);
			return;
		}
		if (!this.isHeart()) {
			if (this.ring != null && !this.slots.isEmpty()) {
				// It was put in before the ring was whole.
				GateBlockEntity heart = this.heart();
				if (heart != this && heart.slots.isEmpty()) {
					heart.slots.setItem(0, this.slots.removeItem(0, 1));
				}
			}
			this.close(level);
			return;
		}
		FarLinks links = FarLinks.of(level.getServer());
		Long link = this.slots.getItem(0).get(ModComponents.LINK);
		if (link == null) {
			links.remove(LINK, this.place());
		} else {
			links.add(new FarLinks.End(LINK, link, this.place(), this.ring.axis));
		}
		this.blocked = !this.isFree(level);
		boolean opens = this.isOnline() && !this.blocked && this.otherEnd() != null;
		if (opens && !this.open) {
			level.playSound(null, this.ring.at(2, 2), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.4F);
			Steps.finishNear(level, this.worldPosition, "far_end/quantum_gate");
		}
		if (opens) {
			this.open = true;
			this.fill(level);
			this.share();
		} else {
			this.close(level);
		}
	}

	private boolean isFree(ServerLevel level) {
		for (int i = 0; i < 9; i++) {
			BlockState state = level.getBlockState(this.ring.at(1 + i % 3, 1 + i / 3));
			if (!state.isAir() && !state.is(ModBlocks.GATE_SURFACE)) {
				return false;
			}
		}
		return true;
	}

	private void fill(ServerLevel level) {
		BlockState surface = ModBlocks.GATE_SURFACE.defaultBlockState().setValue(GateSurfaceBlock.AXIS, this.ring.axis);
		for (int i = 0; i < 9; i++) {
			BlockPos pos = this.ring.at(1 + i % 3, 1 + i / 3);
			if (level.getBlockState(pos) != surface) {
				level.setBlock(pos, surface, Block.UPDATE_CLIENTS);
			}
		}
	}

	private void close(ServerLevel level) {
		if (this.shared != null) {
			this.shared = null;
			this.forgetStock();
		}
		if (this.open) {
			this.open = false;
			if (this.ring != null) {
				for (int i = 0; i < 9; i++) {
					BlockPos pos = this.ring.at(1 + i % 3, 1 + i / 3);
					if (level.getBlockState(pos).is(ModBlocks.GATE_SURFACE)) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					}
				}
			}
		}
	}

	// Two networks

	@Override
	public boolean sharesOtherNetwork() {
		return true;
	}

	/** The other network while both sides are open. */
	private @Nullable Network otherNetwork() {
		GateBlockEntity other = this.open ? this.otherGate() : null;
		Network network = other != null && other.open && other.isOnline() ? other.network() : null;
		return network == this.network() ? null : network;
	}

	private void share() {
		Network other = this.otherNetwork();
		if (other != null) {
			this.network().sharePower(other);
		}
		this.checkStock(other);
	}

	/** What this network stores itself stays valid. Otherwise two gates would make each other start again for ever. */
	private void forgetStock() {
		if (this.network() != null) {
			this.network().sharedCellsChanged();
		}
	}

	private void checkStock(@Nullable Network other) {
		NetworkStock now = other == null ? null : other.ownStock();
		if (now != (this.shared == null ? null : this.shared.stock)) {
			this.shared = now == null ? null : new FarStock(now);
			this.forgetStock();
		}
	}

	/** The other side can change its cells at any time. */
	@Override
	protected void onlineTick(ServerLevel level, Network network) {
		if (this.open && this.shared != null) {
			this.checkStock(this.otherNetwork());
		}
	}

	@Override
	protected List<NetworkStock.Source> cells() {
		// Fills up last, so that things stay at home while there is room.
		return this.shared == null ? List.of() : List.of(new NetworkStock.Source(this.shared, -1000));
	}

	/** What the other network stores. */
	private class FarStock implements Stock {
		private final NetworkStock stock;

		FarStock(NetworkStock stock) {
			this.stock = stock;
		}

		/** Cells that were taken out of the other network must not be used any more, even within the same tick. */
		private boolean isCurrent() {
			Network other = GateBlockEntity.this.otherNetwork();
			return other != null && other.ownStock() == this.stock;
		}

		@Override
		public Map<TransferVariant<?>, Long> amounts() {
			return this.stock.amounts();
		}

		@Override
		public long insert(TransferVariant<?> key, long amount, TransactionContext transaction) {
			return this.isCurrent() ? this.stock.insert(key, amount, transaction) : 0;
		}

		@Override
		public long extract(TransferVariant<?> key, long amount, TransactionContext transaction) {
			return this.isCurrent() ? this.stock.extract(key, amount, transaction) : 0;
		}

		@Override
		public void watch(Consumer<TransferVariant<?>> watcher) {
			this.stock.watch(watcher);
		}

		@Override
		public void unwatch(Consumer<TransferVariant<?>> watcher) {
			this.stock.unwatch(watcher);
		}
	}

	// Walking through

	public void sendThrough(Entity entity) {
		FarLinks.End end = this.open && this.walkThrough ? this.otherEnd() : null;
		ServerLevel target = end == null ? null : ((ServerLevel)this.level).getServer().getLevel(end.place().dimension());
		if (target == null) {
			return;
		}
		Ring there = new Ring(end.place().pos(), end.axis());
		// Loads the other side. Someone can have taken it down in the meantime.
		if (!there.isWhole(target) && target.getChunkAt(end.place().pos()) != null && !(target.getBlockEntity(end.place().pos()) instanceof GateBlockEntity)) {
			return;
		}
		BlockPos floor = there.at(2, 1);
		float turn = end.axis() == this.ring.axis ? 0.0F : 90.0F;
		entity.setPortalCooldown();
		Entity arrived = entity.teleport(
			new TeleportTransition(
				target, Vec3.atBottomCenterOf(floor), Vec3.ZERO, entity.getYRot() + turn, entity.getXRot(), TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
			)
		);
		if (arrived != null) {
			arrived.setPortalCooldown();
		}
	}

	// Screen

	@Override
	public void press(ServerPlayer player, int button) {
		if (button == BUTTON_WALK) {
			this.walkThrough = !this.walkThrough;
			this.setChangedQuietly();
		}
	}

	@Override
	public List<Component> lines() {
		FarLinks.End end = this.otherEnd();
		if (end == null) {
			return List.of();
		}
		List<Component> lines = new ArrayList<>();
		lines.add(dimensionName(end.place()));
		BlockPos pos = end.place().pos();
		lines.add(Component.translatable("gui.bigfatmod.place", pos.getX(), pos.getY(), pos.getZ()));
		return lines;
	}

	static Component dimensionName(GlobalPos place) {
		String id = place.dimension().identifier().toLanguageKey("dimension");
		String path = place.dimension().identifier().getPath().replace('_', ' ');
		return Component.translatableWithFallback(id, Character.toUpperCase(path.charAt(0)) + path.substring(1));
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.networkState().ordinal(),
			() -> this.ring == null ? 0 : 1,
			() -> this.open ? 1 : 0,
			() -> this.blocked ? 1 : 0,
			() -> this.walkThrough ? 1 : 0,
			// 0: nowhere, 1: not loaded, 2: there but closed, 3: open
			() -> this.otherEnd() == null ? 0 : this.otherGate() instanceof GateBlockEntity other ? other.open ? 3 : 2 : 1,
			() -> this.shared == null ? 0 : 1,
			() -> this.powerUse(),
			() -> 0
		);
	}

	@Override
	public boolean stillValid(Player player) {
		// The heart can be further away than the block that was clicked.
		return !this.isRemoved() && this.level == player.level() && player.position().closerThan(net.minecraft.world.phys.Vec3.atCenterOf(this.worldPosition), 12);
	}

	@Override
	public Component status() {
		GateBlockEntity heart = this.heart();
		return this.isOnline() ? Component.translatable("gui.bigfatmod.gate." + (heart.ring == null ? "no_ring" : heart.open ? "open" : "closed")) : super.status();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level instanceof ServerLevel serverLevel) {
			FarLinks.of(serverLevel.getServer()).remove(LINK, this.place());
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.walkThrough = input.getBooleanOr("walk_through", true);
		this.open = input.getBooleanOr("open", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("walk_through", this.walkThrough);
		output.putBoolean("open", this.open);
	}
}
