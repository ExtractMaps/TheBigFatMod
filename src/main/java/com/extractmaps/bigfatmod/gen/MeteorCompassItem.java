package com.extractmaps.bigfatmod.gen;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModComponents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Points to the nearest meteorite.
 *
 * <p>Where one may be follows from the seed of the world. Whether it is really there only shows once the land exists, so the compass checks again when it gets
 * close, and moves on when there is none. The needle itself is the one of a lodestone compass.
 */
public class MeteorCompassItem extends Item {
	private static final int CHECK_INTERVAL = 20;
	/** How many squares of the grid it looks at in every direction. */
	private static final int SQUARES = 2;
	/** With nothing in reach it looks again less often. */
	private static final int SEARCH_INTERVAL = 600;
	private static final int CLOSE = 64;
	private static final int MAX_SKIPPED = 128;
	/** How far below the surface a crater's own rock is looked for. */
	private static final int DEPTH = 4;
	/** So many blocks of rock are more than what a player may have put there. */
	private static final int ENOUGH_ROCK = 12;

	public MeteorCompassItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (owner instanceof Player && (level.getGameTime() + owner.getId()) % (foundNothing(stack) ? SEARCH_INTERVAL : CHECK_INTERVAL) == 0) {
			update(stack, level, owner.blockPosition());
		}
	}

	/** Keeps the needle on a meteorite that exists, as far as anyone can tell. */
	public static void update(ItemStack stack, ServerLevel level, BlockPos from) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}

		BlockPos target = target(stack);
		if (target != null) {
			ChunkPos chunk = ChunkPos.containing(target);
			boolean gone = target.closerThan(from.atY(target.getY()), CLOSE) && level.hasChunk(chunk.x(), chunk.z()) && !hasMeteorite(level, chunk);
			if (!gone) {
				return;
			}

			skip(stack, chunk);
		}

		BlockPos found = find(level, from, stack.getOrDefault(ModComponents.SKIPPED, List.of()));
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.ofNullable(found).map(pos -> GlobalPos.of(level.dimension(), pos)), false));
	}

	private static boolean foundNothing(ItemStack stack) {
		return stack.has(DataComponents.LODESTONE_TRACKER) && target(stack) == null;
	}

	public static @Nullable BlockPos target(ItemStack stack) {
		LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
		return tracker == null ? null : tracker.target().map(GlobalPos::pos).orElse(null);
	}

	private static void skip(ItemStack stack, ChunkPos chunk) {
		List<Long> skipped = new ArrayList<>(stack.getOrDefault(ModComponents.SKIPPED, List.of()));
		skipped.add(chunk.pack());
		stack.set(ModComponents.SKIPPED, List.copyOf(skipped.subList(Math.max(0, skipped.size() - MAX_SKIPPED), skipped.size())));
		stack.remove(DataComponents.LODESTONE_TRACKER);
	}

	private static @Nullable BlockPos find(ServerLevel level, BlockPos from, List<Long> skipped) {
		var placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getValue(ResourceKey.create(Registries.PLACED_FEATURE, BigFatMod.id("fallen_meteorite")));
		SpreadPlacement spread = placed == null ? null : placed.placement().stream().filter(SpreadPlacement.class::isInstance).map(SpreadPlacement.class::cast).findFirst().orElse(null);
		if (spread == null || BigFatMod.HAS_WORLD_MOD) {
			return null;
		}

		List<Square> squares = new ArrayList<>();
		int size = spread.spacing() * 16;
		int range = spread.range() * 16;
		int squareX = Math.floorDiv(from.getX(), size);
		int squareZ = Math.floorDiv(from.getZ(), size);
		for (int x = squareX - SQUARES; x <= squareX + SQUARES; x++) {
			for (int z = squareZ - SQUARES; z <= squareZ + SQUARES; z++) {
				double dx = from.getX() - Math.clamp(from.getX(), x * size, x * size + range);
				double dz = from.getZ() - Math.clamp(from.getZ(), z * size, z * size + range);
				squares.add(new Square(x, z, dx * dx + dz * dz));
			}
		}

		// Looking at the land takes time, so this stops as soon as the squares that are left can't have a nearer one.
		squares.sort(Comparator.comparingDouble(Square::nearest));
		BlockPos best = null;
		for (Square square : squares) {
			if (best != null && best.distSqr(from) <= square.nearest) {
				break;
			}

			ChunkPos chunk = spread.chosenChunk(level, square.x, square.z);
			if (chunk != null && !skipped.contains(chunk.pack()) && (!level.hasChunk(chunk.x(), chunk.z()) || hasMeteorite(level, chunk))) {
				BlockPos place = chunk.getMiddleBlockPosition(from.getY());
				best = best == null || place.distSqr(from) < best.distSqr(from) ? place : best;
			}
		}

		return best;
	}

	/** One square of the grid, and how near something in it can be at best. */
	private record Square(int x, int z, double nearest) {
	}

	public static boolean hasMeteorite(ServerLevel level, ChunkPos chunk) {
		int rock = 0;
		for (BlockPos column : BlockPos.betweenClosed(chunk.getMinBlockX(), 0, chunk.getMinBlockZ(), chunk.getMaxBlockX(), 0, chunk.getMaxBlockZ())) {
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
			for (int y = top; y > top - DEPTH; y--) {
				if (level.getBlockState(new BlockPos(column.getX(), y, column.getZ())).is(ModBlocks.METEOR_ROCK) && ++rock >= ENOUGH_ROCK) {
					return true;
				}
			}
		}

		return false;
	}

	/** Tells how far it is, or moves on to the next one while sneaking. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel) {
			ItemStack stack = player.getItemInHand(hand);
			BlockPos target = target(stack);
			if (player.isSecondaryUseActive() && target != null) {
				skip(stack, ChunkPos.containing(target));
				level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
			}

			update(stack, serverLevel, player.blockPosition());
			target = target(stack);
			player.sendOverlayMessage(
				target == null || level.dimension() != Level.OVERWORLD
					? Component.translatable("message.bigfatmod.compass.nothing")
					: Component.translatable("message.bigfatmod.compass.distance", (int)Math.sqrt(target.distSqr(player.blockPosition().atY(target.getY()))))
			);
		}

		return InteractionResult.SUCCESS;
	}
}
