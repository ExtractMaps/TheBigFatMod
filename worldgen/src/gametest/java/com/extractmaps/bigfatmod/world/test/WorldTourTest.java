package com.extractmaps.bigfatmod.world.test;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.extractmaps.bigfatmod.world.WorldBlocks;
import com.extractmaps.bigfatmod.world.WorldItems;
import com.extractmaps.bigfatmod.world.gen.OverworldLayout;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/** Makes a normal world, visits every biome and a cottage, and takes pictures to look at. Set TOUR to visit only some stops. */
public class WorldTourTest implements FabricClientGameTest {
	private static final String TOUR = System.getenv().getOrDefault("TOUR", "");
	private static final String SEED = System.getenv().getOrDefault("TOUR_SEED", "hearthlands");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (wanted("menu")) {
			context.clickScreenButton("menu.singleplayer");
			context.waitForScreen(net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.class);
			// The middle one of the three tabs.
			context.getInput().setCursorPos(428, 28);
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(5);
			context.takeScreenshot("menu");
			context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
			if (TOUR.equals("menu")) {
				return;
			}
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(SEED)).create()) {
			var server = world.getServer();
			server.runCommand("gamemode spectator @a");
			server.runCommand("gamerule minecraft:advance_time false");
			server.runCommand("time set 3000");
			server.runCommand("weather clear");
			context.runOnClient(client -> {
				client.options.renderDistance().set(10);
				client.options.broadcastOptions();
				client.gui.hud.toggle();
			});
			for (ResourceKey<Biome> biome : OverworldLayout.ALL) {
				String name = biome.identifier().getPath();
				if (wanted(name)) {
					BlockPos pos = server.computeOnServer(s -> inside(s.overworld(), biome));
					shoot(context, world, pos.atY(ground(world, pos) + 26), 0, 24, name + "_above");
					int reeds = server.computeOnServer(s -> {
						int found = 0;
						for (BlockPos at : BlockPos.betweenClosed(pos.offset(-64, -10, -64), pos.offset(64, 20, 64))) {
							found += s.overworld().getBlockState(at).is(WorldBlocks.REEDS) ? 1 : 0;
						}
						return found;
					});
					BigFatWorld.LOGGER.info("{} reeds near {}", reeds, name);
					BlockPos open = server.computeOnServer(s -> openSpot(s.overworld(), pos, biome));
					shoot(context, world, open, 0, 4, name + "_ground");
				}
			}
			if (wanted("cottage")) {
				BlockPos door = server.computeOnServer(s -> cottageDoor(s.overworld()));
				Direction in = server.computeOnServer(s -> s.overworld().getBlockState(door).getValue(DoorBlock.FACING));
				int yaw = (int)in.toYRot();
				shoot(context, world, door.relative(in, -10).above(4), yaw, 12, "cottage");
				shoot(context, world, door.relative(in, -9).relative(in.getClockWise(), 10).above(6), yaw - 50, 20, "cottage_side");
				shoot(context, world, door.relative(in, 1), yaw + 20, 15, "cottage_inside");
			}
			for (var place : Map.of("windmill", Blocks.GRINDSTONE, "standing_stones", Blocks.CHISELED_STONE_BRICKS, "lighthouse", Blocks.SEA_LANTERN,
				"workshop", Blocks.BLAST_FURNACE, "hot_spring_bath", Blocks.LANTERN).entrySet()) {
				if (wanted(place.getKey())) {
					BlockPos pos = server.computeOnServer(s -> nearest(s.overworld(), place.getKey(), place.getValue()));
					shoot(context, world, pos.offset(-5, 13, 20), 195, 22, place.getKey());
				}
			}
			if (wanted("waterfall")) {
				BlockPos pos = server.computeOnServer(s -> waterfall(s.overworld(), inside(s.overworld(), OverworldLayout.TERRACE_FALLS)));
				shoot(context, world, pos.offset(45, 25, 45), 135, 25, "terraces");
				for (Direction side : Direction.Plane.HORIZONTAL) {
					shoot(context, world, pos.relative(side, 16).above(4), (int)side.getOpposite().toYRot(), 15, "waterfall_" + side.getName());
				}
			}
			for (ResourceKey<Biome> coast : OverworldLayout.COASTS) {
				String name = coast.identifier().getPath() + "_sea";
				if (wanted(name)) {
					// From the water, looking back at the land.
					BlockPos[] view = server.computeOnServer(s -> seaView(s.overworld(), coast));
					shoot(context, world, view[0].atY(72), (int)Math.toDegrees(Math.atan2(view[0].getX() - view[1].getX(), view[1].getZ() - view[0].getZ())), 2, name);
				}
			}
			if (wanted("signs")) {
				for (var block : List.of(WorldBlocks.WILLOW.sign, WorldBlocks.WILLOW.hangingSign)) {
					server.runOnServer(s -> {
						var player = s.getPlayerList().getPlayers().getFirst();
						BlockPos pos = player.blockPosition().above(2);
						s.overworld().setBlock(pos, block.defaultBlockState(), 2 | 16);
						player.openTextEdit((SignBlockEntity)s.overworld().getBlockEntity(pos), net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
					});
					context.waitTicks(10);
					context.takeScreenshot(BuiltInRegistries.BLOCK.getKey(block).getPath());
					context.setScreen(() -> null);
				}
			}
			if (wanted("items")) {
				server.runCommand("gamemode survival @a");
				context.runOnClient(client -> client.gui.hud.toggle());
				List<Item> items = WorldItems.all();
				for (int page = 0; page * 36 < items.size(); page++) {
					server.runCommand("clear @a");
					items.stream().skip(page * 36L).limit(36).forEach(item -> server.runCommand("give @a " + BuiltInRegistries.ITEM.getKey(item)));
					context.waitTicks(10);
					context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
					context.waitTicks(5);
					context.takeScreenshot("items_" + page);
					context.setScreen(() -> null);
				}
			}
		}
	}

	private static boolean wanted(String stop) {
		return TOUR.isEmpty() || TOUR.contains(stop);
	}

	/** Finds the spot with the most of the biome around and in front of it. */
	private static BlockPos inside(ServerLevel level, ResourceKey<Biome> biome) {
		BlockPos best = null;
		int most = 0;
		for (int x = -5000; x <= 5000; x += 160) {
			for (int z = -5000; z <= 5000; z += 160) {
				if (!level.getUncachedBiome(x, 70, z).is(biome)) {
					continue;
				}

				int same = 0;
				for (int dx = -96; dx <= 96; dx += 32) {
					for (int dz = -32; dz <= 160; dz += 32) {
						same += level.getUncachedBiome(x + dx, 70, z + dz).is(biome) ? 1 : 0;
					}
				}
				if (same > most) {
					most = same;
					best = new BlockPos(x, 70, z);
				}
			}
		}
		if (best == null) {
			throw new AssertionError(biome + " is not in this world");
		}
		BigFatWorld.LOGGER.info("{} at {}, {} of 49", biome.identifier(), best, most);
		return best;
	}

	/** Returns a spot at sea and a spot on the coast it looks at, where the coast is as wide as possible. */
	private static BlockPos[] seaView(ServerLevel level, ResourceKey<Biome> coast) {
		BlockPos[] best = null;
		int most = 0;
		for (int x = -5000; x <= 5000; x += 120) {
			for (int z = -5000; z <= 5000; z += 120) {
				if (!level.getUncachedBiome(x, 70, z).is(coast)) {
					continue;
				}
				for (Direction out : Direction.Plane.HORIZONTAL) {
					int seaX = x + out.getStepX() * 70;
					int seaZ = z + out.getStepZ() * 70;
					if (level.getUncachedBiome(seaX, 70, seaZ).is(net.minecraft.tags.BiomeTags.IS_OCEAN)) {
						int same = 0;
						for (int side = -80; side <= 80; side += 20) {
							same += level.getUncachedBiome(x + out.getStepZ() * side, 70, z + out.getStepX() * side).is(coast) ? 1 : 0;
						}
						if (same > most) {
							most = same;
							best = new BlockPos[] {new BlockPos(seaX, 70, seaZ), new BlockPos(x, 70, z)};
						}
					}
				}
			}
		}
		if (best == null) {
			throw new AssertionError(coast + " never meets the sea");
		}
		return best;
	}

	/** Finds a place at eye height with nothing in front of it. */
	private static BlockPos openSpot(ServerLevel level, BlockPos from, ResourceKey<Biome> biome) {
		for (int i = 0; i < 1200; i++) {
			BlockPos pos = from.offset(i % 20 * 3 - 30, 0, 16 + i / 20 * 2);
			level.getChunk(pos);
			BlockPos eye = pos.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) + 1);
			boolean open = level.getBiome(eye).is(biome) && level.getBlockState(eye.below(2)).isSolidRender() && !level.getBlockState(eye.below(2)).is(net.minecraft.tags.BlockTags.LEAVES);
			for (BlockPos ahead : BlockPos.betweenClosed(eye.offset(-2, 0, 0), eye.offset(2, 1, 9))) {
				open &= level.getBlockState(ahead).isAir();
			}
			if (open) {
				return eye;
			}
		}
		return from.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, from.getX(), from.getZ()) + 2);
	}

	/** Finds the tallest column of falling water near a place. */
	private static BlockPos waterfall(ServerLevel level, BlockPos near) {
		BlockPos best = near;
		int tallest = 0;
		int streams = 0;
		for (BlockPos column : BlockPos.betweenClosed(near.offset(-112, 0, -112), near.offset(112, 0, 112))) {
			level.getChunk(column);
			int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
			int fall = 0;
			if (top > 70 && level.getBlockState(column.atY(top)).is(Blocks.WATER)) {
				streams++;
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos next = column.relative(side, 2);
					fall = Math.max(fall, top - level.getHeight(Heightmap.Types.OCEAN_FLOOR, next.getX(), next.getZ()));
				}
			}
			if (fall > tallest) {
				tallest = fall;
				best = column.atY(top);
			}
		}
		BigFatWorld.LOGGER.info("waterfall of {} at {}, {} columns with high water", tallest, best, streams);
		return best;
	}

	private static BlockPos nearest(ServerLevel level, String place, Block middle) {
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, BigFatWorld.id(place)));
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 100, false);
		if (found == null) {
			throw new AssertionError("no " + place + " in this world");
		}
		BlockPos start = found.getFirst();
		for (BlockPos pos : BlockPos.betweenClosed(start.getX() - 20, 50, start.getZ() - 20, start.getX() + 36, 250, start.getZ() + 36)) {
			if (level.getBlockState(pos).is(middle)) {
				return pos.immutable();
			}
		}
		throw new AssertionError(place + " at " + start + " has no " + middle);
	}

	/** Returns the door of the nearest cottage. */
	private static BlockPos cottageDoor(ServerLevel level) {
		var cottage = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, BigFatWorld.id("cottage")));
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(cottage), BlockPos.ZERO, 100, false);
		if (found == null) {
			throw new AssertionError("no cottage in this world");
		}
		BlockPos start = found.getFirst();
		for (BlockPos pos : BlockPos.betweenClosed(start.getX() - 16, 40, start.getZ() - 16, start.getX() + 32, 250, start.getZ() + 32)) {
			if (level.getBlockState(pos).is(WorldBlocks.WILLOW.door)) {
				BigFatWorld.LOGGER.info("cottage door at {}", pos);
				return pos.immutable();
			}
		}
		var starts = level.structureManager().startsForStructure(start.getX() >> 4, start.getZ() >> 4, cottage.value());
		throw new AssertionError("no door in the cottage at " + start + ": " + starts.stream().map(s -> s.getBoundingBox().toString()).toList());
	}

	private static int ground(TestSingleplayerContext world, BlockPos pos) {
		return world.getServer().computeOnServer(s -> {
			s.overworld().getChunk(pos);
			return s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
		});
	}

	private static void shoot(ClientGameTestContext context, TestSingleplayerContext world, BlockPos pos, int yaw, int pitch, String picture) {
		world.getServer().runCommand("tp @a %.1f %d %.1f %d %d".formatted(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, pitch));
		context.waitTicks(10);
		int loaded = -1;
		int ticks = 0;
		// Waits until no more chunks arrive. The last ring around the view may never be sent, so a fixed number does not work.
		for (int now = 0; now != loaded && ticks < 1200; ticks += 40) {
			loaded = now;
			context.waitTicks(40);
			now = context.computeOnClient(client -> client.level.getChunkSource().getLoadedChunksCount());
		}
		for (int i = 0; i < 200 && !context.computeOnClient(client -> client.levelRenderer.hasRenderedAllSections()); i++) {
			context.waitTick();
		}
		BigFatWorld.LOGGER.info("{}: {} chunks in {} ticks", picture, loaded, ticks);
		context.waitTicks(5);
		context.takeScreenshot(TestScreenshotOptions.of(picture).withSize(1280, 720));
	}
}
