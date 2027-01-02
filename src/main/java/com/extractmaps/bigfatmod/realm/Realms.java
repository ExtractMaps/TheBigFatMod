package com.extractmaps.bigfatmod.realm;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The pocket realms of all players. They share one empty dimension, far away from each other. */
public class Realms extends SavedData {
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, BigFatMod.id("pocket_realm"));
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	/** Where a player goes back to. */
	private record Way(UUID player, ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot) {
		static final Codec<Way> CODEC = RecordCodecBuilder.create(
			i -> i.group(
				UUIDUtil.CODEC.fieldOf("player").forGetter(Way::player),
				Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Way::dimension),
				Vec3.CODEC.fieldOf("pos").forGetter(Way::pos),
				Codec.FLOAT.fieldOf("y_rot").forGetter(Way::yRot),
				Codec.FLOAT.fieldOf("x_rot").forGetter(Way::xRot)
			).apply(i, Way::new)
		);
	}

	private static final Codec<Realms> CODEC = RecordCodecBuilder.create(
		i -> i.group(
			Realm.CODEC.listOf().fieldOf("realms").forGetter(realms -> realms.realms),
			Way.CODEC.listOf().fieldOf("ways_home").forGetter(realms -> List.copyOf(realms.waysHome.values()))
		).apply(i, Realms::new)
	);
	private static final SavedDataType<Realms> TYPE = new SavedDataType<>(BigFatMod.id("realms"), () -> new Realms(List.of(), List.of()), CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final List<Realm> realms;
	private final Map<UUID, Way> waysHome = new HashMap<>();

	private Realms(List<Realm> realms, List<Way> waysHome) {
		this.realms = new ArrayList<>(realms);
		waysHome.forEach(way -> this.waysHome.put(way.player, way));
	}

	public static Realms of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public @Nullable Realm ofOwner(UUID owner) {
		return this.realms.stream().filter(realm -> realm.owner.equals(owner)).findFirst().orElse(null);
	}

	public @Nullable Realm at(BlockPos pos) {
		return this.realms.stream().filter(realm -> realm.contains(pos)).findFirst().orElse(null);
	}

	/** The player's own, which is made the first time, and after that those of others. */
	public List<Realm> openTo(ServerPlayer player) {
		List<Realm> open = new ArrayList<>();
		open.add(this.own(player));
		this.realms.stream().filter(realm -> !realm.owner.equals(player.getUUID()) && realm.mayEnter(player.getUUID())).forEach(open::add);
		return open;
	}

	private Realm own(ServerPlayer player) {
		Realm known = this.ofOwner(player.getUUID());
		if (known != null) {
			return known;
		}
		Realm made = new Realm(player.getUUID(), player.getGameProfile().name(), this.realms.size(), Realm.SIZES.getFirst(), 0, RealmWallBlock.LIGHTS.length - 1, List.of());
		this.realms.add(made);
		this.setDirty();
		return made;
	}

	public boolean enter(ServerPlayer player, Realm realm) {
		ServerLevel level = player.level().getServer().getLevel(DIMENSION);
		if (level == null || !realm.mayEnter(player.getUUID())) {
			return false;
		}
		if (player.level().dimension() != DIMENSION) {
			this.waysHome.put(player.getUUID(), new Way(player.getUUID(), player.level().dimension(), player.position(), player.getYRot(), player.getXRot()));
			this.setDirty();
		}
		if (!level.getBlockState(realm.pad()).is(ModBlocks.RETURN_PAD)) {
			build(level, realm, 0);
		}
		Vec3 place = Vec3.atBottomCenterOf(realm.pad().above().south());
		player.teleport(new TeleportTransition(level, place, Vec3.ZERO, 180.0F, 0.0F, TeleportTransition.PLAY_PORTAL_SOUND));
		return true;
	}

	/** Back to where they came from, or to the place where they would wake up. */
	public void leave(ServerPlayer player) {
		Way way = this.waysHome.remove(player.getUUID());
		this.setDirty();
		ServerLevel level = way == null ? null : player.level().getServer().getLevel(way.dimension);
		player.teleport(
			level == null
				? player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.PLAY_PORTAL_SOUND)
				: new TeleportTransition(level, way.pos, Vec3.ZERO, way.yRot, way.xRot, TeleportTransition.PLAY_PORTAL_SOUND)
		);
	}

	/** Makes the walls. Everything inside stays as it is. */
	static void build(ServerLevel level, Realm realm, int oldSize) {
		BlockState wall = ModBlocks.REALM_WALL.defaultBlockState().setValue(RealmWallBlock.COLOR, realm.color).setValue(RealmWallBlock.LIGHT, realm.light);
		if (oldSize > 0 && oldSize != realm.size) {
			forShell(realm.pad(), oldSize, pos -> {
				if (level.getBlockState(pos).is(ModBlocks.REALM_WALL)) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
				}
			});
		}
		forShell(realm.pad(), realm.size, pos -> {
			if (level.getBlockState(pos) != wall) {
				level.setBlock(pos, wall, QUIET);
			}
		});
		level.setBlock(realm.pad(), ModBlocks.RETURN_PAD.defaultBlockState(), QUIET);
		if (!level.getBlockState(realm.console()).is(ModBlocks.REALM_CONSOLE)) {
			level.setBlock(
				realm.console(),
				ModBlocks.REALM_CONSOLE.defaultBlockState().setValue(com.extractmaps.bigfatmod.far.FarMachineBlock.FACING, net.minecraft.core.Direction.SOUTH),
				Block.UPDATE_ALL
			);
		}
	}

	private static void forShell(BlockPos pad, int size, java.util.function.Consumer<BlockPos> action) {
		int half = size / 2 + 1;
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) {
				boolean side = Math.abs(x) == half || Math.abs(z) == half;
				for (int y = 0; y <= size + 1; y += side ? 1 : size + 1) {
					action.accept(pad.offset(x, y, z));
				}
			}
		}
	}
}
