package com.extractmaps.bigfatmod.qol.client.map;

import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.map.MapMarks;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

/** Draws the map while the player walks around, a few chunks in each tick. */
public final class WorldMapper {
	private static final int SAVE_EVERY = 20 * 60;
	private static final int CLEAN_EVERY = 100;
	/** No more than this in one tick. */
	private static final long TIME = 2_000_000;
	private static final int CAVE_COLUMNS = 1200;
	private static final int CAVE_EVERY = 20;
	/** How long the player has to be below ground before the minimap shows the cave, and the other way round. */
	private static final int CAVE_DELAY = 20;
	private static final int CHUNK = MapTexture.CHUNK;

	/** The picture of the minimap shows the chunks around the player, and starts again at its sides, so that walking only replaces what is new. */
	static final int WINDOW = 512;
	private static final int WINDOW_CHUNKS = WINDOW / CHUNK;
	static final int CAVE_WINDOW = 256;
	private static final long NO_CHUNK = Long.MIN_VALUE;

	@Nullable
	private static MapStore store;
	@Nullable
	private static Places places;
	private static MapMarks marks = MapMarks.NONE;
	@Nullable
	private static ClientLevel mapped;
	private static final LongLinkedOpenHashSet WAITING = new LongLinkedOpenHashSet();
	private static final ChunkPainter PAINTER = new ChunkPainter();
	private static final int[] COLORS = new int[CHUNK * CHUNK];
	private static final long[] IN_WINDOW = new long[WINDOW_CHUNKS * WINDOW_CHUNKS];
	@Nullable
	private static MapTexture window;
	@Nullable
	private static NativeImage chunkImage;

	private static CaveView cave = new CaveView();
	/** The last one that is complete. */
	private static CaveView caveDone = new CaveView();
	private static boolean caveWorking;
	private static boolean caveReady;
	private static int caveWait;
	private static int belowGround;
	@Nullable
	private static MapTexture caveWindow;
	@Nullable
	private static NativeImage caveImage;

	private static int ticks;
	/** For the tests: how long this took in all ticks together, and in the slowest one. */
	private static long timeUsed;
	private static long slowest;
	private static long ticksMeasured;
	private static long drawTime;
	private static long frames;

