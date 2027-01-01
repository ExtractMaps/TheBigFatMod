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
	private static final int SQUARES = 6;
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
		if (owner instanceof Player && (level.getGameTime() + owner.getId()) % CHECK_INTERVAL == 0) {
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

		ChunkPos here = ChunkPos.containing(from);
		List<BlockPos> places = new ArrayList<>();
		for (int x = -SQUARES; x <= SQUARES; x++) {
			for (int z = -SQUARES; z <= SQUARES; z++) {
				ChunkPos chunk = spread.chosenChunk(level.getSeed(), here.x() + x * spread.spacing(), here.z() + z * spread.spacing());
				if (!skipped.contains(chunk.pack())) {
					places.add(chunk.getMiddleBlockPosition(from.getY()));
				}
			}
		}

		places.sort(Comparator.comparingDouble(from::distSqr));
		for (BlockPos place : places) {
			ChunkPos chunk = ChunkPos.containing(place);
			if (level.hasChunk(chunk.x(), chunk.z()) ? hasMeteorite(level, chunk) : isDry(level, place)) {
				return place;
			}
		}

		return null;
	}

	/** Meteorites never land in water. */
	private static boolean isDry(ServerLevel level, BlockPos pos) {
		var source = level.getChunkSource();
		return source.getGenerator().getFirstFreeHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState())
			== source.getGenerator().getFirstFreeHeight(pos.getX(), pos.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, source.randomState());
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
