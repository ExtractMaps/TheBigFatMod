package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.DeviceScreen;
import com.extractmaps.bigfatmod.client.StationScreen;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.RedstoneMode;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluids;

/** Builds a small power plant in a real game, uses its screens like a player, and takes pictures to look at. */
public class TechnologyClientTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestServerContext server;
	private BlockPos origin;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		String part = System.getenv("CLIENT_TEST");
		if (!"tin".equals(part)) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				this.server = world.getServer();
				this.server.runCommand("gamemode spectator @a");
				this.server.runCommand("time set noon");
				this.origin = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition()).offset(0, 0, 10);
				if (!"steps".equals(part)) {
					this.buildPlant();
					this.showScreens();
					this.playWithRealInput();
				}

				this.finishEveryStep();
				this.showSettings();
			}
		}

		if (!"scene".equals(part) && !"steps".equals(part)) {
			this.checkTinInNormalWorld();
		}
	}

	private void buildPlant() {
		for (int x = -8; x <= 8; x++) {
			for (int z = -4; z <= 7; z++) {
				this.set("%d -1 %d".formatted(x, z), "smooth_stone");
			}
		}

		// Machines around a generator on the left, in two rows.
		String[][] blocks = {
			{"-5 0 2", "fuel_generator[facing=north]"}, {"-4 0 2", "crusher[facing=north]"}, {"-3 0 2", "plate_press[facing=north]"}, {"-2 0 2", "small_battery"}, {"-2 1 2", "small_battery"}, {"-2 2 2", "small_battery"},
			{"-5 1 2", "alloy_smelter[facing=north]"}, {"-4 1 2", "electric_furnace[facing=north]"}, {"-3 1 2", "machine_hull"}, {"-6 0 2", "basic_frame"}, {"-6 1 2", "hull_plating"},
			{"3 1 4", "steam_turbine[facing=north]"}, {"4 1 4", "large_battery"}, {"4 2 4", "large_battery"}, {"4 0 4", "large_battery"}, {"3 0 4", "machine_hull"}, {"7 0 2", "creative_battery"},
			{"3 2 4", "basic_frame"}, {"2 2 4", "fluid_pipe"},
			{"5 0 1", "pump[facing=east]"}, {"6 0 1", "fluid_pipe"}, {"6 1 1", "valve[axis=y]"}, {"6 2 1", "tank"}, {"6 3 1", "tank"}, {"7 0 1", "fluid_pipe"}, {"8 0 1", "crusher[facing=north]"},
		};
		for (String[] block : blocks) {
			this.set(block[0], "bigfatmod:" + block[1]);
		}

		for (int x = -1; x <= 1; x++) {
			for (int z = 3; z <= 5; z++) {
				this.set("%d 0 %d".formatted(x, z), "bigfatmod:firebox[facing=north]");
				for (int y = 1; y <= 3; y++) {
					this.set("%d %d %d".formatted(x, y, z), "bigfatmod:boiler_casing");
				}
			}

			this.fill("%d 0 3".formatted(x), 0, "coal 8");
		}

		this.pour("0 1 3", 6);
		this.pour("6 2 1", 11);
		this.set("2 1 4", "bigfatmod:fluid_pipe");
		this.fill("-5 0 2", 0, "coal 20");
		this.fill("-4 0 2", 0, "raw_iron 30");
		this.fill("-3 0 2", 0, "gold_ingot 30");
		this.fill("-5 1 2", 0, "bigfatmod:coal_dust 30");
		this.fill("-5 1 2", 1, "iron_ingot 30");
		this.fill("-4 1 2", 0, "sand 30");
		this.fill("-4 1 2", 1, "raw_gold 30");
		this.fill("-4 1 2", 2, "beef 30");
		this.look(0.5, 4.0, -5, 0, 22);
		this.context.waitTicks(260);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.waitTick();
		this.context.takeScreenshot("plant");
		this.look(-3.3, 2.3, -0.9, 8, 18);
		this.context.waitTicks(10);
		this.context.takeScreenshot("machines");
		this.look(4.6, 3.2, 0.2, 10, 18);
		this.context.waitTicks(10);
		this.context.takeScreenshot("turbine");
		this.look(6.0, 2.8, -2.4, 0, 18);
		this.context.waitTicks(10);
		this.context.takeScreenshot("pipes");
		boolean lit = this.context.computeOnClient(client -> client.level.getBlockState(this.at("-4 0 2")).getValue(com.extractmaps.bigfatmod.machine.MachineBlock.LIT));
		check(lit, "the crusher does not look busy on the player's side");
	}

	private void showScreens() {
		this.server.runCommand("gamemode creative @a");
		this.screen("-5 0 2", "screen_generator", DeviceScreen.class);
		this.screen("-4 0 2", "screen_crusher", DeviceScreen.class);
		this.screen("-5 1 2", "screen_smelter", DeviceScreen.class);
		this.screen("-4 1 2", "screen_furnace", DeviceScreen.class);
		this.screen("3 1 4", "screen_turbine", DeviceScreen.class);
		this.screen("4 1 4", "screen_battery", DeviceScreen.class);
		this.screen("0 2 3", "screen_boiler", StationScreen.class);
		this.screen("0 0 3", "screen_firebox", StationScreen.class);
	}

	/** Places a machine, feeds it, sets its buttons and looks up its recipes, all with the mouse and keyboard. */
	private void playWithRealInput() {
		this.server.runCommand("gamemode survival @a");
		this.server.runCommand("clear @a");
		BlockPos pos = this.at("-4 0 -3");
		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:alloy_smelter 1");
		this.look(-3.5, 1.62, -5.2, 0, 32);
		this.context.waitTicks(10);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitTicks(5);
		check(this.server.computeOnServer(s -> s.overworld().getBlockState(pos).is(ModBlocks.ALLOY_SMELTER)), "the smelter was not placed");

		this.server.runCommand("item replace entity @a weapon.mainhand with copper_ingot 9");
		this.look(-3.5, 1.62, -5.2, 0, 32);
		this.context.waitTicks(5);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitForScreen(DeviceScreen.class);
		this.click(8 + 8, 142 + 8);
		this.click(DeviceMenu.inputX(Device.ALLOY_SMELTER, 1) + 8, DeviceMenu.SLOT_Y + 8);
		this.click(-12, 16);
		this.click(-12, 38);
		this.context.waitTicks(5);
		DeviceMenu menu = this.context.computeOnClient(client -> (DeviceMenu)client.player.containerMenu);
		check(menu.getSlot(1).getItem().getCount() == 9, "the smelter did not take the copper");
		check(menu.mode() == RedstoneMode.WITH_SIGNAL && menu.ejects(), "the buttons beside the screen do not work");
		this.context.takeScreenshot("screen_buttons");

		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
			this.server.runCommand("give @a bigfatmod:tin_ingot 3");
			this.click(90, 52);
			this.context.waitFor(client -> !(client.gui.screen() instanceof DeviceScreen));
			this.context.getInput().setCursorPos(1, 1);
			this.context.waitTicks(20);
			this.context.takeScreenshot("recipes");
			this.context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			this.context.waitTicks(5);
		}

		this.context.setScreen(() -> null);
	}

	private void finishEveryStep() {
		this.server.runCommand("clear @a");
		this.server.runCommand("advancement revoke @a everything");
		this.context.waitTicks(30);
		check(this.finishedSteps() <= 1, "a new player should only have the first step");
		int given = 0;
		for (Item item : ModItems.all()) {
			if (given == 1) {
				this.context.waitTicks(50);
				this.context.takeScreenshot("tip");
			}

			// All of them together do not fit into the inventory.
			if (given++ % 30 == 29) {
				this.context.waitTicks(5);
				this.server.runCommand("clear @a");
			}

			this.server.runCommand("give @a " + BuiltInRegistries.ITEM.getKey(item));
		}

		// The world generation mod may have brought this one.
		this.server.runCommand("give @a bigfatmod:hull_plating");
		this.context.waitTicks(10);
		this.context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		this.context.waitTicks(5);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.waitTick();
		this.context.takeScreenshot("inventory");
		this.context.setScreen(() -> null);

		int steps = this.server.computeOnServer(s -> (int)s.getAdvancements().getAllAdvancements().stream().filter(TechnologyClientTest::isStep).count());
		check(this.finishedSteps() == steps, "only " + this.finishedSteps() + " of the " + steps + " steps were finished");
		this.context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		this.context.runOnClient(client -> {
			client.gui.toastManager().clear();
			ClientAdvancements advancements = client.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(BigFatMod.id("power/root")), true);
		});
		this.context.getInput().setCursorPos(427, 240);
		this.context.waitTicks(3);
		this.context.takeScreenshot("progression");
		this.context.setScreen(() -> null);
	}

	/** The quality of life mod has the settings screen, and we only fill a tab of it. */
	private void showSettings() {
		if (!FabricLoader.getInstance().isModLoaded("bigfatmod_qol")) {
			return;
		}

		this.context.setScreen(() -> {
			try {
				return (Screen)Class.forName("com.extractmaps.bigfatmod.qol.client.SettingsScreen").getConstructor(Screen.class).newInstance((Screen)null);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		this.context.waitTicks(3);
		this.context.getInput().setCursorPos(560, 30);
		this.context.waitTick();
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(5);
		this.context.takeScreenshot("settings");
		this.context.setScreen(() -> null);
	}

	private int finishedSteps() {
		return this.server.computeOnServer(s -> {
			var progress = s.getPlayerList().getPlayers().getFirst().getAdvancements();
			return (int)s.getAdvancements().getAllAdvancements().stream().filter(TechnologyClientTest::isStep).filter(step -> progress.getOrStartProgress(step).isDone()).count();
		});
	}

	private static boolean isStep(AdvancementHolder step) {
		return step.id().getNamespace().equals("bigfatmod") && step.id().getPath().startsWith("power/");
	}

	private void screen(String offset, String picture, Class<? extends Screen> type) {
		BlockPos pos = this.at(offset);
		this.server.runCommand("tp @a %d %d %d 0 20".formatted(pos.getX(), pos.getY() + 1, pos.getZ() - 4));
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((MenuProvider)s.overworld().getBlockEntity(pos)));
		this.context.waitForScreen(type);
		this.context.getInput().setCursorPos(1, 1);
		this.context.waitTicks(3);
		this.context.takeScreenshot(picture);
		this.context.setScreen(() -> null);
	}

	/** Clicks a place on the open 176 by 166 screen. */
	private void click(int x, int y) {
		double[] cursor = this.context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			return new double[] {((client.getWindow().getGuiScaledWidth() - 176) / 2 + x) * scale, ((client.getWindow().getGuiScaledHeight() - 166) / 2 + y) * scale};
		});
		this.context.getInput().setCursorPos(cursor[0], cursor[1]);
		this.context.waitTick();
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(3);
	}

	private void fill(String offset, int slot, String items) {
		BlockPos pos = this.at(offset);
		this.server.runCommand("item replace block %d %d %d container.%d with %s".formatted(pos.getX(), pos.getY(), pos.getZ(), slot, items));
	}

	private void pour(String offset, int buckets) {
		BlockPos pos = this.at(offset);
		this.server.runOnServer(s -> {
			try (Transaction transaction = Transaction.openOuter()) {
				FluidStorage.SIDED.find(s.overworld(), pos, Direction.UP).insert(FluidVariant.of(Fluids.WATER), buckets * FluidConstants.BUCKET, transaction);
				transaction.commit();
			}
		});
	}

	private BlockPos at(String offset) {
		String[] d = offset.split(" ");
		return this.origin.offset(Integer.parseInt(d[0]), Integer.parseInt(d[1]), Integer.parseInt(d[2]));
	}

	private void set(String offset, String block) {
		BlockPos pos = this.at(offset);
		this.server.runCommand("setblock %d %d %d %s".formatted(pos.getX(), pos.getY(), pos.getZ(), block));
	}

	private void look(double x, double eyeY, double z, float yaw, float pitch) {
		this.server.runCommand(
			String.format(Locale.ROOT, "tp @a %f %f %f %f %f", this.origin.getX() + x, this.origin.getY() + eyeY - 1.62, this.origin.getZ() + z, yaw, pitch)
		);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	/** Counts tin in the chunks around spawn of a normal world. */
	private void checkTinInNormalWorld() {
		try (TestSingleplayerContext world = this.context.worldBuilder().setUseConsistentSettings(false).create()) {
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
