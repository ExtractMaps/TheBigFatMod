package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.client.Keys;
import com.extractmaps.bigfatmod.qol.client.waystone.WaystoneScreen;
import com.extractmaps.bigfatmod.qol.item.QolItems;
import com.extractmaps.bigfatmod.qol.mixin.client.AbstractContainerScreenAccessor;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Trinkets, backpacks, gravestones and waystones. */
public class ItemClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.runs("item")) {
			return;
		}
		HudClientTest.keys(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule minecraft:spawn_mobs false");
			server.runCommand("gamerule minecraft:immediate_respawn true");
			server.runCommand("fill -8 99 -8 8 99 12 grass_block");
			server.runCommand("fill -8 100 -8 8 106 12 air");
			server.runCommand("tp @a 0.5 100 0.5 0 15");
			context.waitTicks(20);
			trinkets(context, server);
			backpack(context, server);
			creative(context, server);
			waystones(context, server);
			grave(context, server);
		}
	}

	private static void trinkets(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a bigfatmod:diamond_ring");
		server.runCommand("give @a bigfatmod:amethyst_necklace");
		server.runCommand("give @a bigfatmod:climbing_belt");
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(3);
		picture(context, "item_inventory_empty");
		for (TrinketSlot slot : TrinketSlot.values()) {
			hover(context, 46 + slot.ordinal());
			picture(context, "item_slot_" + slot.name().toLowerCase(java.util.Locale.ROOT));
		}
		for (int slot = 36; slot < 39; slot++) {
			shiftClick(context, slot);
		}
		check(server.computeOnServer(running -> {
			TrinketContainer worn = TrinketContainer.of(running.getPlayerList().getPlayers().getFirst());
			return worn.get(TrinketSlot.LEFT_RING).is(QolItems.DIAMOND_RING) && worn.get(TrinketSlot.NECKLACE).is(QolItems.AMETHYST_NECKLACE) && worn.get(TrinketSlot.BELT).is(QolItems.CLIMBING_BELT);
		}), "the trinkets are worn");
		hover(context, 47);
		picture(context, "item_inventory_worn");
		close(context);
		check(context.computeOnClient(client -> client.player.getMaxHealth()) == 22, "the necklace gives a heart");

		server.runOnServer(running -> TrinketContainer.of(running.getPlayerList().getPlayers().getFirst()).setItem(TrinketSlot.RIGHT_RING.ordinal(), new ItemStack(TestTrinket.item)));
		context.getInput().pressKey(Keys.TRINKET);
		context.waitTicks(5);
		check(server.computeOnServer(running -> running.getPlayerList().getPlayers().getFirst().experienceLevel) == 1, "the key uses the worn ring");
		server.runCommand("xp set @a 0 levels");
	}

	private static void backpack(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a bigfatmod:steel_backpack[container=[{slot:0,item:{id:\"diamond\",count:9}},{slot:12,item:{id:\"cake\"}}]]");
		context.waitTicks(3);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(3);
		picture(context, "item_backpack_hand");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(2);
		hover(context, 36);
		picture(context, "item_backpack_tooltip");
		shiftClick(context, 36);
		close(context);
		context.getInput().setCursorPos(10, 10);
		context.waitTicks(5);
		picture(context, "item_backpack_worn");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		server.runCommand("give @a bread 4");
		context.getInput().pressKey(Keys.BACKPACK);
		context.waitFor(client -> client.gui.screen() instanceof ContainerScreen);
		context.waitTicks(3);
		picture(context, "item_backpack_open");
		close(context);
		context.waitTicks(2);
	}

	private static void creative(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode creative @a");
		context.waitTicks(3);
		for (String name : new String[] {"own", "inventory"}) {
			context.setScreen(() -> {
				var player = net.minecraft.client.Minecraft.getInstance().player;
				return new CreativeModeInventoryScreen(player, player.connection.enabledFeatures(), false);
			});
			context.waitTicks(2);
			context.runOnClient(client -> {
				CreativeModeTab tab = name.equals("own")
					? BuiltInRegistries.CREATIVE_MODE_TAB.getValue(com.extractmaps.bigfatmod.qol.QualityOfLife.id("quality_of_life"))
					: BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.INVENTORY);
				select((CreativeModeInventoryScreen)client.gui.screen(), tab);
			});
			context.waitTicks(2);
			check(context.computeOnClient(client -> client.gui.screen() instanceof CreativeModeInventoryScreen), "the creative inventory is open");
			picture(context, "item_creative_" + name);
			close(context);
		}
		context.runOnClient(client -> client.gameMode.handleCreativeModeItemAdd(new ItemStack(QolItems.GOLD_RING), 48));
		context.waitTicks(3);
		check(server.computeOnServer(running -> TrinketContainer.of(running.getPlayerList().getPlayers().getFirst()).get(TrinketSlot.RIGHT_RING).is(QolItems.GOLD_RING)), "creative mode can fill the trinket slots");
		server.runCommand("gamemode survival @a");
	}

	private static void waystones(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("setblock 0 100 3 bigfatmod:waystone");
		server.runCommand("setblock -2 100 3 bigfatmod:gravestone");
		server.runCommand("setblock 2 100 3 bigfatmod:gravestone[filled=true]");
		server.runCommand("setblock -6 100 -6 bigfatmod:waystone");
		server.runCommand("tp @a -5.5 100 -7.5 0 30");
		server.runCommand("xp add @a 7 levels");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.gui.screen() instanceof WaystoneScreen);
		context.waitTicks(2);
		picture(context, "item_waystone_first");
		close(context);
		server.runCommand("tp @a 0.5 100 0.5 0 15");
		context.waitTicks(10);
		picture(context, "item_blocks");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.gui.screen() instanceof WaystoneScreen);
		context.waitTicks(2);
		double[] middle = context.computeOnClient(client -> new double[] {client.getWindow().getScreenWidth() / 2.0, (33 + 2 + 12) * client.getWindow().getGuiScale()});
		context.getInput().setCursorPos(middle[0], middle[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		picture(context, "item_waystone_list");
		context.clickScreenButton("screen.bigfatmod.waystone.travel");
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.player.position().distanceTo(new net.minecraft.world.phys.Vec3(-5.5, 100, -5.5))) < 1.6, "the player travelled");
		check(context.computeOnClient(client -> client.player.experienceLevel) == 6, "it cost one level");
	}

	private static void grave(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a diamond_sword");
		server.runCommand("spawnpoint @a 0 100 0");
		server.runCommand("tp @a 4.5 100 6.5 180 30");
		context.waitTicks(10);
		server.runCommand("kill @a");
		context.waitTicks(30);
		check(context.computeOnClient(client -> client.player.isAlive() && client.player.getInventory().isEmpty()), "the player is alive again without items");
		server.runCommand("tp @a 4.5 100 4.5 0 25");
		context.waitTicks(10);
		picture(context, "item_grave");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		picture(context, "item_grave_opened");
		check(context.computeOnClient(client -> client.player.getInventory().countItem(Items.DIAMOND_SWORD)) == 1, "the sword is back");
		check(context.computeOnClient(client -> client.player.getMaxHealth()) == 22, "the necklace is worn again");

		// Below the world nobody could reach a grave, so it goes where the player last stood.
		server.runCommand("tp @a 4.5 -70 4.5");
		server.runCommand("kill @a");
		context.waitTicks(20);
		check(server.computeOnServer(running -> running.overworld().getBlockState(new net.minecraft.core.BlockPos(4, 100, 4)).is(com.extractmaps.bigfatmod.qol.item.QolBlocks.GRAVESTONE)), "the grave is on the ground");
	}

	private static void close(ClientGameTestContext context) {
		context.runOnClient(client -> client.gui.screen().onClose());
		context.waitTicks(3);
	}

	/** The mouse of the test can't hold shift. */
	private static void shiftClick(ClientGameTestContext context, int slot) {
		context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, client.player));
		context.waitTicks(3);
	}

	private static void select(CreativeModeInventoryScreen screen, CreativeModeTab tab) {
		screen.setSelectedTab(tab);
	}

	/** Moves the mouse over a slot of the open screen. */
	private static void hover(ClientGameTestContext context, int index) {
		double[] cursor = context.computeOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>)client.gui.screen();
			Slot slot = screen.getMenu().slots.get(index);
			AbstractContainerScreenAccessor place = (AbstractContainerScreenAccessor)screen;
			double scale = client.getWindow().getGuiScale();
			return new double[] {(place.bigfatmod$left() + slot.x + 8) * scale, (place.bigfatmod$top() + slot.y + 8) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTicks(2);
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
