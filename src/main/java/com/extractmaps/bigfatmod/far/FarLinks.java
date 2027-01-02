package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.BigFatMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/** Where the two ends of everything that reaches over dimensions are, also while they are not loaded. */
public class FarLinks extends SavedData {
	/** @param axis which way a gate stands */
	public record End(String type, long link, GlobalPos place, Direction.Axis axis) {
		static final Codec<End> CODEC = RecordCodecBuilder.create(
			i -> i.group(
				Codec.STRING.fieldOf("type").forGetter(End::type),
				Codec.LONG.fieldOf("link").forGetter(End::link),
				GlobalPos.CODEC.fieldOf("place").forGetter(End::place),
				Direction.Axis.CODEC.fieldOf("axis").forGetter(End::axis)
			).apply(i, End::new)
		);
	}

	private static final SavedDataType<FarLinks> TYPE = new SavedDataType<>(
		BigFatMod.id("links"), FarLinks::new, End.CODEC.listOf().fieldOf("ends").codec().xmap(FarLinks::new, links -> links.ends), DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final List<End> ends;

	private FarLinks() {
		this(List.of());
	}

	private FarLinks(List<End> ends) {
		this.ends = new ArrayList<>(ends);
	}

	public static FarLinks of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public void add(End end) {
		if (!this.ends.contains(end)) {
			this.remove(end.type, end.place);
			this.ends.add(end);
			this.setDirty();
		}
	}

	public void remove(String type, GlobalPos place) {
		if (this.ends.removeIf(end -> end.type.equals(type) && end.place.equals(place))) {
			this.setDirty();
		}
	}

	/** The first other end. */
	public @Nullable End other(String type, long link, GlobalPos place) {
		return this.ends.stream().filter(end -> end.link == link && end.type.equals(type) && !end.place.equals(place)).findFirst().orElse(null);
	}
}
