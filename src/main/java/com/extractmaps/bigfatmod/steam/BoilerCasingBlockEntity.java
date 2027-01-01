package com.extractmaps.bigfatmod.steam;

import com.extractmaps.bigfatmod.fluid.FluidConnector;
import com.extractmaps.bigfatmod.fluid.FluidPipes;
import com.extractmaps.bigfatmod.fluid.FluidTank;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.steam.BoilerCasingBlock.Part;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The casing in the lowest corner does the work for the whole boiler, and the others pass everything on to it. */
public class BoilerCasingBlockEntity extends StationBlockEntity implements HeatUser {
	public static final int WIDTH = 3;
	public static final int MIN_HEIGHT = 2;
	public static final int MAX_HEIGHT = 5;
	/** Steam that one lit firebox makes, in millibuckets a tick. */
	public static final int STEAM_PER_FIREBOX = 20;
	/** Most steam that each layer above the first lets the boiler make, in millibuckets a tick. */
	public static final int STEAM_PER_LAYER = 40;
	/** One bucket of water becomes this much steam. */
	public static final int EXPANSION = 20;
	private static final int PUSH_INTERVAL = 5;
	private static final long WATER_PER_LAYER = 4 * FluidConstants.BUCKET;
	private static final long STEAM_ROOM_PER_LAYER = 8 * FluidConstants.BUCKET;

	public static final int STATUS_COLD = 0;
	public static final int STATUS_NO_WATER = 1;
	public static final int STATUS_FULL = 2;
	public static final int STATUS_BOILING = 3;

	/** From here to the casing that does the work, or null when this is not part of a boiler. */
	private @Nullable Vec3i toMain;
	/** Only the main casing has a height. */
	private int height;
	private int steamPerTick;
	private int status;
	private final FluidTank water = new FluidTank(() -> this.height * WATER_PER_LAYER, fluid -> fluid == Fluids.WATER, this::setChanged);
	private final FluidTank steam = new FluidTank(() -> this.height * STEAM_ROOM_PER_LAYER, fluid -> false, this::setChanged);
	private final Storage<FluidVariant> both = new CombinedStorage<>(List.of(this.water, this.steam)) {
		/** Pipes take steam out, but never the water. */
		@Override
		public long extract(FluidVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
			return BoilerCasingBlockEntity.this.steam.extract(resource, maxAmount, transaction);
		}
	};

