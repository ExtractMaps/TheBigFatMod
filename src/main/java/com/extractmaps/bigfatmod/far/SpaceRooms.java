package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/** The rooms that are folded into space cells. */
public class SpaceRooms extends SavedData {
	/** What a cell knows about its room. */
	public record Key(UUID id, Vec3i size) {
		public static final Codec<Key> CODEC = RecordCodecBuilder.create(
			i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Key::id), Vec3i.CODEC.fieldOf("size").forGetter(Key::size)).apply(i, Key::new)
		);
		public static final StreamCodec<ByteBuf, Key> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Key::id, Vec3i.STREAM_CODEC, Key::size, Key::new);
	}

	private static final SavedDataType<SpaceRooms> TYPE = new SavedDataType<>(
		BigFatMod.id("space_rooms"),
		SpaceRooms::new,
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, CompoundTag.CODEC).fieldOf("rooms").codec().xmap(SpaceRooms::new, rooms -> rooms.rooms),
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final Map<UUID, CompoundTag> rooms;

	private SpaceRooms() {
		this(Map.of());
	}

	private SpaceRooms(Map<UUID, CompoundTag> rooms) {
		this.rooms = new HashMap<>(rooms);
	}

	public static SpaceRooms of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	Key add(Vec3i size, CompoundTag room) {
		UUID id = UUID.randomUUID();
		this.rooms.put(id, room);
		this.setDirty();
		return new Key(id, size);
	}

	@Nullable CompoundTag get(Key key) {
		return this.rooms.get(key.id);
	}

	void remove(Key key) {
		this.rooms.remove(key.id);
		this.setDirty();
	}
}
