package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.tech.MillstoneBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Builds a small scene in a real game, checks that the turning reaches the player's side, and takes pictures to look at. */
public class TechnologyClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode creative @a");
			server.runCommand("time set noon");
			BlockPos origin = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());
			int x = origin.getX();
			int y = origin.getY();
			int z = origin.getZ() + 4;
			server.runCommand("fill %d %d %d %d %d %d smooth_stone".formatted(x - 6, y - 1, z - 6, x + 6, y - 1, z + 4));
			String[][] blocks = {
				{"-1 0 0", "millstone"}, {"-1 1 0", "hand_crank[facing=up]"},
				{"1 0 0", "millstone"}, {"1 1 0", "shaft[axis=y]"}, {"1 2 0", "hand_crank[facing=up]"},
				{"-3 0 0", "timber_frame"}, {"-3 1 0", "tin_ore"}, {"-4 0 0", "deepslate_tin_ore"},
				{"3 0 0", "timber_frame"}, {"3 1 0", "shaft[axis=x]"}, {"4 1 0", "hand_crank[facing=east]"}, {"2 1 1", "shaft[axis=z]"},
			};
			for (String[] block : blocks) {
				String[] d = block[0].split(" ");
				server.runCommand("setblock %d %d %d bigfatmod:%s".formatted(x + Integer.parseInt(d[0]), y + Integer.parseInt(d[1]), z + Integer.parseInt(d[2]), block[1]));
			}
			BlockPos mill = new BlockPos(x + 1, y, z);
			server.runCommand("item replace block %d %d %d container.0 with raw_iron 5".formatted(x + 1, y, z));
			server.runCommand("tp @a %f %d %f 0 22".formatted(x + 0.5, y + 1, z - 3.6));
			context.waitTicks(40);
			context.takeScreenshot("scene_still");

			for (int i = 0; i < 12; i++) {
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					((com.extractmaps.bigfatmod.tech.HandCrankBlockEntity)level.getBlockEntity(mill.above(2))).turn();
				});
				context.waitTicks(4);
			}
			context.takeScreenshot("scene_turning");
			float speed = context.computeOnClient(client -> ((MillstoneBlockEntity)client.level.getBlockEntity(mill)).speed());
			if (speed != 32.0F) {
				throw new AssertionError("the client sees the millstone at " + speed + " RPM");
			}

			server.runCommand("tp @a %f %d %f 35 25".formatted(x + 1.4, y + 2, z - 2.2));
			context.waitTicks(10);
			context.takeScreenshot("crank_close");

			server.runCommand("tp @a %f %d %f 0 35".formatted(x + 1.5, y + 2, z - 1.6));
			context.waitTicks(10);
			context.takeScreenshot("millstone_close");

			playWithRealInput(context, server, x - 1, y, z);

			String[] items = {
				"tin_ore", "deepslate_tin_ore", "raw_tin", "tin_ingot", "bronze_blend", "bronze_ingot", "forge_hammer", "bronze_plate", "iron_plate", "copper_plate",
				"bronze_gear", "timber_frame", "shaft", "hand_crank", "millstone", "tin_dust", "iron_dust", "copper_dust", "gold_dust", "coal_dust", "flour"
			};
			for (String item : items) {
				server.runCommand("give @a bigfatmod:" + item);
			}
			context.waitTicks(10);
			context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(5);
			context.takeScreenshot("inventory");
			context.setScreen(() -> null);
		}

		checkTinInNormalWorld(context);
	}

	/** Uses the keyboard and mouse like a player: holds the crank, feeds the millstone, then places a shaft on it. */
	private static void playWithRealInput(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		BlockPos mill = new BlockPos(x, y, z);
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");

		// Level with the crank, looking straight at it.
		server.runCommand("tp @a %f %f %f 0 0".formatted(x + 0.5, y + 0.0, z - 1.6));
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(10);
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			check(clientSpeed(context, mill) == 32.0F, "holding the use key does not turn the crank without gaps");
		}
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(15);
		check(clientSpeed(context, mill) == 0.0F, "the crank keeps turning after letting go");

		server.runCommand("item replace entity @a weapon.mainhand with coal 3");
		server.runCommand("tp @a %f %f %f 0 50".formatted(x + 0.5, y + 0.0, z - 1.2));
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		int coal = server.computeOnServer(s -> ((MillstoneBlockEntity)s.overworld().getBlockEntity(mill)).getItem(MillstoneBlockEntity.INPUT).getCount());
		check(coal == 3, "the millstone took " + coal + " coal instead of 3");

		server.runCommand("setblock %d %d %d air".formatted(x, y + 1, z));
		server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:shaft 1");
		server.runCommand("tp @a %f %f %f 0 42".formatted(x + 0.5, y + 1.0, z - 1.3));
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		boolean placed = server.computeOnServer(s -> s.overworld().getBlockState(mill.above()).is(ModBlocks.SHAFT));
		check(placed, "a shaft cannot be placed on the millstone");
	}

	private static float clientSpeed(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> ((MillstoneBlockEntity)client.level.getBlockEntity(pos)).speed());
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	/** Counts tin in the chunks around spawn of a normal world. */
	private static void checkTinInNormalWorld(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
			int tin = world.getServer().computeOnServer(s -> {
				ServerLevel level = s.overworld();
				BlockPos center = s.getPlayerList().getPlayers().getFirst().blockPosition();
				int found = 0;
				for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 24, -24, center.getZ() - 24, center.getX() + 23, 84, center.getZ() + 23)) {
					if (level.getBlockState(pos).is(ModBlocks.TIN_ORE) || level.getBlockState(pos).is(ModBlocks.DEEPSLATE_TIN_ORE)) {
						found++;
					}
				}
				return found;
			});
			check(tin > 0, "no tin ore was generated");
		}
	}
}