	public BoilerCasingBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BOILER_CASING, Station.BOILER, pos, state);
	}

	/** Looks whether the casings joined to this one make up a boiler. */
	static void reform(ServerLevel level, BlockPos start) {
		int most = WIDTH * WIDTH * MAX_HEIGHT;
		Set<BlockPos> casings = new LinkedHashSet<>(Set.of(start));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(casings);
		// Somewhat further than the largest boiler, so that the parts of one that became too large all hear about it.
		while (!open.isEmpty() && casings.size() <= most * 4) {
			BlockPos pos = open.poll();
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (level.isLoaded(next) && level.getBlockState(next).is(ModBlocks.BOILER_CASING) && casings.add(next)) {
					open.add(next);
				}
			}
		}

		BlockPos low = casings.stream().reduce(BlockPos::min).orElse(start);
		BlockPos high = casings.stream().reduce(BlockPos::max).orElse(start);
		int height = high.getY() - low.getY() + 1;
		boolean complete = high.getX() - low.getX() + 1 == WIDTH
			&& high.getZ() - low.getZ() + 1 == WIDTH
			&& height >= MIN_HEIGHT
			&& height <= MAX_HEIGHT
			&& casings.size() == WIDTH * WIDTH * height;

		long water = 0;
		long steam = 0;
		List<BoilerCasingBlockEntity> parts = new ArrayList<>();
		for (BlockPos pos : casings) {
			if (level.getBlockEntity(pos) instanceof BoilerCasingBlockEntity casing) {
				parts.add(casing);
				water += casing.water.amount;
				steam += casing.steam.amount;
				casing.toMain = complete ? low.subtract(pos) : null;
				casing.height = complete && pos.equals(low) ? height : 0;
				casing.steamPerTick = 0;
				casing.status = STATUS_COLD;
				casing.setChanged();
				if (complete) {
					casing.water.clear();
					casing.steam.clear();
				}
			}

			Part part = !complete ? Part.LOOSE : pos.getY() == low.getY() ? Part.BOTTOM : pos.getY() == high.getY() ? Part.TOP : Part.MIDDLE;
			BlockState state = level.getBlockState(pos);
			if (state.getValue(BoilerCasingBlock.PART) != part) {
				level.setBlock(pos, state.setValue(BoilerCasingBlock.PART, part), Block.UPDATE_CLIENTS);
			}
		}

		if (complete && level.getBlockEntity(low) instanceof BoilerCasingBlockEntity main) {
			if (water > 0) {
				main.water.add(Fluids.WATER, Math.min(water, main.water.getCapacity()));
			}

			if (steam > 0) {
				main.steam.add(ModFluids.STEAM, Math.min(steam, main.steam.getCapacity()));
			}
		}
	}

	private @Nullable BoilerCasingBlockEntity main() {
		if (this.toMain == null || this.level == null) {
			return null;
		}

		BlockPos pos = this.worldPosition.offset(this.toMain);
		return this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof BoilerCasingBlockEntity main && main.height > 0 ? main : null;
	}

	public boolean isFormed() {
		return this.main() != null;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (this.height == 0) {
			return;
		}

		int fireboxes = this.litFireboxes(level);
		int rate = Math.min(fireboxes * STEAM_PER_FIREBOX, (this.height - 1) * STEAM_PER_LAYER);
		long made = rate * FluidTank.MILLIBUCKET;
		this.steamPerTick = 0;
		if (this.water.amount * EXPANSION < Math.max(1, made)) {
			this.status = STATUS_NO_WATER;
		} else if (this.steam.room() < made || this.steam.room() == 0) {
			this.status = STATUS_FULL;
		} else if (rate == 0) {
			this.status = STATUS_COLD;
		} else {
			this.status = STATUS_BOILING;
			this.steamPerTick = rate;
			this.water.use(made / EXPANSION);
			this.steam.add(ModFluids.STEAM, made);
		}

		if (this.steam.amount > 0 && (level.getGameTime() + this.worldPosition.asLong()) % PUSH_INTERVAL == 0) {
			this.pushSteam(level);
		}
	}

	private int litFireboxes(ServerLevel level) {
		int lit = 0;
		for (int x = 0; x < WIDTH; x++) {
			for (int z = 0; z < WIDTH; z++) {
				BlockState below = level.getBlockState(this.worldPosition.offset(x, -1, z));
				if (below.is(ModBlocks.FIREBOX) && below.getValue(FireboxBlock.LIT)) {
					lit++;
				}
			}
		}

		return lit;
	}

	/** Into every pipe and machine on the outside. */
	private void pushSteam(ServerLevel level) {
		List<Storage<FluidVariant>> targets = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(this.worldPosition, this.worldPosition.offset(WIDTH - 1, this.height - 1, WIDTH - 1))) {
			for (Direction side : Direction.values()) {
				BlockState next = level.getBlockState(pos.relative(side));
				if (!next.isAir() && !next.is(ModBlocks.BOILER_CASING) && (next.getBlock() instanceof FluidConnector || next.hasBlockEntity())) {
					targets.addAll(FluidPipes.reach(level, pos.immutable(), side));
				}
			}
		}

		FluidVariant fluid = FluidVariant.of(ModFluids.STEAM);
		long moved = FluidPipes.share(targets, fluid, this.steam.amount, 1);
		if (moved > 0) {
			this.steam.use(moved);
		}
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("container.bigfatmod.boiler");
	}

	@Override
	public boolean wantsHeat() {
		BoilerCasingBlockEntity main = this.main();
		return main != null && main.water.amount > 0 && main.steam.room() > main.steam.getCapacity() / 4;
	}

	@Override
	public Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		BoilerCasingBlockEntity main = this.main();
		return main == null ? Storage.empty() : main.both;
	}

	@Override
	protected List<FluidTank> shownTanks() {
		BoilerCasingBlockEntity main = this.main();
		return main == null ? List.of() : List.of(main.water, main.steam);
	}

	@Override
	public Component status() {
		return this.isFormed() ? super.status() : Component.translatable("gui.bigfatmod.boiler.unfinished");
	}

	/** A boiler never finishes anything, so it has no progress. */
	@Override
	protected boolean hasWork() {
		return false;
	}

	@Override
	protected int menuNumber(int id) {
		BoilerCasingBlockEntity main = this.main();
		if (main == null) {
			return 0;
		}

		return switch (id) {
			case StationMenu.DATA_STATUS -> main.status;
			case StationMenu.DATA_EXTRA -> main.steamPerTick;
			default -> 0;
		};
	}

	/** A boiler that falls apart closes its screen. */
	@Override
	public boolean stillValid(net.minecraft.world.entity.player.Player player) {
		return this.isFormed() && super.stillValid(player);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.toMain = input.read("to_main", Vec3i.CODEC).orElse(null);
		this.height = input.getIntOr("height", 0);
		this.water.readValue(input.childOrEmpty("water"));
		this.steam.readValue(input.childOrEmpty("steam"));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (this.toMain != null) {
			output.store("to_main", Vec3i.CODEC, this.toMain);
		}

		output.putInt("height", this.height);
		this.water.writeValue(output.child("water"));
		this.steam.writeValue(output.child("steam"));
	}
}
