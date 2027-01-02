package com.extractmaps.bigfatmod.qol.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Everything the player has seen of one world, in pictures of 512 by 512 blocks. What is transparent in them has not been seen yet.
 * Pictures are read and written in the background, one after the other, so that one that is read was always written completely.
 */
final class MapStore {
	static final int SIZE = 512;
	private static final int CHUNKS = SIZE / MapTexture.CHUNK;
	private static final long TEXTURE_STAYS = 10_000;
	private static final long PICTURE_STAYS = 60_000;
	private static final Logger LOGGER = LoggerFactory.getLogger("bigfatmod");

	private record Key(ResourceKey<Level> dimension, int x, int z) {
	}

	/** One picture. It can only be used when it is ready. */
	static final class Region {
		@Nullable
		private NativeImage image;
		@Nullable
		private MapTexture texture;
		private boolean unsaved;
		private long used;

		boolean isReady() {
			return this.image != null;
		}
	}

	private final Path folder;
	private final ExecutorService files = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "The Big Fat Mod map");
		thread.setDaemon(true);
		return thread;
	});
	private final Map<Key, Region> regions = new HashMap<>();
	/** The pictures that are there, by dimension, so that the map does not have to look for files all the time. */
	private final Map<ResourceKey<Level>, Set<Long>> known = new HashMap<>();
	private final NativeImage chunk = new NativeImage(MapTexture.CHUNK, MapTexture.CHUNK, false);
	private boolean closed;

	MapStore(Path folder) {
		this.folder = folder;
	}

	private Path folder(ResourceKey<Level> dimension) {
		return this.folder.resolve(dimension.identifier().toDebugFileName());
	}

	private static long pack(int x, int z) {
		return (long)x << 32 | z & 0xFFFFFFFFL;
	}

	private Set<Long> known(ResourceKey<Level> dimension) {
		return this.known.computeIfAbsent(dimension, key -> {
			Set<Long> found = new HashSet<>();
			Path folder = this.folder(key);
			if (Files.isDirectory(folder)) {
				try (DirectoryStream<Path> paths = Files.newDirectoryStream(folder, "*.png")) {
					for (Path path : paths) {
						String[] parts = path.getFileName().toString().split("[_.]");
						if (parts.length == 3) {
							found.add(pack(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])));
						}
					}
				} catch (IOException | NumberFormatException e) {
					LOGGER.warn("Could not read the map in {}", folder, e);
				}
			}
			return found;
		});
	}

	/** Null if nothing in it has been seen, unless it is going to be drawn in. */
	@Nullable
	Region region(ResourceKey<Level> dimension, int x, int z, boolean create) {
		Key key = new Key(dimension, x, z);
		Region region = this.regions.get(key);
		if (region == null) {
			boolean saved = this.known(dimension).contains(pack(x, z));
			if (!saved && !create) {
				return null;
			}
			region = new Region();
			this.regions.put(key, region);
			if (saved) {
				this.read(key, region);
			} else {
				region.image = new NativeImage(SIZE, SIZE, true);
				this.known(dimension).add(pack(x, z));
			}
		}
		region.used = System.currentTimeMillis();
		return region;
	}

	private void read(Key key, Region region) {
		Path path = this.path(key);
		this.files.execute(() -> {
			NativeImage image = null;
			try (InputStream in = Files.newInputStream(path)) {
				image = NativeImage.read(in);
				if (image.getWidth() != SIZE || image.getHeight() != SIZE) {
					image.close();
					image = null;
				}
			} catch (IOException e) {
				LOGGER.warn("Could not read {}, so this part of the map starts again", path, e);
			}
			NativeImage result = image != null ? image : new NativeImage(SIZE, SIZE, true);
			Minecraft.getInstance().execute(() -> {
				if (this.closed) {
					result.close();
				} else {
					region.image = result;
				}
			});
		});
	}

	private Path path(Key key) {
		return this.folder(key.dimension).resolve(key.x + "_" + key.z + ".png");
	}

	/**
	 * Draws one chunk.
	 *
	 * @param colors of its blocks, by rows. What is 0 stays as it was
	 * @return false if the picture is still being read
	 */
	boolean write(ResourceKey<Level> dimension, int chunkX, int chunkZ, int[] colors) {
		Region region = this.region(dimension, Math.floorDiv(chunkX, CHUNKS), Math.floorDiv(chunkZ, CHUNKS), true);
		if (region.image == null) {
			return false;
		}
		int left = Math.floorMod(chunkX, CHUNKS) * MapTexture.CHUNK;
		int top = Math.floorMod(chunkZ, CHUNKS) * MapTexture.CHUNK;
		boolean changed = false;
		for (int i = 0; i < colors.length; i++) {
			int x = left + i % MapTexture.CHUNK;
			int z = top + i / MapTexture.CHUNK;
			if (colors[i] != 0 && region.image.getPixel(x, z) != colors[i]) {
				region.image.setPixel(x, z, colors[i]);
				changed = true;
			}
		}
		if (changed) {
			region.unsaved = true;
			if (region.texture != null) {
				region.image.copyRect(this.chunk, left, top, 0, 0, MapTexture.CHUNK, MapTexture.CHUNK, false, false);
				region.texture.write(this.chunk, left, top);
			}
		}
		return true;
	}

	/** Copies one chunk into the picture, with transparent pixels if it has not been seen. Returns false if it is still being read. */
	boolean copy(ResourceKey<Level> dimension, int chunkX, int chunkZ, NativeImage to) {
		Region region = this.region(dimension, Math.floorDiv(chunkX, CHUNKS), Math.floorDiv(chunkZ, CHUNKS), false);
		if (region == null) {
			to.fillRect(0, 0, MapTexture.CHUNK, MapTexture.CHUNK, 0);
			return true;
		}
		if (region.image == null) {
			return false;
		}
		int left = Math.floorMod(chunkX, CHUNKS) * MapTexture.CHUNK;
		int top = Math.floorMod(chunkZ, CHUNKS) * MapTexture.CHUNK;
		region.image.copyRect(to, left, top, 0, 0, MapTexture.CHUNK, MapTexture.CHUNK, false, false);
		return true;
	}

	/** For the big map. Null if nothing has been seen there, or if it is still being read. */
	@Nullable
	MapTexture texture(ResourceKey<Level> dimension, int x, int z) {
		Region region = this.region(dimension, x, z, false);
		if (region == null || region.image == null) {
			return null;
		}
		if (region.texture == null) {
			region.texture = new MapTexture("Map " + x + ", " + z, SIZE);
			region.texture.write(region.image, 0, 0);
		}
		return region.texture;
	}

	/** Lets go of what was not used for a while. */
	void clean() {
		long now = System.currentTimeMillis();
		Iterator<Region> all = this.regions.values().iterator();
		while (all.hasNext()) {
			Region region = all.next();
			if (region.texture != null && now - region.used > TEXTURE_STAYS) {
				region.texture.close();
				region.texture = null;
			}
			if (region.image != null && !region.unsaved && now - region.used > PICTURE_STAYS) {
				region.image.close();
				all.remove();
			}
		}
	}

	void save() {
		this.regions.forEach((key, region) -> {
			if (!region.unsaved) {
				return;
			}
			region.unsaved = false;
			NativeImage copy = new NativeImage(SIZE, SIZE, false);
			copy.copyFrom(region.image);
			Path path = this.path(key);
			this.files.execute(() -> {
				try (copy) {
					Files.createDirectories(path.getParent());
					// A game that stops while it writes must not leave half a picture.
					Path draft = path.resolveSibling(path.getFileName() + ".tmp");
					copy.writeToFile(draft);
					Files.move(draft, path, StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException e) {
					LOGGER.warn("Could not write {}", path, e);
				}
			});
		});
	}

	/** Saves everything and waits for it, because the world may be deleted or opened again right after this. */
	void close() {
		this.save();
		this.closed = true;
		this.files.shutdown();
		try {
			if (!this.files.awaitTermination(20, TimeUnit.SECONDS)) {
				LOGGER.warn("The map is still being written");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		for (Region region : List.copyOf(this.regions.values())) {
			if (region.texture != null) {
				region.texture.close();
			}
			if (region.image != null) {
				region.image.close();
			}
		}
		this.regions.clear();
		this.chunk.close();
	}
}
