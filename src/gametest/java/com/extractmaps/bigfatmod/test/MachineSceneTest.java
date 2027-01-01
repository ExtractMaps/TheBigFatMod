package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.client.StationScreen;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.extractmaps.bigfatmod.registry.ModFluids;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.steam.StationBlockEntity;
import com.extractmaps.bigfatmod.steam.StationMenu;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Builds every kind of machine in a real game, checks that it runs on the player's side, and takes pictures to look at. */
public class MachineSceneTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestServerContext server;
	private BlockPos origin;

	@Override
	public void runTest(ClientGameTestContext context) {
		if ("player".equals(System.getenv("CLIENT_TEST"))) {
			return;
		}

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.context = context;
			this.server = world.getServer();
			this.server.runCommand("gamemode spectator @a");
			this.server.runCommand("time set noon");
			BlockPos player = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());

			this.origin = player.offset(60, 0, 10);
			this.steamWorks();
			if ("steam".equals(System.getenv("CLIENT_TEST"))) {
				return;
			}

			this.origin = player.offset(0, 0, 10);
			this.cogsAndWindmill();
			this.origin = player.offset(30, 0, 10);
			this.workshop();
		}
	}

	private void cogsAndWindmill() {
		// The windmill stands behind, and its shaft comes forward to the cogs.
		this.set("0 6 8", "bigfatmod:windmill_hub[axis=z]");
		for (int i = 1; i <= 4; i++) {
			this.set("0 %d 8".formatted(6 + i), "bigfatmod:windmill_sail[axis=z]");
			this.set("0 %d 8".formatted(6 - i), "bigfatmod:windmill_sail[axis=z]");
			this.set("%d 6 8".formatted(i), "bigfatmod:windmill_sail[axis=z]");
			this.set("%d 6 8".formatted(-i), "bigfatmod:windmill_sail[axis=z]");
			this.set("1 %d 8".formatted(6 + i), "bigfatmod:windmill_sail[axis=z]");
			this.set("-1 %d 8".formatted(6 - i), "bigfatmod:windmill_sail[axis=z]");
		}
		this.set("0 6 7", "bigfatmod:shaft[axis=z]");
		this.set("0 6 6", "bigfatmod:clutch[axis=z]");
		this.set("0 6 5", "bigfatmod:gearbox");
		this.set("0 5 5", "bigfatmod:shaft[axis=y]");
		this.set("0 4 5", "bigfatmod:shaft[axis=y]");
		this.set("0 3 5", "bigfatmod:gearbox");
		this.set("0 3 4", "bigfatmod:large_cog[axis=z]");
		this.set("1 4 4", "bigfatmod:small_cog[axis=z]");
		this.set("2 4 4", "bigfatmod:small_cog[axis=z]");
		this.set("-1 2 4", "bigfatmod:small_cog[axis=z]");
		this.set("-1 2 3", "bigfatmod:clutch[axis=z,powered=true]");
		this.look(0.5, 6, -4, 0, 5);
		this.context.waitTicks(40);
		this.context.takeScreenshot("windmill");
		this.look(0.9, 3.6, 1.2, 0, 0);
		this.context.waitTicks(10);
		this.context.takeScreenshot("cogs");
		this.check(this.speed("0 3 4") == 16.0F && this.speed("1 4 4") == -32.0F && this.speed("2 4 4") == 32.0F, "the cogs do not turn as they should");
		this.check(this.speed("-1 2 3") == 0.0F, "the powered clutch did not let go");
	}

	/** A row of machines on one shaft, with belts in front. */
	private void workshop() {
		for (int x = -6; x <= 6; x++) {
			for (int z = -1; z <= 4; z++) {
				this.set("%d -1 %d".formatted(x, z), "smooth_stone");
			}
		}

		// Each machine gets its own crank behind it or on top, turned from here.
		String[][] machines = {
			{"-5 0 2", "press", "-5 1 2", "hand_crank[facing=up]"}, {"-3 0 2", "mixer", "-3 1 2", "hand_crank[facing=up]"},
			{"-1 0 2", "saw[facing=north]", "-1 0 3", "hand_crank[facing=south]"}, {"1 0 2", "drill[facing=north]", "1 0 3", "hand_crank[facing=south]"},
		};
		for (String[] machine : machines) {
			this.set(machine[0], "bigfatmod:" + machine[1]);
			this.set(machine[2], "bigfatmod:" + machine[3]);
		}
		this.set("-1 1 2", "air");
		for (int x = 3; x <= 5; x++) {
			this.set("%d 0 1".formatted(x), "bigfatmod:belt[facing=east]");
		}
		this.set("2 0 1", "bigfatmod:hatch[facing=east]");
		this.set("6 0 1", "bigfatmod:hatch[facing=up]");
		this.set("4 0 2", "bigfatmod:hand_crank[facing=south]");
		this.set("4 0 3", "spruce_log");
		this.set("3 0 3", "air");
		this.set("5 0 4", "spruce_log");
		this.set("5 1 4", "spruce_log");
		this.set("5 1 3", "bigfatmod:tapper[facing=north,filling=2]");
		BlockPos belt = this.at("3 1 1");
		this.server.runCommand("summon item %d %d %d {Item:{id:\"bigfatmod:bronze_gear\",count:1},PickupDelay:200}".formatted(belt.getX(), belt.getY(), belt.getZ()));
		this.look(0.5, 3.2, -2.8, 0, 32);
		String[] cranks = {"-5 1 2", "-3 1 2", "-1 0 3", "1 0 3", "4 0 2"};
		for (int i = 0; i < 6; i++) {
			this.server.runOnServer(s -> {
				for (String crank : cranks) {
					((HandCrankBlockEntity)s.overworld().getBlockEntity(this.at(crank))).turn();
				}
			});
			this.context.waitTicks(4);
			if (i == 4) {
				this.context.takeScreenshot("workshop");
				this.check(this.speed("-1 0 2") != 0.0F && this.speed("3 0 1") != 0.0F, "the saw or the belt does not turn");
			}
		}

		this.server.runCommand("gamemode creative @a");
		BlockPos mixer = this.at("-3 0 2");
		this.server.runCommand("item replace block %d %d %d container.0 with bigfatmod:copper_dust 12".formatted(mixer.getX(), mixer.getY(), mixer.getZ()));
		this.server.runCommand("item replace block %d %d %d container.1 with bigfatmod:tin_dust 4".formatted(mixer.getX(), mixer.getY(), mixer.getZ()));
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((ProcessingBlockEntity)s.overworld().getBlockEntity(mixer)));
		this.context.waitForScreen(ProcessingScreen.class);
		this.context.waitTicks(3);
		this.context.takeScreenshot("mixer_screen");
		this.context.setScreen(() -> null);
	}

	/** A boiler that runs an engine and a hammer, with a forge beside it. */
	private void steamWorks() {
		for (int x = -7; x <= 7; x++) {
			for (int z = -1; z <= 7; z++) {
				this.set("%d -1 %d".formatted(x, z), "smooth_stone");
			}
		}

		for (int x = -1; x <= 1; x++) {
			for (int z = 3; z <= 5; z++) {
				this.set("%d 0 %d".formatted(x, z), "bigfatmod:firebox[facing=north]");
				for (int y = 1; y <= 3; y++) {
					this.set("%d %d %d".formatted(x, y, z), "bigfatmod:boiler_casing");
				}
			}
			this.fill("%d 0 3".formatted(x), "coal 8");
		}
		this.fill("0 0 4", "coal 8");

		String[][] blocks = {
			{"2 2 4", "fluid_pipe"}, {"3 2 4", "fluid_pipe"}, {"3 1 4", "steam_engine[facing=north]"}, {"3 1 3", "shaft[axis=z]"}, {"3 1 2", "gearbox"}, {"3 0 2", "press"}, {"4 2 4", "steam_hammer"},
			{"-3 0 4", "pump[facing=east]"}, {"-3 1 4", "hand_crank[facing=up]"}, {"-2 0 4", "fluid_pipe"}, {"-2 1 4", "fluid_pipe"},
			{"-5 0 1", "firebox[facing=north]"}, {"-5 1 1", "crucible"}, {"-4 1 1", "casting_table"}, {"-4 0 1", "steel_frame"}, {"-6 1 1", "casting_table"}, {"-6 0 1", "steel_frame"},
			{"5 0 1", "tank"}, {"5 1 1", "tank"}, {"6 0 1", "tank"}, {"6 1 1", "valve[axis=x]"}, {"7 0 1", "valve[axis=x,open=false]"}, {"-2 2 1", "boiler_casing"}, {"-2 0 1", "steel_frame"}, {"-2 1 1", "steel_frame"},
		};
		for (String[] block : blocks) {
			this.set(block[0], "bigfatmod:" + block[1]);
		}
		this.pour("0 1 3", Fluids.WATER, 6);
		this.pour("5 0 1", Fluids.WATER, 11);
		this.pour("6 0 1", ModFluids.MOLTEN_GOLD, 5);
		this.fill("-5 0 1", "coal 8");
		this.fill("-5 1 1", "iron_ingot 20");
		this.server.runCommand("item replace block %s container.1 with bigfatmod:coal_dust 20".formatted(this.text("-5 1 1")));
		this.fill("4 2 4", "iron_ingot 64");
		this.look(0.5, 4.2, -5, 0, 20);
		this.context.waitTicks(230);
		this.context.takeScreenshot("steam_works");
		this.check(this.speed("3 1 3") == 64.0F, "the engine does not turn its shaft");
		this.look(-4.5, 3.6, -1.2, 0, 40);
		this.context.waitTicks(10);
		this.context.takeScreenshot("forge");
		this.look(6.3, 3.0, 2.2, 52, 18);
		this.context.waitTicks(10);
		this.context.takeScreenshot("engine");

		this.server.runCommand("gamemode creative @a");
		this.screen("0 2 3", "boiler_screen");
		this.screen("0 0 3", "firebox_screen");
		this.screen("-5 1 1", "crucible_screen");
		this.screen("4 2 4", "hammer_screen");
		this.open("-4 1 1");
		// The middle button, for plates.
		this.clickOnScreen(158, 47);
		this.context.takeScreenshot("casting_screen");
		int mould = this.context.computeOnClient(client -> ((StationMenu)client.player.containerMenu).extra());
		this.check(mould == 1, "the plate button chose mould " + mould);
		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
			this.clickOnScreen(85, 50);
			this.context.waitFor(client -> !(client.gui.screen() instanceof StationScreen));
			this.context.waitTicks(10);
			this.context.takeScreenshot("casting_recipes");
		}
		this.context.setScreen(() -> null);
		this.server.runCommand("gamemode spectator @a");
	}

	/** Clicks a place on the open 176 by 166 screen. */
	private void clickOnScreen(int x, int y) {
		double[] cursor = this.context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			return new double[] {((client.getWindow().getGuiScaledWidth() - 176) / 2 + x) * scale, ((client.getWindow().getGuiScaledHeight() - 166) / 2 + y) * scale};
		});
		this.context.getInput().setCursorPos(cursor[0], cursor[1]);
		this.context.waitTick();
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(5);
	}

	private void open(String offset) {
		BlockPos pos = this.at(offset);
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((StationBlockEntity)s.overworld().getBlockEntity(pos)));
		this.context.waitForScreen(StationScreen.class);
		this.context.waitTicks(3);
	}

	private void screen(String offset, String picture) {
		BlockPos pos = this.at(offset);
		this.server.runCommand("tp @a %d %d %d 0 20".formatted(pos.getX(), pos.getY() + 1, pos.getZ() - 4));
		this.open(offset);
		this.context.takeScreenshot(picture);
		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems") && List.of("crucible_screen", "hammer_screen").contains(picture)) {
			this.clickOnScreen(85, 50);
			this.context.waitFor(client -> !(client.gui.screen() instanceof StationScreen));
			this.context.getInput().setCursorPos(1, 1);
			this.context.waitTicks(10);
			this.context.takeScreenshot(picture + "_recipes");
		}
		this.context.setScreen(() -> null);
	}

	private void fill(String offset, String items) {
		this.server.runCommand("item replace block %s container.0 with %s".formatted(this.text(offset), items));
	}

	private void pour(String offset, Fluid fluid, int buckets) {
		BlockPos pos = this.at(offset);
		this.server.runOnServer(s -> {
			try (Transaction transaction = Transaction.openOuter()) {
				FluidStorage.SIDED.find(s.overworld(), pos, Direction.UP).insert(FluidVariant.of(fluid), buckets * FluidConstants.BUCKET, transaction);
				transaction.commit();
			}
		});
	}

	private String text(String offset) {
		BlockPos pos = this.at(offset);
		return "%d %d %d".formatted(pos.getX(), pos.getY(), pos.getZ());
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
			"tp @a %f %f %f %f %f".formatted(this.origin.getX() + x, this.origin.getY() + eyeY - 1.62, this.origin.getZ() + z, yaw, pitch)
		);
	}

	private float speed(String offset) {
		return this.context.computeOnClient(client -> ((RotationBlockEntity)client.level.getBlockEntity(this.at(offset))).speed());
	}

	private void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
