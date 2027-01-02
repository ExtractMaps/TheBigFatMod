package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.realm.Realms;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One of a pair. What goes into one comes out of the other, wherever that is. */
public class ConnectorBlockEntity extends FarMachineBlockEntity implements PowerHolder {
	private static final String LINK = "connector";
	private static final long CAPACITY = 1_000_000;
	private static final int RATE = 2000;
	public static final int RATE_PER_UPGRADE = 2000;
	private static final int AVERAGE_OVER = 20;
	public static final int BUTTON_SWAP = 0;
	private final PowerReach reach;
	private long link;
	private boolean entrance;
	private boolean placed;
	private long power;
	private long moved;
	private long average;

	public ConnectorBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.CONNECTOR, ModBlockEntities.QUANTUM_CONNECTOR, pos, state);
		this.reach = new PowerReach(pos);
	}

	private GlobalPos place() {
		return GlobalPos.of(this.level.dimension(), this.worldPosition);
	}

	private FarLinks.@Nullable End otherEnd(ServerLevel level) {
		return this.link == 0 ? null : FarLinks.of(level.getServer()).other(LINK, this.link, this.place());
	}

	private @Nullable ConnectorBlockEntity other() {
		FarLinks.End end = this.level instanceof ServerLevel serverLevel ? this.otherEnd(serverLevel) : null;
		ServerLevel there = end == null ? null : ((ServerLevel)this.level).getServer().getLevel(end.place().dimension());
		return there != null && there.isLoaded(end.place().pos()) && there.getBlockEntity(end.place().pos()) instanceof ConnectorBlockEntity other && other.link == this.link
			? other
			: null;
	}

	private int upgrades() {
		return this.slots.getItem(0).getCount() + this.slots.getItem(1).getCount();
	}

	/** Upgrades on either side count. */
	private long rate(@Nullable ConnectorBlockEntity other) {
		return RATE + (long)(this.upgrades() + (other == null ? 0 : other.upgrades())) * RATE_PER_UPGRADE;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (!this.placed) {
			this.placed = true;
			FarLinks.of(level.getServer()).add(new FarLinks.End(LINK, this.link, this.place(), Direction.Axis.X));
			ConnectorBlockEntity other = this.other();
			this.entrance = other == null ? level.dimension() == Realms.DIMENSION : !other.entrance;
			this.setChangedQuietly();
		}
		ConnectorBlockEntity other = this.other();
		if (!this.entrance) {
			if (other != null && other.entrance) {
				long given = this.reach.give(level, Math.min(other.power, this.rate(other)), true);
				if (given > 0) {
					other.power -= given;
					other.moved += given;
					this.moved += given;
					other.setChangedQuietly();
				}
			}
		}
		if (level.getGameTime() % AVERAGE_OVER == 0) {
			this.average = this.moved / AVERAGE_OVER;
			this.moved = 0;
			this.setLit(other != null && other.entrance != this.entrance);
			if (this.average > 0 && !this.entrance) {
				Steps.finishNear(level, this.worldPosition, "far_end/quantum_connector");
			}
		}
	}

	@Override
	public Role role() {
		return this.entrance ? Role.USES : Role.MAKES;
	}

	@Override
	public long stored() {
		return this.power;
	}

	@Override
	public long capacity() {
		return CAPACITY;
	}

	@Override
	public long insert(long amount) {
		long in = this.entrance ? Math.clamp(CAPACITY - this.power, 0, amount) : 0;
		if (in > 0) {
			this.power += in;
			this.setChangedQuietly();
		}
		return in;
	}

	@Override
	public void press(ServerPlayer player, int button) {
		if (button == BUTTON_SWAP) {
			this.entrance = !this.entrance;
			ConnectorBlockEntity other = this.other();
			if (other != null) {
				other.entrance = !this.entrance;
				if (this.entrance) {
					this.power = other.power;
					other.power = 0;
				} else {
					other.power = this.power;
					this.power = 0;
				}
				other.setChangedQuietly();
			}
			this.setChangedQuietly();
		}
	}

	@Override
	public List<Component> lines() {
		FarLinks.End end = this.otherEnd((ServerLevel)this.level);
		return end == null ? List.of() : List.of(GateBlockEntity.dimensionName(end.place()));
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.entrance ? 1 : 0,
			() -> this.otherEnd((ServerLevel)this.level) == null ? 0 : this.other() == null ? 1 : 2,
			() -> this.average,
			() -> this.rate(this.other()),
			() -> this.entrance ? this.power : this.other() instanceof ConnectorBlockEntity other ? other.power : 0,
			() -> CAPACITY,
			() -> 0,
			() -> 0,
			() -> 0
		);
	}

	@Override
	public Component status() {
		return this.other() == null
			? Component.translatable("gui.bigfatmod.connector.alone")
			: Component.translatable("gui.bigfatmod.connector." + (this.entrance ? "sending" : "giving"), Power.shortNumber(this.average));
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level instanceof ServerLevel serverLevel) {
			FarLinks.of(serverLevel.getServer()).remove(LINK, this.place());
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (this.link != 0) {
			components.set(ModComponents.LINK, this.link);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.link = components.getOrDefault(ModComponents.LINK, 0L);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.link = input.getLongOr("link", 0);
		this.entrance = input.getBooleanOr("entrance", false);
		this.placed = input.getBooleanOr("placed", false);
		this.power = Math.clamp(input.getLongOr("power", 0), 0, CAPACITY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putLong("link", this.link);
		output.putBoolean("entrance", this.entrance);
		output.putBoolean("placed", this.placed);
		output.putLong("power", this.power);
	}
}
