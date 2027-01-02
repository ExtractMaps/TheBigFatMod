package com.extractmaps.bigfatmod.qol.client.map;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

/** The saved places of one world. */
public final class Places {
	private final Path file;
	private final List<Place> list = new ArrayList<>();

	Places(Path file) {
		this.file = file;
		if (Files.exists(file)) {
			try {
				Place.CODEC.listOf().parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file))).ifSuccess(this.list::addAll).ifError(error -> {
					LoggerFactory.getLogger("bigfatmod").warn("Could not read {}: {}", file, error.message());
					this.keepBroken();
				});
			} catch (IOException | JsonParseException e) {
				LoggerFactory.getLogger("bigfatmod").warn("Could not read {}", file, e);
				this.keepBroken();
			}
		}
	}

	/** The next place that is saved would replace the file, and maybe somebody can still repair it. */
	private void keepBroken() {
		try {
			Files.copy(this.file, this.file.resolveSibling(this.file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not copy {}", this.file, e);
		}
	}

	public List<Place> list() {
		return List.copyOf(this.list);
	}

	/** @param before null for a new one, and after null to delete it */
	void replace(@Nullable Place before, @Nullable Place after) {
		int index = before == null ? -1 : this.list.indexOf(before);
		if (index >= 0) {
			this.list.remove(index);
		}
		if (after != null) {
			this.list.add(index >= 0 ? index : this.list.size(), after);
		}
		try {
			Files.createDirectories(this.file.getParent());
			var json = Place.CODEC.listOf().encodeStart(JsonOps.INSTANCE, this.list).getOrThrow();
			Files.writeString(this.file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
		} catch (IOException e) {
			LoggerFactory.getLogger("bigfatmod").warn("Could not write {}", this.file, e);
		}
	}
}
