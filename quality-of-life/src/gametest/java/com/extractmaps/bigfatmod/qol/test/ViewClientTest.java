package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.client.ClientSettings;
import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.camera.Zoom;
import com.extractmaps.bigfatmod.qol.client.worlds.FavouriteWorlds;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The features that change the view and the menus. */
public class ViewClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.runs("view")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setName("My first world")).create()) {
			context.waitTicks(5);
		}
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setName("Testing things")).create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule minecraft:spawn_mobs false");
			server.runCommand("fill -8 99 -8 8 99 20 grass_block");
			server.runCommand("setblock 0 100 14 target");
			server.runCommand("fill -7 100 10 -7 104 10 oak_log");
			server.runCommand("fill -8 105 6 -3 107 13 oak_leaves[persistent=true]");
			server.runCommand("tp @a 0.5 100 0.5 0 0");
			context.waitTicks(20);

			vein(context, server);
			zoom(context);
			freecam(context, server);
			chat(context, server);
			leaves(context);
			advancements(context, server);
		}
		worlds(context);
	}

	/** The server is told that the setting is on, and a right click harvests. */
	private static void vein(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("fill 4 100 4 4 103 4 oak_log");
		// Without leaves of its own it is not a tree, and stays.
		server.runCommand("setblock 4 104 4 oak_leaves");
		server.runCommand("item replace entity @a weapon.mainhand with iron_axe");
		context.waitTicks(3);
		server.runOnServer(running -> running.getPlayerList().getPlayers().getFirst().gameMode.destroyBlock(new BlockPos(4, 100, 4)));
		context.waitTicks(3);
		check(server.computeOnServer(running -> running.overworld().getBlockState(new BlockPos(4, 103, 4)).isAir()), "the whole trunk falls");

		server.runCommand("setblock 0 99 2 farmland[moisture=7]");
		server.runCommand("setblock 0 100 2 wheat[age=7]");
		server.runCommand("tp @a 0.5 100 0.5 0 40");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		picture(context, "harvest");
		check(server.computeOnServer(running -> running.overworld().getBlockState(new BlockPos(0, 100, 2))).equals(Blocks.WHEAT.defaultBlockState()), "the wheat is planted again");
		server.runCommand("setblock 0 100 2 air");
		server.runCommand("setblock 0 99 2 grass_block");
		server.runCommand("kill @e[type=item]");
		server.runCommand("clear @a");
		server.runCommand("tp @a 0.5 100 0.5 0 0");
		context.waitTicks(5);
	}

	private static void zoom(ClientGameTestContext context) {
		picture(context, "zoom_before");
		context.getInput().holdKey(Keys.ZOOM);
		context.waitFor(client -> Zoom.factor() > 3.95);
		int slot = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
		picture(context, "zoom_start");
		for (int i = 0; i < 4; i++) {
			context.getInput().scroll(1);
			context.waitTick();
		}
		context.waitFor(client -> Zoom.factor() > 9.7);
		check(slot == context.computeOnClient(client -> client.player.getInventory().getSelectedSlot()), "the wheel keeps the selected item");
		picture(context, "zoom_more");
		context.getInput().releaseKey(Keys.ZOOM);
		context.waitFor(client -> Zoom.factor() == 1);
		context.getInput().scroll(1);
		context.waitTicks(2);
		check(slot != context.computeOnClient(client -> client.player.getInventory().getSelectedSlot()), "the wheel selects items again");
	}

	private static void freecam(ClientGameTestContext context, TestServerContext server) {
		Vec3 start = context.computeOnClient(client -> client.player.position());
		context.getInput().pressKey(Keys.FREECAM);
		context.waitTicks(2);
		check(context.computeOnClient(client -> Freecam.isOn()), "the freecam is on");
		context.getInput().holdKeyFor(options -> options.keyDown, 14);
		context.getInput().holdKeyFor(options -> options.keyJump, 8);
		context.getInput().moveCursor(1200, 200);
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.player.position()).distanceTo(start) < 0.01, "the player stays");
		check(context.computeOnClient(client -> Freecam.position(1)).distanceTo(start) > 3, "the camera moves");
		picture(context, "freecam");
		context.getInput().pressKey(Keys.FREECAM);
		context.waitTicks(2);
		check(!context.computeOnClient(client -> Freecam.isOn()), "the freecam is off");
		check(context.computeOnClient(client -> Math.abs(client.player.getYRot())) < 0.01, "the player looks where they looked before");
		context.getInput().pressKey(Keys.FREECAM);
		context.waitTicks(2);
		server.runCommand("damage @p 1");
		context.waitTicks(5);
		check(!context.computeOnClient(client -> Freecam.isOn()), "damage ends the freecam");
		picture(context, "freecam_after");
	}

	private static void chat(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tellraw @a \"The first message\"");
		context.waitTicks(20);
		context.runOnClient(client -> {
			client.gui.hud.getChat().addClientSystemMessage(Component.literal("The second message"));
			check(com.extractmaps.bigfatmod.qol.client.chat.SmoothChat.offset() > 4, "the chat starts lower");
		});
		context.takeScreenshot("chat_moving");
		context.waitFor(client -> com.extractmaps.bigfatmod.qol.client.chat.SmoothChat.offset() == 0);
		picture(context, "chat_still");
	}

	private static void leaves(ClientGameTestContext context) {
		context.getInput().lookAt(25, -12);
		context.waitTicks(200);
		picture(context, "falling_leaves");
	}

	private static void advancements(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("advancement grant @a everything");
		context.waitTicks(20);
		context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		context.waitTicks(5);
		picture(context, "advancements_big");
		context.getInput().resizeWindow(1600, 900);
		context.waitTicks(3);
		picture(context, "advancements_large_window");
		context.getInput().resizeWindow(854, 480);
		context.runOnClient(client -> ClientSettings.set(Setting.BIG_ADVANCEMENTS, false));
		context.setScreen(() -> null);
		context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		context.waitTicks(5);
		picture(context, "advancements_normal");
		context.runOnClient(client -> ClientSettings.set(Setting.BIG_ADVANCEMENTS, true));
		context.setScreen(() -> null);
	}

	private static void worlds(ClientGameTestContext context) {
		context.setScreen(() -> new SelectWorldScreen(new TitleScreen()));
		context.waitFor(client -> rows(client) >= 2);
		context.waitTicks(3);
		int row = context.computeOnClient(client -> row(client, "My first world"));
		check(row > 0, "the older world starts below the newer one");
		clickStar(context, row);
		picture(context, "worlds_star");
		check(context.computeOnClient(client -> row(client, "My first world")) == 0, "the favourite is at the top");
		check(context.computeOnClient(client -> !summary(client, 0).canDelete() && summary(client, 1).canDelete()), "only the favourite is protected");
		context.runOnClient(client -> list(client).setSelected(list(client).children().getFirst()));
		context.waitTicks(3);
		picture(context, "worlds_selected");
		clickStar(context, 0);
		check(context.computeOnClient(client -> row(client, "My first world")) == row, "without its star it goes back");
		context.setScreen(TitleScreen::new);
	}

	private static WorldSelectionList list(Minecraft client) {
		return client.gui.screen().children().stream().filter(WorldSelectionList.class::isInstance).map(WorldSelectionList.class::cast).findFirst().orElseThrow();
	}

	private static long rows(Minecraft client) {
		return list(client).children().stream().filter(WorldSelectionList.WorldListEntry.class::isInstance).count();
	}

	private static net.minecraft.world.level.storage.LevelSummary summary(Minecraft client, int row) {
		return ((WorldSelectionList.WorldListEntry)list(client).children().get(row)).getLevelSummary();
	}

	private static int row(Minecraft client, String name) {
		for (int i = 0; i < rows(client); i++) {
			if (summary(client, i).getLevelName().equals(name)) {
				return i;
			}
		}
		throw new AssertionError("No world called " + name);
	}

	private static void clickStar(ClientGameTestContext context, int row) {
		double[] cursor = context.computeOnClient(client -> {
			WorldSelectionList.Entry entry = list(client).children().get(row);
			double scale = client.getWindow().getGuiScale();
			return new double[] {(entry.getContentRight() - FavouriteWorlds.STAR / 2.0 - 2) * scale, (entry.getContentY() + 5) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private static void check(boolean test, String what) {
		if (!test) {
			throw new AssertionError("Not true: " + what);
		}
	}

	private static void picture(ClientGameTestContext context, String name) {
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot(name);
	}
}
