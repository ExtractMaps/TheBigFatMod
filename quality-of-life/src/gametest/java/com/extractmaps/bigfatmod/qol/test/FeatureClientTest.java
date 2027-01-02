package com.extractmaps.bigfatmod.qol.test;

import java.util.Optional;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import com.extractmaps.bigfatmod.qol.client.ClientSettings;
import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.SettingsScreen;
import com.extractmaps.bigfatmod.qol.world.VeinMining;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Uses every feature the way a player does, and takes pictures. */
public class FeatureClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.runs("feature")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule minecraft:spawn_mobs false");
			server.runCommand("tp @a 0.5 100 0.5 0 0");
			server.runCommand("fill -8 99 -8 8 99 8 smooth_stone");
			context.waitTicks(20);
			context.runOnClient(client -> client.gui.toastManager().clear());

			lookAt(context, server);
			pickUp(context, server);
			sparkle(context, server);
			veinSwitch(context, server);
			sort(context, server);
			preview(context, server);
			settings(context);
		}
	}

	private static void look(ClientGameTestContext context, TestServerContext server, String name, String command) {
		server.runCommand("fill 0 100 2 0 101 2 air");
		server.runCommand("kill @e[type=!player]");
		server.runCommand(command);
		server.runCommand("tp @a 0.5 100 0.5 0 30");
		context.waitTicks(30);
		picture(context, "look_" + name);
	}

	private static void lookAt(ClientGameTestContext context, TestServerContext server) {
		look(context, server, "chest", "setblock 0 100 2 chest");
		look(context, server, "furnace", "setblock 0 100 2 furnace{Items:[{Slot:0b,id:raw_iron,count:9},{Slot:1b,id:coal,count:9}]}");
		look(context, server, "infested", "setblock 0 100 2 infested_stone");
		server.runCommand("setblock 0 99 2 farmland[moisture=7]");
		look(context, server, "wheat", "setblock 0 100 2 wheat[age=4]");
		server.runCommand("setblock 0 99 2 smooth_stone");
		look(context, server, "cow", "summon cow 0.5 100 2.3 {NoAI:1b,Health:7f}");
		server.runCommand("bossbar add test \"Boss\"");
		server.runCommand("bossbar set test players @a");
		look(context, server, "boss", "setblock 0 100 2 beacon");
		server.runCommand("bossbar remove test");
		if (FabricLoader.getInstance().isModLoaded("bigfatmod")) {
			turningMillstone(context, server);
		}
		server.runCommand("setblock 0 100 2 air");
		server.runCommand("kill @e[type=!player]");
	}

	/** A millstone with work and a hand crank on top that someone keeps turning. */
	private static void turningMillstone(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("setblock 0 100 2 bigfatmod:millstone");
		server.runCommand("setblock 0 101 2 bigfatmod:shaft");
		server.runCommand("setblock 0 102 2 bigfatmod:hand_crank");
		for (int i = 0; i < 12; i++) {
			server.runOnServer(running -> {
				ServerPlayer player = running.getPlayerList().getPlayers().getFirst();
				if (player.level().getBlockEntity(new BlockPos(0, 100, 2)) instanceof Container mill && mill.isEmpty()) {
					mill.setItem(0, new ItemStack(Items.WHEAT, 16));
				}
				BlockPos crank = new BlockPos(0, 102, 2);
				player.level().getBlockState(crank).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(crank), Direction.UP, crank, false));
			});
			context.waitTicks(4);
		}
		picture(context, "look_millstone");
		server.runCommand("fill 0 100 2 0 102 2 air");
	}

	/** Without the messages about new recipes, which would cover what the picture is about. */
	private static void picture(ClientGameTestContext context, String name) {
		context.runOnClient(client -> client.gui.toastManager().clear());
		context.waitTick();
		context.takeScreenshot(name);
	}

	private static void pickUp(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tp @a 0.5 100 0.5 0 0");
		for (String item : new String[] {"oak_log\",count:12", "oak_log\",count:5", "gold_ingot\",count:3", "diamond\",count:2", "netherite_ingot\",count:1", "elytra\",count:1"}) {
			server.runCommand("execute at @p run summon item ~ ~ ~ {Item:{id:\"" + item + "}}");
		}
		context.waitTicks(22);
		picture(context, "pickup_list");
		context.waitTicks(100);
		picture(context, "pickup_list_gone");
		server.runCommand("clear @a");
	}

	private static void sparkle(ClientGameTestContext context, TestServerContext server) {
		String[] items = {"bread", "gold_ingot", "diamond", "lodestone", "netherite_ingot", "dragon_egg"};
		for (int i = 0; i < items.length; i++) {
			server.runCommand("summon item %s 100 5.5 {PickupDelay:32767s,Item:{id:\"%s\",count:1}}".formatted(4 - 1.4 * i, items[i]));
		}
		server.runCommand("tp @a 0.5 100 0.5 0 10");
		context.waitTicks(20);
		picture(context, "sparkle_day");
		server.runCommand("time set midnight");
		server.runCommand("tp @a 0.5 102 0.5 0 35");
		context.waitTicks(5);
		picture(context, "sparkle_night");
		server.runCommand("time set noon");
		server.runCommand("kill @e[type=item]");
	}

	private static void veinSwitch(ClientGameTestContext context, TestServerContext server) {
		check(server, "vein mining is on from the start", VeinMining::isOn);
		context.getInput().pressKey(Keys.VEIN);
		context.waitTicks(3);
		picture(context, "vein_off");
		check(server, "the key switches vein mining off", player -> !VeinMining.isOn(player));
		context.getInput().pressKey(Keys.VEIN);
		context.waitTicks(3);
		check(server, "the key switches vein mining on again", VeinMining::isOn);
	}

	private static void sort(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tp @a 0.5 100 0.5 0 30");
		server.runCommand(
			"setblock 0 100 2 chest{Items:[{Slot:4b,id:stone,count:40},{Slot:7b,id:bread,count:9},{Slot:12b,id:stone,count:30},"
				+ "{Slot:15b,id:diamond_sword,count:1},{Slot:22b,id:oak_log,count:20},{Slot:25b,id:iron_pickaxe,count:1}]}"
		);
		server.runCommand("item replace entity @a hotbar.0 with stone 7");
		server.runCommand("item replace entity @a inventory.5 with stone 33");
		server.runCommand("item replace entity @a inventory.14 with apple 3");
		server.runCommand("item replace entity @a inventory.20 with iron_sword");
		context.waitTicks(5);
		server.runOnServer(running -> {
			ServerPlayer player = running.getPlayerList().getPlayers().getFirst();
			player.openMenu((MenuProvider)player.level().getBlockEntity(new BlockPos(0, 100, 2)));
		});
		context.waitTicks(5);
		picture(context, "sort_before");
		click(context, 0);
		check(server, "the chest starts with the sword", player -> player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND_SWORD));
		click(context, 1);
		check(server, "the stone is moved", player -> player.getInventory().countItem(Items.STONE) == 7);
		click(context, 2);
		check(server, "the inventory starts with the sword", player -> player.getInventory().getItem(9).is(Items.IRON_SWORD));
		picture(context, "sort_after");
		context.runOnClient(client -> client.player.closeContainer());
		context.waitTicks(3);
		context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
		context.waitTicks(3);
		context.getInput().setCursorPos(5, 5);
		context.waitTicks(2);
		picture(context, "sort_inventory");
		context.setScreen(() -> null);
		server.runCommand("clear @a");
	}

	private static void check(TestServerContext server, String what, Predicate<ServerPlayer> test) {
		if (!server.computeOnServer(running -> test.test(running.getPlayerList().getPlayers().getFirst()))) {
			throw new AssertionError("Not true: " + what);
		}
	}

	/** Clicks one of our small buttons: 0 sorts the chest, 1 moves matching items and 2 sorts the inventory. */
	private static void click(ClientGameTestContext context, int number) {
		double[] cursor = context.computeOnClient(client -> {
			AbstractWidget button = Screens.getWidgets(client.gui.screen()).stream().filter(widget -> widget.getWidth() == 10).toList().get(number);
			double scale = client.getWindow().getGuiScale();
			return new double[] {(button.getX() + 5) * scale, (button.getY() + 5) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private static void preview(ClientGameTestContext context, TestServerContext server) {
		server.runCommand(
			"item replace entity @a hotbar.0 with light_blue_shulker_box[container=[{slot:0,item:{id:stone,count:64}},{slot:4,item:{id:diamond,count:12}},"
				+ "{slot:13,item:{id:elytra,components:{damage:200}}},{slot:26,item:{id:bread,count:5}}]]"
		);
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
		context.waitTicks(3);
		double[] cursor = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			return new double[] {((client.getWindow().getGuiScaledWidth() - 176) / 2 + 16) * scale, ((client.getWindow().getGuiScaledHeight() - 166) / 2 + 150) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTicks(4);
		picture(context, "shulker_preview");
		context.setScreen(() -> null);
	}

	/** The section of the technology mod, with the settings of {@link TestSettings} or, next to that mod, its own. */
	private static void technologySettings(ClientGameTestContext context) {
		context.setScreen(() -> new SettingsScreen(null, "technology"));
		context.waitTicks(3);
		picture(context, "settings_technology");
		if (!FabricLoader.getInstance().isModLoaded("bigfatmod")) {
			press(context, "machine sounds", 0.5);
			press(context, "pipe detail", 0.5);
			press(context, "draw distance", 0.98);
			if (!TestSettings.drawDistance.equals(2.0) || !TestSettings.machineSounds.equals(false) || !TestSettings.pipeDetail.equals("high")) {
				throw new AssertionError("The settings of the other mod did not change: " + TestSettings.machineSounds + ", " + TestSettings.pipeDetail + ", " + TestSettings.drawDistance);
			}
		}
		press(context, "biome", 0.5);
		picture(context, "settings_search");
		if (context.computeOnClient(client -> Setting.MINIMAP_BIOME.isOn())) {
			throw new AssertionError("The setting did not change");
		}
		click(context, 40, 64);
		if (context.computeOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).anyMatch(box -> !box.getValue().isEmpty()))) {
			throw new AssertionError("Choosing a category did not end the search");
		}
		context.getInput().resizeWindow(1906, 1068);
		context.waitTicks(3);
		picture(context, "settings_large");
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(3);
	}

	private static void search(ClientGameTestContext context, String text) {
		context.runOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
		context.waitTicks(2);
	}

	/** Searches for a setting and clicks on its button, this far from the left. */
	private static void press(ClientGameTestContext context, String name, double part) {
		search(context, name);
		int[] place = context.computeOnClient(client -> {
			AbstractWidget button = client.gui.screen().children().stream()
				.filter(ContainerObjectSelectionList.class::isInstance)
				.flatMap(list -> ((ContainerObjectSelectionList<?>)list).children().stream())
				.flatMap(row -> row.children().stream())
				.map(AbstractWidget.class::cast)
				.findFirst()
				.orElseThrow(() -> new AssertionError("Nothing found for " + name));
			return new int[] {button.getX() + (int)(button.getWidth() * part), button.getY() + 10};
		});
		click(context, place[0], place[1]);
	}

	private static void click(ClientGameTestContext context, int x, int y) {
		double scale = context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		context.getInput().setCursorPos(x * scale, y * scale);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private static Optional<AbstractWidget> gear(Screen screen) {
		return Screens.getWidgets(screen).stream().filter(widget -> widget.getMessage().equals(SettingsScreen.TITLE)).findFirst();
	}

	/** Opens the settings the way the button in Mod Menu does. */
	private static void modMenu(ClientGameTestContext context) {
		context.runOnClient(client -> {
			if (gear(client.gui.screen()).isPresent()) {
				throw new AssertionError("The gear is still there");
			}
			try {
				Class<?> api = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
				client.gui.setScreen((Screen)api.getMethod("createModsScreen", Screen.class).invoke(null, (Object)null));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		context.waitTicks(10);
		picture(context, "settings_mod_menu");
		context.runOnClient(client -> {
			try {
				var screen = Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, Screen.class);
				if (FabricLoader.getInstance().isModLoaded("bigfatmod") && !(screen.invoke(null, "bigfatmod", null) instanceof SettingsScreen)) {
					throw new AssertionError("The main mod has no settings in Mod Menu");
				}
				client.gui.setScreen((SettingsScreen)screen.invoke(null, "bigfatmod_qol", client.gui.screen()));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		context.waitTicks(3);
	}

	private static void settings(ClientGameTestContext context) {
		context.setScreen(() -> new PauseScreen(true));
		context.waitTicks(3);
		picture(context, "settings_pause");
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			modMenu(context);
		} else {
			int[] gear = context.computeOnClient(client -> gear(client.gui.screen()).map(widget -> new int[] {widget.getX() + 10, widget.getY() + 10}).orElseThrow());
			click(context, gear[0], gear[1]);
		}
		picture(context, "settings_screen");
		technologySettings(context);

		context.runOnClient(client -> {
			for (Setting setting : Setting.values()) {
				ClientSettings.set(setting, false);
			}
			ClientSettings.load();
			for (Setting setting : Setting.values()) {
				if (setting.isOn()) {
					throw new AssertionError(setting + " was not saved");
				}
			}
		});
		context.setScreen(() -> null);
		context.waitTicks(5);
		picture(context, "settings_all_off");
		context.runOnClient(client -> {
			for (Setting setting : Setting.values()) {
				ClientSettings.set(setting, true);
			}
		});
	}
}
