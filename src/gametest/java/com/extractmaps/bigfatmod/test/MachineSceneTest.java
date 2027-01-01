package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.rotation.RotationBlockEntity;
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