	private WorldMapper() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(MapMarks.TYPE, (newMarks, context) -> marks = newMarks);
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
			ChunkPos pos = chunk.getPos();
			WAITING.add(ChunkPos.pack(pos.x(), pos.z()));
			// Its first row was drawn without knowing how high the ground is here.
			WAITING.add(ChunkPos.pack(pos.x(), pos.z() + 1));
		});
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> forgetLevel());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(WorldMapper::close));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> close());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level != null && client.player != null) {
				long start = System.nanoTime();
				tick(client, client.level);
				long time = System.nanoTime() - start;
				timeUsed += time;
				slowest = Math.max(slowest, time);
				ticksMeasured++;
			}
		});
	}

	/** The world that is open now. In single player the map lies in the folder of the world, so it is copied, renamed and deleted together with it. */
	private static Path folder(Minecraft client) {
		if (client.getSingleplayerServer() != null) {
			return client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().resolve("bigfatmod-map");
		}
		String address = client.getCurrentServer() == null ? "unknown" : client.getCurrentServer().ip;
		return FabricLoader.getInstance().getGameDir().resolve("bigfatmod-map").resolve(address.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.-]", "_"));
	}

	private static void open(Minecraft client) {
		if (store == null) {
			Path folder = folder(client);
			store = new MapStore(folder);
			places = new Places(folder.resolve("places.json"));
		}
	}

	private static void close() {
		forgetLevel();
		marks = MapMarks.NONE;
		places = null;
		if (store != null) {
			store.close();
			store = null;
		}
	}

	private static void forgetLevel() {
		WAITING.clear();
		Arrays.fill(IN_WINDOW, NO_CHUNK);
		mapped = null;
		caveReady = false;
		caveWorking = false;
		belowGround = 0;
	}

	@Nullable
	static MapStore store() {
		return store;
	}

	static void drawn(long time) {
		drawTime += time;
		frames++;
	}

	/** In milliseconds: in all ticks together since the last call, in the slowest one, in an average one, and to draw the minimap once. */
	public static double[] takeTimes() {
		double[] times = {timeUsed / 1e6, slowest / 1e6, ticksMeasured == 0 ? 0 : timeUsed / 1e6 / ticksMeasured, frames == 0 ? 0 : drawTime / 1e6 / frames};
		timeUsed = 0;
		slowest = 0;
		ticksMeasured = 0;
		drawTime = 0;
		frames = 0;
		return times;
	}

	@Nullable
	public static Places places() {
		return places;
	}

	/** Only what can be seen from above changes the map. */
	public static void changed(ClientLevel level, BlockPos pos, BlockState before, BlockState after) {
		if (before.getBlock() == after.getBlock() || level != Minecraft.getInstance().level) {
			return;
		}
		if (pos.getY() >= level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 2) {
			WAITING.add(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
		}
	}

	public static MapMarks marks() {
		return marks;
	}

	private static void tick(Minecraft client, ClientLevel level) {
		open(client);
		if (chunkImage == null) {
			chunkImage = new NativeImage(CHUNK, CHUNK, false);
			window = new MapTexture("Minimap", WINDOW);
			caveWindow = new MapTexture("Minimap of a cave", CAVE_WINDOW);
			caveImage = new NativeImage(CAVE_WINDOW, CAVE_WINDOW, true);
			Arrays.fill(IN_WINDOW, NO_CHUNK);
		}
		if (mapped != level) {
			mapped = level;
			Arrays.fill(IN_WINDOW, NO_CHUNK);
		}
		ticks++;
		BlockPos feet = client.player.blockPosition();
		if (!level.dimensionType().hasCeiling()) {
			paintWaiting(level, feet);
		}
		look(level, feet);
		if (Setting.MINIMAP.isOn()) {
			moveWindow(level, feet);
		}
		if (ticks % SAVE_EVERY == 0) {
			store.save();
		}
		if (ticks % CLEAN_EVERY == 0) {
			store.clean();
		}
	}

	private static void paintWaiting(ClientLevel level, BlockPos feet) {
		long start = System.nanoTime();
		int tries = WAITING.size();
		while (tries-- > 0 && System.nanoTime() - start < TIME) {
			long packed = WAITING.removeFirstLong();
			int x = ChunkPos.getX(packed);
			int z = ChunkPos.getZ(packed);
			LevelChunk chunk = ChunkPainter.chunk(level, x, z);
			if (chunk == null || chunk.isEmpty()) {
				continue;
			}
			PAINTER.paint(level, chunk, COLORS);
			if (store.write(level.dimension(), x, z, COLORS)) {
				refresh(x, z);
			} else {
				WAITING.add(packed);
			}
		}
	}

	/** Makes the minimap copy this chunk again. */
	private static void refresh(int x, int z) {
		IN_WINDOW[Math.floorMod(z, WINDOW_CHUNKS) * WINDOW_CHUNKS + Math.floorMod(x, WINDOW_CHUNKS)] = NO_CHUNK;
	}

	private static void moveWindow(ClientLevel level, BlockPos feet) {
		int left = (feet.getX() >> 4) - WINDOW_CHUNKS / 2;
		int top = (feet.getZ() >> 4) - WINDOW_CHUNKS / 2;
		for (int z = top; z < top + WINDOW_CHUNKS; z++) {
			for (int x = left; x < left + WINDOW_CHUNKS; x++) {
				int column = Math.floorMod(x, WINDOW_CHUNKS);
				int row = Math.floorMod(z, WINDOW_CHUNKS);
				long packed = ChunkPos.pack(x, z);
				if (IN_WINDOW[row * WINDOW_CHUNKS + column] != packed && store.copy(level.dimension(), x, z, chunkImage)) {
					window.write(chunkImage, column * CHUNK, row * CHUNK);
					IN_WINDOW[row * WINDOW_CHUNKS + column] = packed;
				}
			}
		}
	}

	/** Looks around in a cave. In the Nether that is the whole map, because from above there is only bedrock. */
	private static void look(ClientLevel level, BlockPos feet) {
		boolean nether = level.dimensionType().hasCeiling();
		BlockPos eyes = feet.above();
		boolean below = !nether && Setting.MINIMAP_CAVES.isOn() && Setting.MINIMAP.isOn()
			&& level.getBrightness(LightLayer.SKY, eyes) == 0
			&& level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) > eyes.getY();
		belowGround = Math.clamp(belowGround + (below ? 1 : -1), 0, CAVE_DELAY);
		if (!nether && belowGround == 0) {
			caveWorking = false;
			caveReady = false;
			return;
		}
		if (caveWorking) {
			if (cave.work(level, CAVE_COLUMNS)) {
				caveWorking = false;
				caveWait = CAVE_EVERY;
				CaveView before = caveDone;
				caveDone = cave;
				cave = before;
				if (nether) {
					storeCave(level);
				} else {
					showCave();
				}
			}
		} else if (--caveWait <= 0) {
			cave.start(level, feet);
			caveWorking = true;
		}
	}

	private static void showCave() {
		caveImage.fillRect(0, 0, CAVE_WINDOW, CAVE_WINDOW, 0);
		int left = caveDone.start().getX() - CaveView.RADIUS;
		int top = caveDone.start().getZ() - CaveView.RADIUS;
		for (int z = 0; z < CaveView.SIZE; z++) {
			for (int x = 0; x < CaveView.SIZE; x++) {
				caveImage.setPixel(Math.floorMod(left + x, CAVE_WINDOW), Math.floorMod(top + z, CAVE_WINDOW), caveDone.color(x, z));
			}
		}
		caveWindow.write(caveImage, 0, 0);
		caveReady = true;
	}

	private static void storeCave(ClientLevel level) {
		int left = caveDone.start().getX() - CaveView.RADIUS;
		int top = caveDone.start().getZ() - CaveView.RADIUS;
		for (int chunkZ = top >> 4; chunkZ <= top + CaveView.SIZE - 1 >> 4; chunkZ++) {
			for (int chunkX = left >> 4; chunkX <= left + CaveView.SIZE - 1 >> 4; chunkX++) {
				boolean any = false;
				for (int i = 0; i < COLORS.length; i++) {
					int x = chunkX * CHUNK + i % CHUNK - left;
					int z = chunkZ * CHUNK + i / CHUNK - top;
					boolean inside = x >= 0 && z >= 0 && x < CaveView.SIZE && z < CaveView.SIZE;
					COLORS[i] = inside ? caveDone.color(x, z) : 0;
					any |= COLORS[i] != 0;
				}
				if (any && store.write(level.dimension(), chunkX, chunkZ, COLORS)) {
					refresh(chunkX, chunkZ);
				}
			}
		}
	}

	/** True if the minimap shows a cave now and not the ground above it. */
	public static boolean isInCave() {
		return caveReady && belowGround > 0;
	}

	@Nullable
	static MapTexture window() {
		return isInCave() ? caveWindow : window;
	}

	/** Whether the cave on the minimap goes on at this place, so that nothing behind a wall is given away. */
	static boolean isInView(BlockPos pos) {
		int x = pos.getX() - caveDone.start().getX() + CaveView.RADIUS;
		int z = pos.getZ() - caveDone.start().getZ() + CaveView.RADIUS;
		if (x < 0 || z < 0 || x >= CaveView.SIZE || z >= CaveView.SIZE) {
			return false;
		}
		int floor = caveDone.floors()[z * CaveView.SIZE + x];
		return caveDone.isFloor(x, z) && pos.getY() >= floor - 2 && pos.getY() <= floor + 8;
	}

	static boolean isNether(Level level) {
		return level.dimensionType().hasCeiling();
	}
}
