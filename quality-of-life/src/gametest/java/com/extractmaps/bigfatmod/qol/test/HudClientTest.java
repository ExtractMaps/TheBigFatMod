package com.extractmaps.bigfatmod.qol.test;

import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import com.extractmaps.bigfatmod.qol.client.Choice;
import com.extractmaps.bigfatmod.qol.client.ClientSettings;
import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.hud.HudPart;
import com.extractmaps.bigfatmod.qol.client.hud.MovePartsScreen;
import com.extractmaps.bigfatmod.qol.client.map.PlaceScreen;
import com.extractmaps.bigfatmod.qol.client.map.WorldMapScreen;
import com.extractmaps.bigfatmod.qol.client.map.WorldMapper;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The maps and the other parts of the screen, in a normal world with a village. */
public class HudClientTest implements FabricClientGameTest {
	private static final int X = 108;
	private static final int Z = 44;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (ClientTests.runs("hud")) {
			run(context, false);
		}
		if (ClientTests.runs("map")) {
			run(context, true);
		}
	}

	private static void run(ClientGameTestContext context, boolean maps) {
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
			settings.setSeed("bigfatmod");
			settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			save = world.getWorldSave();
			TestServerContext server = world.getServer();
			context.runOnClient(client -> client.options.renderDistance().set(8));
			context.getInput().resizeWindow(1280, 720);
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runCommand("gamerule minecraft:show_advancement_messages false");
			server.runCommand("gamerule minecraft:advance_time false");
			server.runCommand("time set 3000");
			server.runCommand("weather clear");
			server.runOnServer(running -> {
				var level = running.overworld();
				level.getChunk(X >> 4, Z >> 4);
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, X, Z);
				running.getPlayerList().getPlayers().getFirst().teleportTo(level, X + 0.5, y, Z + 0.5, Set.of(), -130, 4, true);
			});
			context.runOnClient(client -> WorldMapper.takeTimes());
			context.waitTicks(120);
			times(context, "walking into a new world");
			server.runCommand("gamemode survival @a");
			if (!maps) {
				hud(context, server);
				villager(context, server);
				looking(context, server);
				movingParts(context);
				context.getInput().resizeWindow(854, 480);
				return;
			}
			places(context, server);
			cave(context, server);
			nether(context, server);
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(40);
			check(context.computeOnClient(client -> WorldMapper.places().list().stream().anyMatch(place -> place.name().equals("Home"))), "the place was saved");
			context.getInput().pressKey(Keys.MAP);
			context.waitTicks(5);
			picture(context, "map_opened_again");
			context.setScreen(() -> null);
		}
		context.getInput().resizeWindow(854, 480);
	}

	/** A key of ours that the game already uses would do two things at once. */
	static void keys(ClientGameTestContext context) {
		context.runOnClient(client -> {
			Map<InputConstants.Key, String> used = new HashMap<>();
			for (KeyMapping key : client.options.keyMappings) {
				// Those only work together with F3.
				if (key.getName().startsWith("key.debug.")) {
					continue;
				}
				String before = used.putIfAbsent(key.getDefaultKey(), key.getName());
				if (before != null && key.getDefaultKey() != InputConstants.UNKNOWN && (key.getName().contains("bigfatmod") || before.contains("bigfatmod"))) {
					throw new AssertionError(before + " and " + key.getName() + " use the same key");
				}
			}
		});
	}

	private static void hud(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("item replace entity @a armor.head with iron_helmet[damage=30]");
		server.runCommand("item replace entity @a armor.chest with diamond_chestplate[damage=190]");
		server.runCommand("item replace entity @a armor.legs with iron_leggings[damage=140]");
		server.runCommand("item replace entity @a armor.feet with iron_boots[damage=170]");
		server.runCommand("item replace entity @a weapon.mainhand with bow[damage=200]");
		server.runCommand("item replace entity @a inventory.0 with cobblestone 64");
		server.runCommand("item replace entity @a inventory.1 with iron_ingot 42");
		server.runCommand("item replace entity @a inventory.9 with arrow 51");
		server.runCommand("item replace entity @a inventory.10 with diamond_pickaxe[damage=437]");
		server.runCommand("item replace entity @a inventory.11 with iron_sword[damage=230]");
		server.runCommand("item replace entity @a inventory.20 with bigfatmod:backpack");
		server.runCommand("effect give @a speed 84 1");
		server.runCommand("effect give @a regeneration 9");
		server.runCommand("effect give @a fire_resistance 250");
		context.waitTicks(25);
		picture(context, "hud_normal");
		context.runOnClient(client -> client.debugEntries.setStatus(DebugScreenEntries.FPS, DebugScreenEntryStatus.ALWAYS_ON));
		context.waitTicks(3);
		check(context.computeOnClient(client -> (HudPart.MINIMAP.last() != null) && (HudPart.ARMOR.last() != null)), "the parts stay beside the lines of F3 that are always on");
		picture(context, "hud_with_fps");
		context.runOnClient(client -> client.debugEntries.setOverlayVisible(true));
		context.waitTicks(3);
		check(context.computeOnClient(client -> HudPart.MINIMAP.last() == null), "the parts make way for the whole F3 screen");
		context.runOnClient(client -> {
			client.debugEntries.setOverlayVisible(false);
			client.debugEntries.setStatus(DebugScreenEntries.FPS, DebugScreenEntryStatus.NEVER);
		});
		context.waitTicks(3);
		context.getInput().pressKey(Keys.INVENTORY);
		context.waitTicks(3);
		check(Setting.INVENTORY_HUD.isOn(), "the key shows the inventory");
		picture(context, "hud_all");
		for (String style : new String[] {"bar", "numbers", "both"}) {
			context.runOnClient(client -> ClientSettings.set(Choice.DURABILITY_STYLE, style));
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			hover(context, 1, 1);
			picture(context, "durability_" + style);
			context.setScreen(() -> null);
		}
		context.runOnClient(client -> {
			ClientSettings.set(Setting.INVENTORY_HUD, false);
			ClientSettings.set(Choice.MINIMAP_SHAPE, "round");
			ClientSettings.set(Choice.MINIMAP_TURNING, "player");
		});
		context.waitTicks(3);
		picture(context, "minimap_round_turning");
		context.runOnClient(client -> {
			ClientSettings.set(Choice.MINIMAP_SHAPE, "square");
			ClientSettings.set(Setting.EFFECTS_HUD, false);
		});
		context.waitTicks(3);
		picture(context, "minimap_square_turning_game_effects");
		context.runOnClient(client -> {
			ClientSettings.set(Choice.MINIMAP_TURNING, "north");
			ClientSettings.set(Setting.EFFECTS_HUD, true);
		});
		server.runCommand("effect clear @a");
	}

	private static void hover(ClientGameTestContext context, int column, int row) {
		double[] at = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
			int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
			return new double[] {(left + 8 + column * 18 + 8) * scale, (top + 84 + row * 18 + 8) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(3);
	}

	private static void villager(ClientGameTestContext context, TestServerContext server) {
		server.runCommand(
			"execute as @p at @s run summon villager ^ ^ ^2.6 {NoAI:1b,Tags:[\"shown\"],Rotation:[50f,0f],VillagerData:{profession:\"minecraft:librarian\",level:2,type:\"minecraft:plains\"},"
				+ "Offers:{Recipes:[{buy:{id:\"minecraft:paper\",count:24},sell:{id:\"minecraft:emerald\",count:1}}]}}"
		);
		server.runCommand("clear @a bow");
		context.waitTicks(15);
		picture(context, "villager");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(MerchantScreen.class);
		context.waitTicks(3);
		picture(context, "villager_trade");
		check(context.computeOnClient(client -> client.gui.screen().getTitle().getString().endsWith(", Librarian")), "the title has the name and the job");
		context.setScreen(() -> null);
		context.runOnClient(client -> client.player.closeContainer());
		// The server has to know it before it changes the inventory.
		context.waitTicks(5);
		server.runCommand("tp @e[tag=shown] ~ -100 ~");
		server.runCommand("kill @e[tag=shown]");
	}

	/** Puts one thing after the other in front of the player. */
	private static void looking(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("item replace entity @a weapon.mainhand with iron_pickaxe");
		String at = "execute as @p at @s anchored eyes positioned ^ ^ ^2.5 align xyz run ";
		look(context, server, at + "setblock ~ ~ ~ chest{Items:[{Slot:0b,id:\"minecraft:iron_ingot\",count:42},{Slot:1b,id:\"minecraft:bread\",count:12},{Slot:2b,id:\"minecraft:iron_ingot\",count:64},"
			+ "{Slot:5b,id:\"minecraft:diamond\",count:3},{Slot:6b,id:\"minecraft:oak_log\",count:64},{Slot:7b,id:\"minecraft:coal\",count:31},{Slot:8b,id:\"minecraft:egg\",count:1}]}", "look_chest");
		look(context, server, at + "setblock ~ ~ ~ chest{LootTable:\"minecraft:chests/village/village_plains_house\"}", "look_loot_chest");
		look(context, server, at + "setblock ~ ~ ~ obsidian", "look_obsidian");
		look(context, server, at + "setblock ~ ~ ~ bee_nest[honey_level=4]", "look_bees");
		look(context, server, at + "setblock ~ ~ ~ target[power=9]", "look_signal");
		server.runCommand(at + "setblock ~ ~ ~ diamond_ore");
		context.waitTicks(5);
		context.getInput().holdKey(options -> options.keyAttack);
		context.waitTicks(9);
		picture(context, "look_mining");
		context.getInput().releaseKey(options -> options.keyAttack);
		server.runCommand(at + "setblock ~ ~ ~ air");
		server.runCommand("execute as @p at @s run summon horse ^ ^ ^2 {NoAI:1b,Tame:1b,Tags:[\"shown\"]}");
		context.waitTicks(10);
		picture(context, "look_horse");
		server.runCommand("kill @e[tag=shown]");
	}

	private static void look(ClientGameTestContext context, TestServerContext server, String command, String name) {
		server.runCommand(command);
		context.waitTicks(10);
		picture(context, name);
	}

	private static void movingParts(ClientGameTestContext context) {
		context.setScreen(() -> new MovePartsScreen(null));
		context.waitTicks(3);
		picture(context, "move_before");
		ScreenRectangle map = context.computeOnClient(client -> HudPart.MINIMAP.last());
		double scale = context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		context.getInput().setCursorPos((map.left() + 20) * scale, (map.top() + 20) * scale);
		context.waitTicks(2);
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos(60 * scale, 150 * scale);
		context.waitTicks(2);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.getInput().scroll(-1);
		context.waitTicks(2);
		picture(context, "move_after");
		ScreenRectangle moved = context.computeOnClient(client -> HudPart.MINIMAP.last());
		check(Math.abs(moved.left() - 40) <= 1 && moved.width() < map.width(), "the map is where it was dropped, and smaller: " + moved);
		context.setScreen(() -> null);
		context.runOnClient(client -> ClientSettings.load());
		context.waitTicks(3);
		check(context.computeOnClient(client -> HudPart.MINIMAP.last()).equals(moved), "the map stays there");
		context.getInput().resizeWindow(1600, 900);
		context.waitTicks(3);
		picture(context, "move_other_window");
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(client -> {
			HudPart.MINIMAP.reset();
			ClientSettings.save();
		});
		context.waitTicks(3);
	}

	private static void places(ClientGameTestContext context, TestServerContext server) {
		context.getInput().pressKey(Keys.NEW_PLACE);
		context.waitForScreen(PlaceScreen.class);
		context.getInput().typeChars("Home");
		context.waitTicks(2);
		picture(context, "place_new");
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(2);
		check(context.computeOnClient(client -> client.gui.screen() == null && WorldMapper.places().list().getFirst().letter().equals("H")), "Enter saves the place");

		// A waystone that was found, and a grave.
		server.runCommand("execute as @p at @s run setblock ~-6 ~ ~ bigfatmod:waystone");
		server.runOnServer(running -> {
			var player = running.getPlayerList().getPlayers().getFirst();
			var pos = player.blockPosition().offset(-6, 0, 0);
			player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		});
		context.waitTicks(5);
		context.setScreen(() -> null);
		server.runCommand("give @a bread");
		server.runCommand("kill @p");
		context.waitTicks(10);
		context.runOnClient(client -> client.player.respawn());
		context.waitTicks(10);
		context.setScreen(() -> null);
		server.runCommand("tp @a " + (X - 30) + " 90 " + (Z + 30) + " -130 15");
		server.runCommand("gamemode creative @a");
		server.runCommand("effect give @a slow_falling 5 0 true");
		context.waitTicks(30);
		check(context.computeOnClient(client -> WorldMapper.marks().waystones().size() == 1 && WorldMapper.marks().graves().size() == 1), "the waystone and the grave are on the map");
		picture(context, "markers_in_world");

		context.getInput().pressKey(Keys.MAP);
		context.waitForScreen(WorldMapScreen.class);
		context.waitTicks(3);
		picture(context, "map");
		double scale = context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		context.getInput().setCursorPos(300 * scale, 100 * scale);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitForScreen(PlaceScreen.class);
		context.getInput().typeChars("Iron Mine");
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitForScreen(WorldMapScreen.class);
		context.getInput().setCursorPos(301 * scale, 101 * scale);
		context.waitTicks(3);
		picture(context, "map_place_and_tooltip");
		for (int i = 0; i < 4; i++) {
			context.getInput().scroll(1);
			context.waitTick();
		}
		context.waitTicks(3);
		picture(context, "map_zoomed");
		for (int i = 0; i < 9; i++) {
			context.getInput().scroll(-1);
			context.waitTick();
		}
		picture(context, "map_far");
		for (int i = 0; i < 5; i++) {
			context.getInput().scroll(1);
			context.waitTick();
		}
		context.getInput().pressKey(Keys.MAP);
		context.waitTicks(2);
		check(context.computeOnClient(client -> client.gui.screen() == null), "the key closes the map");
	}

	private static void cave(ClientGameTestContext context, TestServerContext server) {
		// Two rooms deep below the ground that are not connected.
		server.runCommand("fill 90 -20 30 130 -12 62 stone");
		server.runCommand("fill 96 -18 36 112 -15 52 air");
		server.runCommand("fill 112 -18 42 124 -16 44 air");
		server.runCommand("fill 100 -19 40 104 -19 44 gold_block");
		server.runCommand("fill 96 -18 56 112 -15 60 air");
		server.runCommand("setblock 108 -18 44 torch");
		server.runCommand("summon zombie 104 -18 48 {NoAI:1b,PersistenceRequired:1b}");
		server.runCommand("summon zombie 104 -18 58 {NoAI:1b,PersistenceRequired:1b}");
		server.runCommand("effect give @a night_vision 100 0 true");
		context.runOnClient(client -> WorldMapper.takeTimes());
		server.runCommand("tp @a 108 -18 44 90 10");
		context.waitTicks(70);
		check(context.computeOnClient(client -> WorldMapper.isInCave()), "the minimap shows the cave");
		picture(context, "minimap_cave");
		times(context, "in a cave");
	}

	private static void nether(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("execute in the_nether run tp @a 6 60 6 90 10");
		context.runOnClient(client -> WorldMapper.takeTimes());
		context.waitTicks(150);
		picture(context, "nether");
		times(context, "in the Nether");
		context.getInput().pressKey(Keys.MAP);
		context.waitTicks(5);
		picture(context, "nether_map");
		context.setScreen(() -> null);
	}

	private static void times(ClientGameTestContext context, String when) {
		double[] times = context.computeOnClient(client -> WorldMapper.takeTimes());
		System.out.printf("MAP TIMES %s: %.1f ms in total, %.2f ms in the slowest tick, %.3f ms in an average one, %.3f ms to draw it%n", when, times[0], times[1], times[2], times[3]);
	}

	/** Pop-up messages would hide the corner with the minimap. */
	private static void picture(ClientGameTestContext context, String name) {
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot("hud_" + name);
	}

	private static void check(boolean good, String what) {
		if (!good) {
			throw new AssertionError("Not true: " + what);
		}
	}
}
