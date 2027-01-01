package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.extractmaps.bigfatmod.machine.ProcessingMenu;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Builds a small scene in a real game, checks that the turning reaches the player's side, and takes pictures to look at. */
public class TechnologyClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if ("scene".equals(System.getenv("CLIENT_TEST")) || "steam".equals(System.getenv("CLIENT_TEST"))) {
			return;
		}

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
			check(finishedSteps(server) == 2, "a new player should only have the first step of both tabs");
			showAdvancements(context, "advancements_new");

			for (int i = 0; i < 12; i++) {
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					((com.extractmaps.bigfatmod.tech.HandCrankBlockEntity)level.getBlockEntity(mill.above(2))).turn();
				});
				context.waitTicks(4);
			}
			context.takeScreenshot("scene_turning");
			float speed = context.computeOnClient(client -> ((ProcessingBlockEntity)client.level.getBlockEntity(mill)).speed());
			if (speed != 32.0F) {
				throw new AssertionError("the client sees the millstone at " + speed + " RPM");
			}

			server.runCommand("tp @a %f %d %f 35 25".formatted(x + 1.4, y + 2, z - 2.2));
			context.waitTicks(10);
			context.takeScreenshot("crank_close");

			server.runCommand("tp @a %f %d %f 0 35".formatted(x + 1.5, y + 2, z - 1.6));
			context.waitTicks(10);
			context.takeScreenshot("millstone_close");

			showWaterWheel(context, server, x + 20, y, z);
			playWithRealInput(context, server, x - 1, y, z);

			int steps = server.computeOnServer(s -> (int)s.getAdvancements().getAllAdvancements().stream().filter(TechnologyClientTest::isStep).count());
			check(finishedSteps(server) < steps, "every step was finished before the items were given");
			int given = 0;
			for (Item item : ModItems.all()) {
				// All of them together do not fit into the inventory.
				if (given++ % 30 == 29) {
					context.waitTicks(5);
					server.runCommand("clear @a");
				}
				server.runCommand("give @a " + BuiltInRegistries.ITEM.getKey(item));
			}
			context.waitTicks(10);
			context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(5);
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.waitTick();
			context.takeScreenshot("inventory");
			context.setScreen(() -> null);

			check(finishedSteps(server) == steps, "only " + finishedSteps(server) + " of the " + steps + " steps were finished");
			showAdvancements(context, "advancements_done");
			showAdvancements(context, "advancements_steam", "steam/root");

			// The normal Minecraft tabs appear next to ours once the player has started them.
			server.runCommand("give @a crafting_table");
			server.runCommand("give @a wheat");
			context.waitTicks(10);
			showAdvancements(context, "advancements_tabs");
		}

		checkTinInNormalWorld(context);
	}

	/** Water falls down the back of a wheel, which turns a millstone through a gearbox. */
	private static void showWaterWheel(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		String[][] blocks = {
			{"0 1 0", "bigfatmod:water_wheel[axis=x]"}, {"1 1 0", "bigfatmod:shaft[axis=x]"}, {"2 1 0", "bigfatmod:gearbox"},
			{"2 2 0", "bigfatmod:millstone"}, {"2 0 0", "bigfatmod:timber_frame"}, {"-1 2 2", "stone_bricks"}, {"1 2 2", "stone_bricks"},
			{"0 2 3", "stone_bricks"}, {"0 1 2", "stone_bricks"}, {"0 0 2", "stone_bricks"}, {"0 2 2", "water"},
		};
		for (String[] block : blocks) {
			String[] d = block[0].split(" ");
			server.runCommand("setblock %d %d %d %s".formatted(x + Integer.parseInt(d[0]), y + Integer.parseInt(d[1]), z + Integer.parseInt(d[2]), block[1]));
		}
		server.runCommand("gamemode spectator @a");
		server.runCommand("tp @a %f %f %f -38 22".formatted(x - 1.4, y + 1.2, z - 2.6));
		context.waitTicks(80);
		context.takeScreenshot("water_wheel");
		check(clientSpeed(context, new BlockPos(x + 2, y + 2, z)) != 0.0F, "the water wheel does not turn the millstone");
	}

	/** Uses the keyboard and mouse like a player: holds the crank, feeds the millstone through its screen, then places a shaft on it. */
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
		context.waitForScreen(ProcessingScreen.class);
		context.takeScreenshot("screen_still");
		clickSlot(context, 8, 142);
		clickSlot(context, ProcessingMenu.INPUT_X, ProcessingMenu.SLOT_Y);
		int coal = coalInMillstone(server, mill);
		check(coal == 3, "the millstone took " + coal + " coal instead of 3");

		// Someone else turns the crank while the screen is open.
		for (int i = 0; i < 42; i++) {
			server.runOnServer(s -> ((HandCrankBlockEntity)s.overworld().getBlockEntity(mill.above())).turn());
			context.waitTicks(4);
			if (i == 15) {
				context.getInput().setCursorPos(1, 1);
				context.waitTick();
				context.takeScreenshot("screen_turning");
			}
		}
		clickSlot(context, ProcessingMenu.OUTPUT_X, ProcessingMenu.SLOT_Y);
		clickSlot(context, 8, 84);
		int dust = context.computeOnClient(client -> client.player.getInventory().countItem(ModItems.COAL_DUST));
		check(dust > 0, "no coal dust could be taken out");
		// Clicking the arrow shows the recipes, in case Roughly Enough Items is there.
		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
			clickSlot(context, 80, ProcessingMenu.SLOT_Y);
			context.waitFor(client -> !(client.gui.screen() instanceof ProcessingScreen));
			context.getInput().setCursorPos(1, 1);
			context.waitTicks(20);
			context.takeScreenshot("recipes");
			// The plus button next to the first recipe, which is the one for coal, puts the items in.
			int coalBefore = coalInMillstone(server, mill);
			server.runCommand("give @a coal 1");
			context.waitTicks(5);
			context.getInput().setCursorPos(590, 241);
			// The button only notices new items after a moment.
			context.waitTicks(20);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitForScreen(ProcessingScreen.class);
			context.waitTicks(5);
			int carried = context.computeOnClient(client -> client.player.getInventory().countItem(Items.COAL));
			check(coalInMillstone(server, mill) == 1 && carried == coalBefore, "the plus button did not swap in one coal");
		}
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitFor(client -> client.gui.screen() == null);

		server.runCommand("setblock %d %d %d air".formatted(x, y + 1, z));
		server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:shaft 1");
		server.runCommand("tp @a %f %f %f 0 42".formatted(x + 0.5, y + 1.0, z - 1.3));
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		boolean placed = server.computeOnServer(s -> s.overworld().getBlockState(mill.above()).is(ModBlocks.SHAFT));
		check(placed, "a shaft cannot be placed on the millstone");
	}

	private static int coalInMillstone(TestServerContext server, BlockPos mill) {
		return server.computeOnServer(s -> ((ProcessingBlockEntity)s.overworld().getBlockEntity(mill)).getItem(0).getCount());
	}

	private static int finishedSteps(TestServerContext server) {
		return server.computeOnServer(s -> {
			var progress = s.getPlayerList().getPlayers().getFirst().getAdvancements();
			return (int)s.getAdvancements()
				.getAllAdvancements()
				.stream()
				.filter(TechnologyClientTest::isStep)
				.filter(step -> progress.getOrStartProgress(step).isDone())
				.count();
		});
	}

	private static boolean isStep(AdvancementHolder step) {
		return step.id().getNamespace().equals("bigfatmod") && step.id().getPath().matches("(technology|steam)/.*");
	}

	private static void showAdvancements(ClientGameTestContext context, String picture) {
		showAdvancements(context, picture, "technology/root");
	}

	private static void showAdvancements(ClientGameTestContext context, String picture, String tab) {
		context.setScreen(() -> new AdvancementsScreen(net.minecraft.client.Minecraft.getInstance().player.connection.getAdvancements()));
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			ClientAdvancements advancements = client.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(BigFatMod.id(tab)), true);
		});
		context.getInput().setCursorPos(1, 1);
		context.waitTicks(3);
		context.takeScreenshot(picture);
		context.setScreen(() -> null);
	}

	/** Clicks a slot of the open 176 by 166 screen, given the slot's place on it. */
	private static void clickSlot(ClientGameTestContext context, int slotX, int slotY) {
		double[] cursor = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
			return new double[] {(left + slotX + 8) * scale, (top + slotY + 8) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private static float clientSpeed(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> ((ProcessingBlockEntity)client.level.getBlockEntity(pos)).speed());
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
