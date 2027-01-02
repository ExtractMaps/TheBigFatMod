package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.power.Power;
import com.extractmaps.bigfatmod.power.PowerHolder;
import com.extractmaps.bigfatmod.power.PowerReach;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.realm.Realms;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Holds a small star in a flat ring of 15 blocks across, and is one of the blocks of that ring itself.
 *
 * <p>The heat settles at a thousand times what is fed each tick. Above the safe heat the ring field gets weaker, and without it there is no star.
 */
public class StarforgeBlockEntity extends FarMachineBlockEntity implements PowerHolder {
	public static final int FUEL_SLOTS = 2;
	private static final int RADIUS = 7;
	public static final int MAX_HEAT = 20_000;
	private static final int SAFE_HEAT = 15_000;
	private static final int FIRST_HEAT = 3000;
	private static final int COLD = 1000;
	private static final int HEAT_FOR_MATTER = 10_000;
	private static final int TICKS_FOR_MATTER = 1200;
	/** In tenths of a percent. */
	private static final int WEAK_FIELD = 200;
	private static final int FEED_STEP = 4;
	public static final int MAX_FEED = 5;
	private static final long POWER_TO_LIGHT = 1_000_000;
	private static final long CAPACITY = 1_000_000;
	private static final int GIVEN_PER_TICK = 100_000;
	private static final int SHOW_TICKS = 200;
	public static final int BUTTON_LIGHT = 0;
	public static final int BUTTON_SHOW = 1;
	public static final int BUTTON_LESS = 2;
	public static final int BUTTON_MORE = 3;
	/** Whether a star that gets out of hand explodes. */
	public static final GameRule<Boolean> ACCIDENTS = GameRuleBuilder.forBoolean(false).category(GameRuleCategory.MISC).buildAndRegister(BigFatMod.id("starforge_accidents"));

	private static final List<BlockPos> RING = new ArrayList<>();

