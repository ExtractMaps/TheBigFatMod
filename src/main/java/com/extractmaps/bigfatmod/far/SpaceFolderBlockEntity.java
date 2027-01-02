package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.network.Network;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Swaps the room between eight pylons with the one in a cell. It has to touch one of the pylons. */
public class SpaceFolderBlockEntity extends FarBlockEntity {
	/** The biggest cell. */
	public static final int MAX_SIZE = 32;
	private static final int POWER_USE = 5;
	private static final int POWER_PER_BLOCK = 2;
	private static final int BASE_POWER = 1000;
	public static final int BUTTON_SWAP = 0;
	/** Places blocks as they were, without telling anything around them, and without spilling what is in them. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	public enum Problem {
		NONE,
		NO_PYLONS,
		NO_CELL,
		TOO_BIG,
		NO_POWER,
		OUTPUT_FULL,
		STUCK,
		WRONG_SIZE
	}

	/** The inside, without the pylons. */
	private @Nullable BoundingBox room;
	private Problem problem = Problem.NO_PYLONS;

	public SpaceFolderBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.FOLDER, ModBlockEntities.SPACE_PORT, pos, state);
	}

	@Override
	public int powerUse() {
		return POWER_USE;
	}

	private static boolean isPylon(ServerLevel level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.SPACE_PYLON);
	}

	private @Nullable BoundingBox findRoom(ServerLevel level) {
		for (Direction side : Direction.values()) {
			BlockPos corner = this.worldPosition.relative(side);
			if (!isPylon(level, corner)) {
				continue;
			}
			BlockPos opposite = corner;
			for (Direction.Axis axis : Direction.Axis.values()) {
				int distance = 0;
				for (int i = 2; i <= MAX_SIZE + 1 && distance == 0; i++) {
					distance = isPylon(level, corner.relative(axis, i)) ? i : isPylon(level, corner.relative(axis, -i)) ? -i : 0;
				}
				opposite = opposite.relative(axis, distance);
			}
			BoundingBox box = BoundingBox.fromCorners(corner, opposite);
			if (box.getXSpan() < 3 || box.getYSpan() < 3 || box.getZSpan() < 3) {
				continue;
			}
			boolean whole = true;
			for (int i = 0; i < 8; i++) {
				whole &= isPylon(
					level,
					new BlockPos((i & 1) == 0 ? box.minX() : box.maxX(), (i & 2) == 0 ? box.minY() : box.maxY(), (i & 4) == 0 ? box.minZ() : box.maxZ())
				);
			}
			BoundingBox inside = box.inflatedBy(-1);
			if (whole && !inside.isInside(this.worldPosition)) {
				return inside;
			}
		}
		return null;
	}

	private static Vec3i sizeOf(BoundingBox room) {
		return new Vec3i(room.getXSpan(), room.getYSpan(), room.getZSpan());
	}

	private long powerNeeded() {
		Vec3i size = this.room == null ? Vec3i.ZERO : sizeOf(this.room);
		return BASE_POWER + (long)size.getX() * size.getY() * size.getZ() * POWER_PER_BLOCK;
	}

	private Problem check(ServerLevel level) {
		ItemStack cell = this.slots.getItem(0);
		Network network = this.network();
		if (this.room == null) {
			return Problem.NO_PYLONS;
		} else if (!(cell.getItem() instanceof SpaceCellItem)) {
			return Problem.NO_CELL;
		} else if (!this.slots.getItem(1).isEmpty()) {
			return Problem.OUTPUT_FULL;
		}
		Vec3i size = sizeOf(this.room);
		SpaceRooms.Key key = cell.get(ModComponents.SPACE);
		if (Math.max(size.getX(), Math.max(size.getY(), size.getZ())) > ((SpaceCellItem)cell.getItem()).size()) {
			return Problem.TOO_BIG;
		} else if (key != null && !key.size().equals(size)) {
			return Problem.WRONG_SIZE;
		} else if (network == null || network.storedPower() < this.powerNeeded()) {
			return Problem.NO_POWER;
		}
		return Problem.NONE;
	}

	@Override
	protected void slowTick(ServerLevel level) {
		this.room = this.findRoom(level);
		if (this.problem != Problem.STUCK || this.check(level) != Problem.NONE) {
			this.problem = this.check(level);
		}
	}

	@Override
	protected void slotsChanged() {
		super.slotsChanged();
		if (this.level instanceof ServerLevel serverLevel) {
			this.problem = this.check(serverLevel);
		}
	}

	@Override
	public void press(ServerPlayer player, int button) {
		if (button == BUTTON_SWAP && this.level instanceof ServerLevel serverLevel && this.isOnline()) {
			this.swap(serverLevel);
		}
	}

	private static boolean canMove(ServerLevel level, BoundingBox room) {
		for (BlockPos pos : BlockPos.betweenClosed(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ())) {
			if (!level.isLoaded(pos) || level.getBlockState(pos).getDestroySpeed(level, pos) < 0) {
				return false;
			}
		}
		return true;
	}

	public void swap(ServerLevel level) {
		this.room = this.findRoom(level);
		this.problem = this.check(level);
		if (this.problem != Problem.NONE) {
			return;
		} else if (!canMove(level, this.room)) {
			this.problem = Problem.STUCK;
			return;
		}
		SpaceRooms rooms = SpaceRooms.of(level.getServer());
		ItemStack cell = this.slots.getItem(0).copy();
		SpaceRooms.Key key = cell.get(ModComponents.SPACE);
		CompoundTag inCell = key == null ? null : rooms.get(key);
		if (!this.network().usePower(this.powerNeeded())) {
			return;
		}

		BoundingBox room = this.room;
		BlockPos corner = new BlockPos(room.minX(), room.minY(), room.minZ());
		Vec3i size = sizeOf(room);
		CompoundTag inWorld = StructureTemplate.createFromWorld(level, corner, size, "", true, List.of(Blocks.STRUCTURE_VOID)).save(new CompoundTag());
		SpaceRooms.Key saved = rooms.add(size, inWorld);
		for (Entity entity : level.getEntitiesOfClass(Entity.class, AABB.of(room), entity -> !(entity instanceof Player))) {
			entity.discard();
		}
		for (BlockPos pos : BlockPos.betweenClosed(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ())) {
			level.removeBlockEntity(pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
		}
		if (inCell != null) {
			StructurePlaceSettings settings = new StructurePlaceSettings().setKnownShape(true).setFinalizeEntities(false);
			StructureTemplate.load(level.registryAccess().lookupOrThrow(Registries.BLOCK), inCell).placeInWorld(level, corner, corner, settings, level.getRandom(), QUIET);
			rooms.remove(key);
		}
		// Blocks at the edge learn what is next to them now.
		for (BlockPos pos : BlockPos.betweenClosed(room.minX() - 1, room.minY() - 1, room.minZ() - 1, room.maxX() + 1, room.maxY() + 1, room.maxZ() + 1)) {
			BlockState state = level.getBlockState(pos);
			BlockState now = Block.updateFromNeighbourShapes(state, level, pos);
			if (now != state) {
				level.setBlock(pos, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
		cell.set(ModComponents.SPACE, saved);
		this.slots.setItem(0, ItemStack.EMPTY);
		this.slots.setItem(1, cell);
		level.playSound(null, this.worldPosition, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 0.6F);
		level.sendParticles(
			ParticleTypes.REVERSE_PORTAL, corner.getX() + size.getX() / 2.0, corner.getY() + size.getY() / 2.0, corner.getZ() + size.getZ() / 2.0, 200,
			size.getX() / 3.0, size.getY() / 3.0, size.getZ() / 3.0, 0.05
		);
		Steps.finishNear(level, this.worldPosition, "far_end/space_folder");
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.networkState().ordinal(),
			() -> this.room == null ? 0 : this.room.getXSpan(),
			() -> this.room == null ? 0 : this.room.getYSpan(),
			() -> this.room == null ? 0 : this.room.getZSpan(),
			this::powerNeeded,
			() -> this.problem.ordinal(),
			() -> 0,
			() -> 0
		);
	}

	public Problem problem() {
		return this.problem;
	}
}
