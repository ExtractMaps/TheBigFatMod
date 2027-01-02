package com.extractmaps.bigfatmod.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

/** The room of one player. */
public class Realm {
	public static final List<Integer> SIZES = List.of(9, 17, 33, 65);
	static final int FLOOR = 64;
	/** Far enough apart that nobody ever sees another realm. */
	private static final int DISTANCE = 2048;

	public record Guest(UUID id, String name) {
		static final Codec<Guest> CODEC = RecordCodecBuilder.create(
			i -> i.group(UUIDUtil.CODEC.fieldOf("id").forGetter(Guest::id), Codec.STRING.fieldOf("name").forGetter(Guest::name)).apply(i, Guest::new)
		);
	}

	static final Codec<Realm> CODEC = RecordCodecBuilder.create(
		i -> i.group(
			UUIDUtil.CODEC.fieldOf("owner").forGetter(realm -> realm.owner),
			Codec.STRING.fieldOf("name").forGetter(realm -> realm.name),
			Codec.INT.fieldOf("index").forGetter(realm -> realm.index),
			Codec.INT.fieldOf("size").forGetter(realm -> realm.size),
			Codec.INT.fieldOf("color").forGetter(realm -> realm.color),
			Codec.INT.fieldOf("light").forGetter(realm -> realm.light),
			Guest.CODEC.listOf().fieldOf("guests").forGetter(realm -> realm.guests)
		).apply(i, Realm::new)
	);

	final UUID owner;
	final String name;
	final int index;
	int size;
	int color;
	int light;
	final List<Guest> guests;

	Realm(UUID owner, String name, int index, int size, int color, int light, List<Guest> guests) {
		this.owner = owner;
		this.name = name;
		this.index = index;
		this.size = size;
		this.color = color;
		this.light = light;
		this.guests = new ArrayList<>(guests);
	}

	public UUID owner() {
		return this.owner;
	}

	public String name() {
		return this.name;
	}

	public int size() {
		return this.size;
	}

	/** The next bigger size, or 0. */
	public int nextSize() {
		int next = SIZES.indexOf(this.size) + 1;
		return next > 0 && next < SIZES.size() ? SIZES.get(next) : 0;
	}

	/** The middle of the floor, where the pad is. It stays there when the room grows. */
	public BlockPos pad() {
		return new BlockPos(this.index * DISTANCE + 8, FLOOR, 8);
	}

	public BlockPos console() {
		return this.pad().offset(0, 1, -3);
	}

	public boolean contains(BlockPos pos) {
		int half = this.size / 2 + 1;
		BlockPos pad = this.pad();
		return Math.abs(pos.getX() - pad.getX()) <= half && Math.abs(pos.getZ() - pad.getZ()) <= half && pos.getY() >= FLOOR && pos.getY() <= FLOOR + this.size + 1;
	}

	public boolean mayEnter(UUID player) {
		return this.owner.equals(player) || this.guests.stream().anyMatch(guest -> guest.id.equals(player));
	}
}