	static {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				if (Math.round(Math.sqrt(x * x + z * z)) == RADIUS) {
					RING.add(new BlockPos(x, 0, z));
				}
			}
		}
	}

	private final PowerReach reach;
	private boolean burning;
	private double heat;
	private double field = 1000;
	private int feed = 3;
	private double fuel;
	private long power;
	private long made;
	private double matter;
	private int ringBlocks;
	private boolean centerFree;
	private int showFor;
	/** What the players around it see. */
	private int shownHeat;

	public StarforgeBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.STARFORGE, ModBlockEntities.STARFORGE, pos, state);
		this.reach = new PowerReach(pos);
	}

	public static void init() {
	}

	public static int ringSize() {
		return RING.size();
	}

	/** How much heat a thing gives in all. */
	static int heatOf(ItemStack stack) {
		return stack.is(ModItems.DENSE_MATTER) ? 12_000
			: stack.is(ModItems.NEXITE_CRYSTAL) ? 3000
			: stack.is(ModItems.CHARGED_CRYSTAL) ? 1500
			: stack.is(ModItems.NOVIUM_CRYSTAL) ? 800
			: stack.is(ModItems.SINGULARITY) ? 1 : 0;
	}

	public BlockPos center() {
		return this.worldPosition.relative(this.getBlockState().getValue(FarMachineBlock.FACING).getOpposite(), RADIUS);
	}

	/** Where the blocks of the ring go, without the forge itself. */
	public List<BlockPos> ring() {
		BlockPos center = this.center();
		return RING.stream().map(center::offset).filter(pos -> !pos.equals(this.worldPosition)).toList();
	}

	private boolean isRingBlock(BlockPos pos) {
		return this.level.isLoaded(pos) && this.level.getBlockState(pos).is(ModBlocks.STAR_RING);
	}

	private void checkRing(ServerLevel level) {
		this.ringBlocks = 1 + (int)this.ring().stream().filter(this::isRingBlock).count();
		BlockPos center = this.center();
		this.centerFree = true;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
			BlockState state = level.getBlockState(pos);
			this.centerFree &= state.isAir() || state.is(Blocks.LIGHT);
		}
	}

	private boolean isWhole() {
		return this.ringBlocks == RING.size() && this.centerFree;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		long now = level.getGameTime() + this.worldPosition.asLong();
		if (now % 20 == 0 || this.ringBlocks == 0) {
			this.checkRing(level);
		}
		if (this.showFor > 0 && this.showFor-- % 10 == 0) {
			for (BlockPos pos : this.ring()) {
				if (!this.isRingBlock(pos)) {
					level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.0);
				}
			}
		}
		this.made = 0;
		if (!this.burning) {
			this.heat = Math.max(0, this.heat - 20);
			this.field = Math.min(1000, this.field + 2);
			this.showHeat(level);
			return;
		}
		if (!this.isWhole()) {
			this.fail(level);
			return;
		}

		double wanted = this.feed * FEED_STEP;
		if (this.fuel < wanted) {
			for (int i = 0; i < FUEL_SLOTS && this.fuel < wanted; i++) {
				ItemStack stack = this.slots.getItem(i);
				if (!stack.isEmpty() && !stack.is(ModItems.SINGULARITY)) {
					this.fuel += heatOf(stack);
					this.slots.removeItem(i, 1);
				}
			}
		}
		double fed = Math.min(this.fuel, wanted);
		this.fuel -= fed;
		this.heat += fed - this.heat / 1000;
		double holds = Math.clamp(1000 - Math.max(0, this.heat - SAFE_HEAT) / 5, 0, 1000);
		this.field += Math.clamp(holds - this.field, -1, 1);
		if (this.field < WEAK_FIELD) {
			this.fail(level);
			return;
		} else if (this.heat < COLD) {
			this.putOut(level);
			return;
		}

		this.made = Power.made(level, Math.round(this.heat * 1.6));
		this.power = Math.min(CAPACITY, this.power + this.made);
		this.power -= this.reach.give(level, Math.min(this.power, GIVEN_PER_TICK), true);
		if (this.heat >= HEAT_FOR_MATTER) {
			this.matter += this.heat / HEAT_FOR_MATTER;
			if (this.matter >= TICKS_FOR_MATTER) {
				this.matter = this.giveMatter() ? 0 : TICKS_FOR_MATTER;
			}
		}
		if (now % 20 == 0) {
			BlockPos center = this.center();
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(2))) {
				entity.igniteForSeconds(4);
				entity.hurtServer(level, level.damageSources().inFire(), 6);
			}
			if (now % 100 == 0) {
				level.playSound(null, center, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.5F, 0.6F);
			}
		}
		this.setChangedQuietly();
		this.showHeat(level);
	}

	private boolean giveMatter() {
		for (int i = FUEL_SLOTS; i < this.slots.getContainerSize(); i++) {
			ItemStack stack = this.slots.getItem(i);
			if (stack.isEmpty()) {
				this.slots.setItem(i, new ItemStack(ModItems.DENSE_MATTER));
				return true;
			} else if (stack.is(ModItems.DENSE_MATTER) && stack.getCount() < stack.getMaxStackSize()) {
				stack.grow(1);
				this.slots.setChanged();
				return true;
			}
		}
		return false;
	}

	private void light(ServerLevel level) {
		if (this.burning || this.power < POWER_TO_LIGHT) {
			return;
		}
		this.checkRing(level);
		for (int i = 0; i < FUEL_SLOTS && this.isWhole(); i++) {
			if (this.slots.getItem(i).is(ModItems.SINGULARITY)) {
				this.slots.removeItem(i, 1);
				this.power = 0;
				this.burning = true;
				this.heat = FIRST_HEAT;
				this.field = 1000;
				level.setBlock(this.center(), Blocks.LIGHT.defaultBlockState(), Block.UPDATE_ALL);
				level.playSound(null, this.center(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.2F);
				this.setLit(true);
				Steps.finishNear(level, this.worldPosition, "far_end/starforge");
				if (level.dimension() == Realms.DIMENSION) {
					Steps.finishNear(level, this.worldPosition, "far_end/realm_star");
				}
				return;
			}
		}
	}

	private void putOut(ServerLevel level) {
		this.burning = false;
		if (level.getBlockState(this.center()).is(Blocks.LIGHT)) {
			level.setBlock(this.center(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		level.playSound(null, this.center(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.6F);
		this.setLit(false);
		this.showHeat(level);
		this.setChangedQuietly();
	}

	/** The star gets away. By default it only goes out. */
	private void fail(ServerLevel level) {
		this.putOut(level);
		this.heat = 0;
		BlockPos center = this.center();
		if (level.getGameRules().get(ACCIDENTS)) {
			level.explode(null, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 10.0F, true, Level.ExplosionInteraction.BLOCK);
		} else {
			level.sendParticles(ParticleTypes.EXPLOSION, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 12, 1.5, 1.5, 1.5, 0.0);
		}
	}

	private void showHeat(ServerLevel level) {
		int shown = this.burning ? Math.max(1, (int)(this.heat / 500)) : 0;
		if (shown != this.shownHeat) {
			this.shownHeat = shown;
			level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** From 0 for no star to 1. */
	public float starSize() {
		return Math.min(1.0F, this.shownHeat * 500.0F / MAX_HEAT);
	}

	@Override
	public void press(ServerPlayer player, int button) {
		ServerLevel level = (ServerLevel)this.level;
		switch (button) {
			case BUTTON_LIGHT -> {
				if (this.burning) {
					this.putOut(level);
				} else {
					this.light(level);
				}
			}
			case BUTTON_SHOW -> this.showFor = SHOW_TICKS;
			case BUTTON_LESS -> this.feed = Math.max(0, this.feed - 1);
			case BUTTON_MORE -> this.feed = Math.min(MAX_FEED, this.feed + 1);
			default -> {
			}
		}
		this.setChangedQuietly();
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.burning ? 1 : 0,
			() -> Math.round(this.heat),
			() -> Math.round(this.field / 10),
			() -> this.made,
			() -> this.ringBlocks,
			() -> this.centerFree ? 1 : 0,
			() -> this.power,
			() -> POWER_TO_LIGHT,
			() -> this.feed,
			() -> this.fuelTicks() / 20,
			() -> Math.round(this.matter * 1000 / TICKS_FOR_MATTER),
			() -> this.slots.getItem(0).is(ModItems.SINGULARITY) || this.slots.getItem(1).is(ModItems.SINGULARITY) ? 1 : 0,
			() -> RING.size(),
			() -> 0
		);
	}

	private long fuelTicks() {
		double all = this.fuel;
		for (int i = 0; i < FUEL_SLOTS; i++) {
			all += (double)heatOf(this.slots.getItem(i)) * this.slots.getItem(i).getCount();
		}
		return this.feed == 0 ? 0 : (long)(all / (this.feed * FEED_STEP));
	}

	@Override
	public Role role() {
		return this.burning ? Role.MAKES : Role.USES;
	}

	@Override
	public long stored() {
		return this.power;
	}

	@Override
	public long capacity() {
		return CAPACITY;
	}

	/** Only before there is a star. */
	@Override
	public long insert(long amount) {
		long moved = this.burning ? 0 : Math.clamp(CAPACITY - this.power, 0, amount);
		this.power += moved;
		if (moved > 0) {
			this.setChangedQuietly();
		}
		return moved;
	}

	@Override
	public Component status() {
		return this.burning
			? Component.translatable("gui.bigfatmod.starforge.making", Power.shortNumber(this.made))
			: this.isWhole() ? Component.translatable("gui.bigfatmod.starforge.dark") : Component.translatable("gui.bigfatmod.starforge.ring", this.ringBlocks, RING.size());
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.burning && this.level instanceof ServerLevel serverLevel && serverLevel.getBlockState(this.center()).is(Blocks.LIGHT)) {
			serverLevel.setBlock(this.center(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("shown_heat", this.shownHeat);
		return tag;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.shownHeat = input.getIntOr("shown_heat", 0);
		this.burning = input.getBooleanOr("burning", false);
		this.heat = input.getDoubleOr("heat", 0);
		this.field = input.getDoubleOr("field", 1000);
		this.feed = Math.clamp(input.getIntOr("feed", 3), 0, MAX_FEED);
		this.fuel = input.getDoubleOr("fuel", 0);
		this.power = Math.clamp(input.getLongOr("power", 0), 0, CAPACITY);
		this.matter = input.getDoubleOr("matter", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("shown_heat", this.shownHeat);
		output.putBoolean("burning", this.burning);
		output.putDouble("heat", this.heat);
		output.putDouble("field", this.field);
		output.putInt("feed", this.feed);
		output.putDouble("fuel", this.fuel);
		output.putLong("power", this.power);
		output.putDouble("matter", this.matter);
	}
}
