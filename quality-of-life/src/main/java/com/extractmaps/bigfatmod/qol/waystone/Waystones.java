package com.extractmaps.bigfatmod.qol.waystone;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.map.MapMarks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The names of all waystones of a world, and travelling between them. */
public final class Waystones extends SavedData {
	private static final int BLOCKS_PER_LEVEL = 1000;
	/** Also what it costs to travel to another dimension. */
	private static final int MOST_LEVELS = 5;
	private static final int LONGEST_NAME = 40;
	private static final String[] NAME_STARTS = {
		"Amber", "Ash", "Birch", "Copper", "Dusk", "Elder", "Fern", "Frost", "Gold", "Hazel", "Iron", "Moss", "Raven", "Silver", "Stone", "Willow"
	};
	private static final String[] NAME_ENDS = {"brook", "fall", "field", "ford", "gate", "hollow", "moor", "reach", "rest", "ridge", "watch", "wick"};

	private record Named(GlobalPos place, String name) {
		static final Codec<Named> CODEC = RecordCodecBuilder.create(
			i -> i.group(GlobalPos.CODEC.fieldOf("place").forGetter(Named::place), Codec.STRING.fieldOf("name").forGetter(Named::name)).apply(i, Named::new)
		);
	}

	private static final Codec<Waystones> CODEC = Named.CODEC.listOf().xmap(Waystones::new, Waystones::list);
	private static final SavedDataType<Waystones> TYPE = new SavedDataType<>(
		QualityOfLife.id("waystones"), () -> new Waystones(List.of()), CODEC, DataFixTypes.SAVED_DATA_WANDERING_TRADER
	);
	/** The ones a player has found. */
	private static final AttachmentType<List<GlobalPos>> FOUND = AttachmentRegistry.create(
		QualityOfLife.id("found_waystones"), builder -> builder.persistent(GlobalPos.CODEC.listOf()).copyOnDeath()
	);

	private final Map<GlobalPos, String> names = new HashMap<>();

	private Waystones(List<Named> list) {
		list.forEach(waystone -> this.names.put(waystone.place, waystone.name));
	}

	private List<Named> list() {
		return this.names.entrySet().stream().map(entry -> new Named(entry.getKey(), entry.getValue())).toList();
	}

	public static void init() {
	}

	static Waystones get(ServerLevel level) {
		return level.getServer().getDataStorage().computeIfAbsent(TYPE);
	}

	/** One that nobody has named, such as in a building of the world generation, gets a name from its place. */
	String name(GlobalPos place) {
		String name = this.names.get(place);
		if (name == null) {
			RandomSource random = RandomSource.create(place.pos().asLong() * 31 + place.dimension().identifier().hashCode());
			name = NAME_STARTS[random.nextInt(NAME_STARTS.length)] + NAME_ENDS[random.nextInt(NAME_ENDS.length)];
			this.names.put(place, name);
			this.setDirty();
		}
		return name;
	}

	void rename(GlobalPos place, String name) {
		this.names.put(place, name.length() > LONGEST_NAME ? name.substring(0, LONGEST_NAME) : name);
		this.setDirty();
	}

	void remove(GlobalPos place) {
		if (this.names.remove(place) != null) {
			this.setDirty();
		}
	}

	/** Returns true if it is new to the player. */
	static boolean find(ServerPlayer player, GlobalPos place) {
		List<GlobalPos> found = player.getAttachedOrElse(FOUND, List.of());
		if (found.contains(place)) {
			return false;
		}
		List<GlobalPos> more = new ArrayList<>(found);
		more.add(place);
		player.setAttached(FOUND, List.copyOf(more));
		String name = get(player.level()).name(place);
		player.sendOverlayMessage(Component.translatable("message.bigfatmod.waystone_found", name));
		player.level().playSound(null, place.pos(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS, 1, 1);
		return true;
	}

	/** For the map: every waystone the player has found and that still stands. */
	public static List<MapMarks.Named> found(ServerPlayer player) {
		Waystones all = get(player.level());
		return player.getAttachedOrElse(FOUND, List.of())
			.stream()
			.filter(all.names::containsKey)
			.map(place -> new MapMarks.Named(place, all.name(place)))
			.toList();
	}

	static void use(ServerPlayer player, BlockPos pos) {
		GlobalPos here = GlobalPos.of(player.level().dimension(), pos);
		find(player, here);
		Waystones all = get(player.level());
		List<WaystoneList.Entry> places = player.getAttachedOrElse(FOUND, List.of())
			.stream()
			.filter(place -> !place.equals(here) && all.names.containsKey(place))
			.map(place -> new WaystoneList.Entry(place, all.name(place), levels(here, place)))
			.sorted(Comparator.comparingInt(WaystoneList.Entry::levels).thenComparing(WaystoneList.Entry::name))
			.toList();
		if (ServerPlayNetworking.canSend(player, WaystoneList.TYPE)) {
			ServerPlayNetworking.send(player, new WaystoneList(pos, all.name(here), places));
		}
	}

	public static int levels(GlobalPos from, GlobalPos to) {
		if (from.dimension() != to.dimension()) {
			return MOST_LEVELS;
		}
		return Math.min(1 + (int)(Math.sqrt(from.pos().distSqr(to.pos())) / BLOCKS_PER_LEVEL), MOST_LEVELS);
	}

	public static void travel(ServerPlayer player, TravelRequest request) {
		ServerLevel level = player.level();
		GlobalPos here = GlobalPos.of(level.dimension(), request.from());
		// The player could have walked away, or the request could be made up.
		if (player.isSpectator() || player.isDeadOrDying() || !player.isWithinBlockInteractionRange(request.from(), 4) || !level.getBlockState(request.from()).is(QolBlocks.WAYSTONE)) {
			return;
		}
		GlobalPos to = request.to();
		ServerLevel target = level.getServer().getLevel(to.dimension());
		if (target == null || to.equals(here) || !player.getAttachedOrElse(FOUND, List.<GlobalPos>of()).contains(to)) {
			return;
		}
		if (!target.getBlockState(to.pos()).is(QolBlocks.WAYSTONE)) {
			get(level).remove(to);
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.waystone_gone"));
			return;
		}
		int levels = levels(here, to);
		if (!player.hasInfiniteMaterials() && player.experienceLevel < levels) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.waystone_levels", levels));
			return;
		}

		if (!player.hasInfiniteMaterials()) {
			player.giveExperienceLevels(-levels);
		}
		effects(level, player.position());
		player.stopRiding();
		Vec3 arrival = arrival(target, player, to.pos());
		player.teleport(new TeleportTransition(target, arrival, Vec3.ZERO, player.getYRot(), player.getXRot(), Set.of(), TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		effects(target, arrival);
	}

	private static void effects(ServerLevel level, Vec3 pos) {
		level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 1, pos.z, 40, 0.3, 0.6, 0.3, 0.3);
		level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.1F);
	}

	/** Next to the waystone where there is ground and room to stand, or else on top of it. */
	private static Vec3 arrival(ServerLevel level, ServerPlayer player, BlockPos waystone) {
		for (int y : new int[] {0, 1, -1}) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos pos = waystone.relative(side).above(y);
				Vec3 feet = Vec3.atBottomCenterOf(pos);
				AABB room = player.getDimensions(player.getPose()).makeBoundingBox(feet);
				boolean safe = level.getFluidState(pos).isEmpty() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
				if (safe && level.noCollision(player, room)) {
					return feet;
				}
			}
		}
		return Vec3.atBottomCenterOf(waystone.above());
	}
}
