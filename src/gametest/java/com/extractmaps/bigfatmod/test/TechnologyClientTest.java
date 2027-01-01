package com.extractmaps.bigfatmod.test;

import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.inventory.ContainerInput;
import com.extractmaps.bigfatmod.terminal.CellChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import java.util.Map;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.client.network.NetworkScreen;
import com.extractmaps.bigfatmod.client.network.CellWorkbenchScreen;
import com.extractmaps.bigfatmod.client.network.TransferPortScreen;
import com.extractmaps.bigfatmod.client.network.DriveBayScreen;
import com.extractmaps.bigfatmod.client.network.TerminalScreen;
import com.extractmaps.bigfatmod.BigFatMod;
import com.extractmaps.bigfatmod.client.DeviceScreen;
import com.extractmaps.bigfatmod.client.StationScreen;
import com.extractmaps.bigfatmod.machine.Device;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.machine.RedstoneMode;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import com.extractmaps.bigfatmod.gen.MeteorCompassItem;
import com.extractmaps.bigfatmod.gen.SpreadPlacement;
import java.util.List;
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
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
		if (!"world".equals(part)) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				this.server = world.getServer();
				this.server.runCommand("gamemode spectator @a");
				this.server.runCommand("time set noon");
				this.origin = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition()).offset(0, 0, 10);
				this.checkModels();
				if ("new".equals(part)) {
					this.showNewest();
					return;
				}

				if ("network".equals(part)) {
					this.showNetwork();
					return;
				}

				if ("wiki".equals(part)) {
					this.buildPlant();
					this.showScreens();
					this.showCrystalScreens();
					this.showNewest();
					this.showNetwork();
					return;
				}

				if (!"steps".equals(part)) {
					if (!"crystals".equals(part)) {
						this.buildPlant();
						this.showScreens();
						this.playWithRealInput();
					}

					this.showCrystals();
				}

				if (!"crystals".equals(part)) {
					this.finishEveryStep();
					this.showSettings();
				}
			}
		}

		if (!List.of("scene", "steps", "crystals").contains(String.valueOf(part))) {
			this.checkNormalWorld();
		}
	}

	/** A state without a model shows up as a black and pink block. */
	private void checkModels() {
		List<BlockState> missing = this.context.computeOnClient(client -> {
			var models = client.getModelManager().getBlockStateModelSet();
			return BuiltInRegistries.BLOCK.stream()
				.filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(BigFatMod.MOD_ID))
				.flatMap(block -> block.getStateDefinition().getPossibleStates().stream())
				.filter(state -> models.get(state) == models.missingModel())
				.toList();
		});
		check(missing.isEmpty(), "no model for " + missing);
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

	/** Seed blocks with crystals of every size, the machines for them, and the etcher's button for picking a template. */
	private void showCrystals() {
		this.server.runCommand("gamemode spectator @a");
		for (int x = -30; x <= -18; x++) {
			for (int z = -2; z <= 4; z++) {
				this.set("%d -1 %d".formatted(x, z), "smooth_stone");
			}
		}

		String[] seeds = {"perfect", "fine", "worn", "spent"};
		String[] sizes = {"novium_cluster", "large_novium_bud", "medium_novium_bud", "small_novium_bud"};
		for (int i = 0; i < seeds.length; i++) {
			this.set("%d 0 2".formatted(-20 - i * 2), "bigfatmod:%s_seed_block".formatted(seeds[i]));
			this.set("%d 1 2".formatted(-20 - i * 2), "bigfatmod:%s[facing=up]".formatted(sizes[i]));
			this.set("%d 0 1".formatted(-20 - i * 2), "bigfatmod:%s[facing=north]".formatted(sizes[i]));
		}

		String[] blocks = {"charger[facing=north]", "etcher[facing=north]", "matter_compactor[facing=north]"};
		for (int i = 0; i < blocks.length; i++) {
			this.set("%d 1 3".formatted(-27 - i), "bigfatmod:" + blocks[i]);
			this.set("%d 0 3".formatted(-27 - i), i == 0 ? "bigfatmod:creative_battery" : "bigfatmod:steel_block");
		}

		this.fill("-27 1 3", 0, "bigfatmod:novium_crystal 32");
		this.fill("-28 1 3", 0, "bigfatmod:strange_circuit 8");
		this.fill("-28 1 3", 1, "bigfatmod:steel_block 8");
		this.fill("-29 1 3", 0, "cobblestone 64");
		this.look(-24.5, 3.4, -3.5, 0, 24);
		this.context.waitTicks(20);
		this.context.takeScreenshot("crystals");
		this.server.runCommand("gamemode creative @a");
		this.fill("-29 1 3", 0, "cobblestone 64");
		this.screen("-29 1 3", "screen_compactor", DeviceScreen.class);
		this.screen("-27 1 3", "screen_charger", DeviceScreen.class);

		BlockPos etcher = this.at("-28 1 3");
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((MenuProvider)s.overworld().getBlockEntity(etcher)));
		this.context.waitForScreen(DeviceScreen.class);
		this.context.waitTicks(3);
		this.click(-12, 60);
		this.context.waitTicks(3);
		this.context.takeScreenshot("screen_etcher");
		String made = this.context.computeOnClient(client -> {
			DeviceMenu menu = (DeviceMenu)client.player.containerMenu;
			return menu.recipes().get((int)menu.value(DeviceMenu.Value.CHOICE) % menu.recipes().size()).result().create().toString();
		});
		check(made.contains("quantum_template"), "the button picked " + made);
		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
			this.click(90, 52);
			this.context.waitFor(client -> !(client.gui.screen() instanceof DeviceScreen));
			this.context.getInput().setCursorPos(1, 1);
			this.context.waitTicks(20);
			this.context.takeScreenshot("recipes_etcher");
		}

		this.context.setScreen(() -> null);
	}

	/** The pictures of screens in the wiki, which are best taken without other mods. */
	private void showCrystalScreens() {
		String[] blocks = {"charger", "etcher", "matter_compactor"};
		for (int i = 0; i < blocks.length; i++) {
			this.set("%d 1 -12".formatted(i * 2), "bigfatmod:%s[facing=north]".formatted(blocks[i]));
			this.set("%d 0 -12".formatted(i * 2), "bigfatmod:creative_battery");
		}

		this.fill("0 1 -12", 0, "bigfatmod:novium_crystal 32");
		this.fill("2 1 -12", 0, "bigfatmod:signal_template 1");
		this.fill("2 1 -12", 1, "bigfatmod:gold_plate 16");
		this.fill("4 1 -12", 0, "cobblestone 64");
		this.context.waitTicks(150);
		this.fill("4 1 -12", 0, "cobblestone 64");
		this.screen("0 1 -12", "screen_charger", DeviceScreen.class);
		this.fill("4 1 -12", 0, "cobblestone 64");
		this.screen("4 1 -12", "screen_compactor", DeviceScreen.class);
		this.screen("2 1 -12", "screen_etcher", DeviceScreen.class);
	}

	/** Solar panels, a laser drill at work, an accelerator between crops, and the compass in the hand. */
	private void showNewest() {
		for (int x = -1; x <= 1; x++) {
			for (int z = -12; z <= -10; z++) {
				this.set("%d 0 %d".formatted(x - 6, z), "bigfatmod:solar_panel");
			}
		}

		this.set("-4 0 -12", "bigfatmod:resonance_generator[facing=north]");
		this.set("-3 0 -12", "bigfatmod:small_battery");
		this.set("-2 0 -12", "bigfatmod:growth_accelerator[facing=north]");
		this.set("-1 -1 -12", "farmland[moisture=7]");
		this.set("-1 0 -12", "wheat[age=3]");
		this.set("-2 1 -12", "bigfatmod:fine_seed_block");
		this.set("8 1 -12", "bigfatmod:laser_drill[facing=north]");
		this.set("8 2 -12", "bigfatmod:creative_battery");
		for (String ore : List.of("6 -1 -13 diamond_ore", "9 -1 -11 gold_ore", "8 -2 -12 iron_ore", "10 -2 -10 redstone_ore", "7 -2 -9 bigfatmod:tin_ore")) {
			this.set(ore.substring(0, ore.lastIndexOf(' ')), ore.substring(ore.lastIndexOf(' ') + 1));
		}

		this.context.waitTicks(30);
		this.server.runCommand("gamemode creative @a");
		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:meteor_compass");
		this.look(-3.5, 2.6, -17, 10, 28);
		this.context.waitTicks(40);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitTicks(3);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.takeScreenshot("new_blocks");
		this.screen("-6 0 -12", "screen_solar", DeviceScreen.class);
		this.screen("-4 0 -12", "screen_resonance", DeviceScreen.class);
		this.screen("-2 0 -12", "screen_accelerator", DeviceScreen.class);
		this.screen("8 1 -12", "screen_drill", DeviceScreen.class);
	}

	/** A core, a rack of drives, a wall of panels, cables of all kinds, and every screen of the network. */
	private void showNetwork() {
		for (int x = -8; x <= 8; x++) {
			for (int z = -34; z <= -22; z++) {
				this.set("%d -1 %d".formatted(x, z), "oak_planks");
			}
		}

		for (int x = 4; x <= 6; x++) {
			for (int y = 0; y <= 2; y++) {
				for (int z = -26; z <= -24; z++) {
					this.set("%d %d %d".formatted(x, y, z), "bigfatmod:nexus_core");
				}
			}
		}

		for (int x = -6; x <= 3; x++) {
			this.set("%d 0 -25".formatted(x), x < 0 ? "bigfatmod:smart_cable" : "bigfatmod:dense_cable");
		}

		for (int x = -6; x <= -4; x++) {
			for (int y = 0; y <= 1; y++) {
				this.set("%d %d -26".formatted(x, y), "bigfatmod:drive_bay[facing=north]");
			}
		}

		this.set("-7 0 -25", "bigfatmod:power_inlet");
		this.set("-7 0 -26", "bigfatmod:creative_battery");
		for (int y = 1; y <= 2; y++) {
			this.set("-2 %d -25".formatted(y), "bigfatmod:network_cable");
			this.set("-1 %d -25".formatted(y), "bigfatmod:network_cable");
			this.set("0 %d -25".formatted(y), "bigfatmod:network_cable");
		}

		this.set("-2 1 -26", "bigfatmod:nexus_terminal[facing=north]");
		this.set("-1 1 -26", "bigfatmod:crafting_terminal[facing=north]");
		this.set("0 1 -26", "bigfatmod:stock_display[facing=north]");
		this.set("-2 2 -26", "bigfatmod:light_panel[facing=north]");
		this.set("-1 2 -26", "bigfatmod:stock_display[facing=north]");
		this.set("0 2 -26", "bigfatmod:light_panel[facing=north]");
		this.set("2 0 -26", "bigfatmod:transfer_port[facing=north]");
		this.set("2 1 -25", "bigfatmod:cell_chest[facing=north]");
		this.set("-3 0 -29", "bigfatmod:cell_workbench[facing=north]");
		this.set("-5 0 -29", "bigfatmod:hull_chest[facing=north]");
		this.set("-7 0 -29", "bigfatmod:hull_tank");
		this.pour("-7 0 -29", 20);
		String[] colors = {"red", "orange", "yellow", "lime", "light_blue", "purple"};
		for (int i = 0; i < colors.length; i++) {
			this.set("%d 0 -29".formatted(1 + i), "bigfatmod:%s_network_cable".formatted(colors[i]));
			this.set("%d 0 -28".formatted(1 + i), "bigfatmod:%s_network_cable".formatted(colors[i]));
		}

		this.set("7 0 -29", "bigfatmod:power_link");
		this.set("7 0 -28", "bigfatmod:power_link");
		this.server.runOnServer(s -> {
			DriveBayBlockEntity low = (DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-6 0 -26"));
			DriveBayBlockEntity high = (DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-5 1 -26"));
			for (int i = 0; i < 5; i++) {
				int size = List.of(1, 4, 16, 64, 256).get(i);
				low.inventory().setItem(i, new ItemStack(ModItems.ITEM_CELLS.get(size)));
				low.inventory().setItem(5 + i, new ItemStack(ModItems.FLUID_CELLS.get(size)));
				high.inventory().setItem(i, new ItemStack(ModItems.ITEM_CELLS.get(1)));
			}

			((CellChestBlockEntity)s.overworld().getBlockEntity(this.at("2 1 -25"))).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(4)));
		});
		this.context.waitTicks(20);
		this.server.runOnServer(s -> {
			DriveBayBlockEntity drive = (DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-6 0 -26"));
			try (Transaction transaction = Transaction.openOuter()) {
				long amount = 7;
				for (Item item : List.of(Items.COBBLESTONE, Items.DIAMOND, Items.IRON_INGOT, Items.OAK_LOG, Items.REDSTONE, Items.BREAD, Items.ENDER_PEARL, Items.DIAMOND_PICKAXE, Items.GLASS, Items.TORCH, Items.WHEAT, Items.COAL, Items.GOLD_INGOT, Items.OAK_PLANKS, Items.ARROW)) {
					drive.stock().insert(ItemVariant.of(item), item == Items.DIAMOND_PICKAXE ? 1 : amount, transaction);
					amount = amount * 2 + 3;
				}

				drive.stock().insert(FluidVariant.of(Fluids.WATER), 300 * FluidConstants.BUCKET, transaction);
				drive.stock().insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET * 5 / 2, transaction);
				transaction.commit();
			}

			var player = s.getPlayerList().getPlayers().getFirst();
			for (var show : Map.of("0 1 -26", Items.DIAMOND, "-1 2 -26", Items.COBBLESTONE).entrySet()) {
				BlockPos pos = this.at(show.getKey());
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(show.getValue()));
				s.overworld().getBlockState(pos).useItemOn(player.getMainHandItem(), s.overworld(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
			}

			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		this.server.runCommand("gamemode creative @a");
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.look(-0.5, 3.4, -32, 0, 20);
		this.context.waitTicks(40);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.takeScreenshot(TestScreenshotOptions.of("network").withSize(1600, 900));
		this.look(-3, 2.2, -28.2, 8, 12);
		this.context.waitTicks(20);
		this.context.takeScreenshot(TestScreenshotOptions.of("network_close").withSize(1600, 900));
		this.look(3, 3.4, -21, 170, 25);
		this.context.waitTicks(20);
		this.context.takeScreenshot(TestScreenshotOptions.of("network_back").withSize(1600, 900));
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.screen("-2 1 -26", "screen_terminal", TerminalScreen.class);
		this.screen("-1 1 -26", "screen_crafting", TerminalScreen.class);
		this.screen("-6 0 -26", "screen_drive", DriveBayScreen.class);
		this.screen("2 0 -26", "screen_port", TransferPortScreen.class);
		this.server.runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			var menu = ((MenuProvider)s.overworld().getBlockEntity(this.at("-3 0 -29"))).createMenu(99, player.getInventory(), player);
			menu.getSlot(0).set(new ItemStack(ModItems.ITEM_CELLS.get(4)));
			for (Item item : List.of(Items.COBBLESTONE, Items.DIRT, Items.GRAVEL)) {
				menu.setCarried(new ItemStack(item));
				menu.clicked(18, 0, ContainerInput.PICKUP, player);
			}
		});
		this.screen("-3 0 -29", "screen_workbench", CellWorkbenchScreen.class);
		this.screen("-7 0 -25", "screen_network", NetworkScreen.class);
		this.screen("2 1 -25", "screen_cell_chest", TerminalScreen.class);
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
		check(this.finishedSteps() <= 3, "a new player should only have the first step of each tab");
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

		// The world generation mod may have brought these.
		for (String name : List.of("hull_plating", "raw_novium", "strange_circuit")) {
			this.server.runCommand("give @a bigfatmod:" + name);
		}

		// Comes from building a core, which showNetwork does.
		this.server.runCommand("advancement grant @a only bigfatmod:network/large_core");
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
		this.context.runOnClient(client -> {
			ClientAdvancements advancements = client.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(BigFatMod.id("crystals/root")), true);
		});
		this.context.waitTicks(3);
		this.context.takeScreenshot("progression_crystals");
		this.context.runOnClient(client -> {
			ClientAdvancements advancements = client.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(BigFatMod.id("network/root")), true);
		});
		this.context.waitTicks(3);
		this.context.takeScreenshot("progression_network");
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
		return step.id().getNamespace().equals("bigfatmod") && (step.id().getPath().startsWith("power/") || step.id().getPath().startsWith("crystals/") || step.id().getPath().startsWith("network/"));
	}

	private void screen(String offset, String picture, Class<? extends Screen> type) {
		BlockPos pos = this.at(offset);
		this.server.runCommand("tp @a %d %d %d 0 20".formatted(pos.getX(), pos.getY() + 1, pos.getZ() - 4));
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu((MenuProvider)s.overworld().getBlockEntity(pos)));
		this.context.waitForScreen(type);
		this.context.getInput().setCursorPos(1, 1);
		this.context.waitTicks(3);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.waitTick();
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

	/** Counts tin in the chunks around spawn of a normal world, and visits a meteorite and a wreck. */
	private void checkNormalWorld() {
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
			if (!BigFatMod.HAS_WORLD_MOD) {
				this.server = world.getServer();
				this.visitMeteorite();
				this.visitWreck();
			}
		}
	}

	private void visitMeteorite() {
		int[] tries = new int[2];
		BlockPos found = this.server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			var placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, BigFatMod.id("fallen_meteorite"))).value();
			SpreadPlacement spread = (SpreadPlacement)placed.placement().getFirst();
			BlockPos best = null;
			for (int x = -2; x <= 1; x++) {
				for (int z = -2; z <= 1; z++) {
					ChunkPos chunk = spread.chosenChunk(level.getSeed(), x * spread.spacing(), z * spread.spacing());
					BlockPos seed = findSeed(level, chunk);
					tries[0]++;
					if (seed != null) {
						tries[1]++;
						best = seed;
					}
				}
			}

			return best;
		});
		System.out.println("zzz " + tries[1] + " of " + tries[0] + " squares have a meteorite, one at " + found);
		check(found != null, "no meteorite was generated");
		this.followCompass();
		this.visit(found.above(17).north(11), 0, 58, "meteorite");
	}

	/** Goes where the needle points, as often as it changes its mind. */
	private void followCompass() {
		String way = this.server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			ItemStack compass = new ItemStack(ModItems.METEOR_COMPASS);
			BlockPos here = s.getPlayerList().getPlayers().getFirst().blockPosition();
			for (int visits = 1; visits <= 12; visits++) {
				MeteorCompassItem.update(compass, level, here);
				BlockPos target = MeteorCompassItem.target(compass);
				if (target == null) {
					return null;
				} else if (target.equals(here)) {
					return findSeed(level, ChunkPos.containing(here)) == null ? null : visits - 1 + " visits to " + here;
				}

				ChunkPos chunk = ChunkPos.containing(target);
				level.getChunk(chunk.x(), chunk.z());
				here = target;
			}

			return null;
		});
		System.out.println("zzz the compass needed " + way);
		check(way != null, "the compass led to no meteorite");
	}

	private static BlockPos findSeed(ServerLevel level, ChunkPos chunk) {
		level.getChunk(chunk.x(), chunk.z());
		for (int x = chunk.getMinBlockX() - 4; x <= chunk.getMaxBlockX() + 4; x++) {
			for (int z = chunk.getMinBlockZ() - 4; z <= chunk.getMaxBlockZ() + 4; z++) {
				int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				for (int y = top; y > top - 8; y--) {
					BlockPos pos = new BlockPos(x, y, z);
					if (level.getBlockState(pos).is(ModBlocks.FINE_SEED_BLOCK) || level.getBlockState(pos).is(ModBlocks.PERFECT_SEED_BLOCK)) {
						return pos;
					}
				}
			}
		}

		return null;
	}

	private void visitWreck() {
		BlockPos found = this.server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			var wreck = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, BigFatMod.id("spacecraft")));
			var nearest = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(wreck), BlockPos.ZERO, 50, false);
			if (nearest == null) {
				return null;
			}

			BlockPos pos = nearest.getFirst();
			level.getChunk(pos);
			return pos.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()));
		});
		System.out.println("zzz wreck at " + found);
		check(found != null, "no wreck was generated");
		this.visit(found.offset(8, 16, -24), 0, 30, "wreck");
	}

	private void visit(BlockPos eye, int yaw, int pitch, String picture) {
		this.server.runCommand("gamemode spectator @a");
		this.server.runCommand("time set noon");
		this.server.runCommand("tp @a %d %d %d %d %d".formatted(eye.getX(), eye.getY(), eye.getZ(), yaw, pitch));
		this.context.waitTicks(150);
		this.context.takeScreenshot(picture);
	}
}
