package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.client.ProcessingScreen;
import com.extractmaps.bigfatmod.machine.ProcessingBlockEntity;
import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
import com.extractmaps.bigfatmod.tech.HandCrankBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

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
