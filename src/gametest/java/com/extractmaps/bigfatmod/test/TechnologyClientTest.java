package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.fluid.ValveBlock;
import com.extractmaps.bigfatmod.fluid.PumpBlock;
import com.extractmaps.bigfatmod.crafting.MainframeBlockEntity;
import com.extractmaps.bigfatmod.card.Card;
import com.extractmaps.bigfatmod.client.network.AmountScreen;
import com.extractmaps.bigfatmod.client.network.CraftingPlanScreen;
import com.extractmaps.bigfatmod.client.network.DispatcherScreen;
import com.extractmaps.bigfatmod.client.network.FabricatorScreen;
import com.extractmaps.bigfatmod.client.network.JobsScreen;
import com.extractmaps.bigfatmod.client.network.LogisticsScreen;
import com.extractmaps.bigfatmod.client.network.MachineTerminalScreen;
import com.extractmaps.bigfatmod.client.network.MainframeScreen;
import com.extractmaps.bigfatmod.client.network.PanelScreen;
import com.extractmaps.bigfatmod.client.network.TerminalSettingsScreen;
import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.logistics.LogisticsMenu;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import com.extractmaps.bigfatmod.terminal.TerminalMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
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
import com.extractmaps.bigfatmod.card.SettingsCardItem;
import com.extractmaps.bigfatmod.tool.DroneDockBlockEntity;
import com.extractmaps.bigfatmod.client.far.FarScreen;
import com.extractmaps.bigfatmod.far.ConnectorBlockEntity;
import com.extractmaps.bigfatmod.far.GateBlockEntity;
import com.extractmaps.bigfatmod.far.StarforgeBlockEntity;
import com.extractmaps.bigfatmod.realm.Realm;
import com.extractmaps.bigfatmod.realm.RealmConsoleBlockEntity;
import com.extractmaps.bigfatmod.realm.Realms;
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
import net.minecraft.world.level.block.state.BlockState;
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

				if ("cables".equals(part)) {
					this.showCables();
					return;
				}

				if ("far".equals(part)) {
					this.showFarEnd();
					return;
				}

				if ("gear".equals(part)) {
					this.showGear();
					return;
				}

				if ("ring".equals(part)) {
					this.wearRing();
					return;
				}

				if ("crafting".equals(part)) {
					this.showCrafting();
					return;
				}

				if ("wiki".equals(part)) {
					this.buildPlant();
					this.showScreens();
					this.showCrystalScreens();
					this.showNewest();
					this.showNetwork();
					this.showCrafting();
					this.showGear();
					this.showFarEnd();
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

		if (!List.of("scene", "steps", "crystals", "far", "gear", "ring").contains(String.valueOf(part))) {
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
		check(this.finishedSteps() <= 4, "a new player should only have the first step of each tab");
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

		// These come from doing something, which showNetwork, showCrafting and the server tests do.
		for (String step : List.of("network/large_core", "network/card", "autocrafting/blueprint", "autocrafting/dispatcher", "autocrafting/mainframe", "autocrafting/order", "autocrafting/chip", "autocrafting/large_order", "autocrafting/in_stock")) {
			this.server.runCommand("advancement grant @a only bigfatmod:" + step);
		}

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
		this.context.runOnClient(client -> {
			ClientAdvancements advancements = client.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(BigFatMod.id("autocrafting/root")), true);
		});
		this.context.waitTicks(3);
		this.context.takeScreenshot("progression_autocrafting");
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
		return step.id().getNamespace().equals("bigfatmod") && (step.id().getPath().startsWith("power/") || step.id().getPath().startsWith("crystals/") || step.id().getPath().startsWith("network/") || step.id().getPath().startsWith("autocrafting/"));
	}

	/** Everything that moves items, and a network that crafts. */
	/** Every kind of cable and pipe, straight, around corners, crossing, standing up, and against other blocks. */
	private void showCables() {
		for (int x = -9; x <= 9; x++) {
			for (int z = -34; z <= -20; z++) {
				this.set("%d -1 %d".formatted(x, z), "oak_planks");
			}
		}

		String[] kinds = {"network_cable", "red_network_cable", "smart_cable", "dense_cable", "power_link", "switch_cable", "fluid_pipe"};
		for (int i = 0; i < kinds.length; i++) {
			int x = -9 + i * 3;
			for (String part : List.of("0 0 0", "0 0 1", "0 0 2", "1 0 1", "0 0 3", "0 1 3", "0 2 3", "1 2 3")) {
				String[] d = part.split(" ");
				this.set("%d %s %d".formatted(x + Integer.parseInt(d[0]), d[1], -30 + Integer.parseInt(d[2])), "bigfatmod:" + kinds[i]);
			}
		}

		this.set("-9 0 -31", "bigfatmod:power_inlet");
		this.set("-3 0 -31", "bigfatmod:drive_bay[facing=north]");
		this.set("0 0 -31", "bigfatmod:nexus_core");
		this.set("-6 0 -31", "bigfatmod:crusher[facing=north]");
		// Different kinds that meet.
		String[] row = {"network_cable", "network_cable", "dense_cable", "dense_cable", "smart_cable", "blue_network_cable", "blue_network_cable", "network_cable", "switch_cable", "network_cable", "power_link", "network_cable"};
		for (int i = 0; i < row.length; i++) {
			this.set("%d 0 -24".formatted(-9 + i), "bigfatmod:" + row[i]);
		}

		this.set("-7 1 -24", "bigfatmod:network_cable");
		this.set("-6 1 -24", "bigfatmod:smart_cable");
		this.set("4 0 -24", "bigfatmod:tank");
		this.set("5 0 -24", "bigfatmod:fluid_pipe");
		this.set("6 0 -24", "bigfatmod:valve[axis=x]");
		this.set("7 0 -24", "bigfatmod:fluid_pipe");
		this.set("8 0 -24", "bigfatmod:pump[facing=east]");
		this.set("9 0 -24", "bigfatmod:fluid_pipe");
		this.set("9 1 -24", "bigfatmod:fluid_pipe");
		this.server.runCommand("gamemode creative @a");
		this.server.runCommand("effect give @a night_vision infinite 1 true");
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.cablePicture("cables_left", -5.5, 3.2, -34, 0, 30);
		this.cablePicture("cables_right", 4.5, 3.2, -34, 0, 30);
		this.cablePicture("cables_close", -7.2, 1.9, -31.3, 25, 35);
		this.cablePicture("cables_meet", -4, 2.2, -21, 180, 35);
		this.cablePicture("pipes", 6.5, 2.2, -21, 180, 35);
		this.cablePicture("pipes_close", 10.6, 1.9, -31, 20, 35);
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.placeCables();
	}

	/** Puts cables and pipes down by hand, and checks that the game and the server agree on how they join. */
	private void placeCables() {
		this.look(0.5, 2.7, -20.5, 180, 50);
		this.context.waitTicks(10);
		for (int i = 0; i < 4; i++) {
			this.place("network_cable", -1.5 + i, 0, -22.5);
			this.place("fluid_pipe", -1.5 + i, 0, -21.5);
		}

		// Against the side of what is already there.
		this.place("dense_cable", 2, 0.5, -22.5);
		this.place("fluid_pipe", 2, 0.5, -21.5);
		for (String gone : List.of("0 0 -22", "-1 0 -22")) {
			this.set(gone, "air");
		}

		this.place("valve", -0.5, 0, -21.5);
		this.place("pump", 0.5, 0, -21.5);
		this.context.waitTicks(10);
		BlockPos valve = this.at("-1 0 -22");
		BlockPos pump = this.at("0 0 -22");
		check(this.server.computeOnServer(s -> s.overworld().getBlockState(valve).getValue(ValveBlock.AXIS) == Direction.Axis.X), "the valve is not in line with the pipes");
		check(this.server.computeOnServer(s -> s.overworld().getBlockState(pump).getValue(PumpBlock.FACING).getAxis() == Direction.Axis.X), "the pump is not in line with the pipes");
		check(this.server.computeOnServer(s -> s.overworld().getBlockState(this.at("2 0 -23")).is(ModBlocks.DENSE_CABLE)), "the dense cable was not placed");
		for (BlockPos pos : BlockPos.betweenClosed(this.at("-9 0 -34"), this.at("9 3 -20"))) {
			BlockPos here = pos.immutable();
			BlockState real = this.server.computeOnServer(s -> s.overworld().getBlockState(here));
			check(this.context.computeOnClient(client -> client.level.getBlockState(here) == real), "the client sees something else than " + real);
		}

		this.cablePicture("cables_placed", 0.5, 2.4, -19.8, 180, 42);
	}

	private void place(String item, double x, double y, double z) {
		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:" + item);
		double dx = x - 0.5;
		double dy = y - 2.7;
		double dz = z + 20.5;
		this.look(0.5, 2.7, -20.5, (float)Math.toDegrees(Math.atan2(-dx, dz)), (float)Math.toDegrees(-Math.atan2(dy, Math.hypot(dx, dz))));
		this.context.waitTicks(4);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitTicks(4);
	}

	private void cablePicture(String name, double x, double y, double z, float yaw, float pitch) {
		this.server.runCommand("execute as @a run attribute @s gravity base set 0");
		this.look(x, y, z, yaw, pitch);
		this.context.waitTicks(20);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900));
	}

	private void showCrafting() {
		for (int x = -8; x <= 8; x++) {
			for (int z = -54; z <= -41; z++) {
				this.set("%d -1 %d".formatted(x, z), "oak_planks");
			}
		}

		String[][] blocks = {
			{"-8 0 -43", "creative_battery"}, {"-8 0 -42", "power_inlet"}, {"3 0 -41", "nexus_core"},
			{"-7 0 -43", "drive_bay[facing=north]"}, {"-6 0 -43", "drive_bay[facing=north]"},
			{"-5 1 -42", "importer[facing=up]"}, {"-4 1 -42", "exporter[facing=up]"}, {"-3 1 -42", "storage_link[facing=up]"}, {"-2 1 -42", "level_sensor[facing=up]"},
			{"-1 1 -42", "network_cable"}, {"0 1 -42", "network_cable"}, {"-1 1 -43", "blueprint_terminal[facing=north]"}, {"0 1 -43", "machine_terminal[facing=north]"},
			{"1 0 -43", "dispatcher[facing=north]"}, {"2 0 -43", "fabricator[facing=north]"}, {"1 1 -43", "fabricator[facing=north]"}, {"2 1 -43", "dispatcher[facing=north]"},
			{"2 2 -43", "fabricator[facing=north]"}, {"2 1 -42", "network_cable"}, {"2 1 -44", "crusher[facing=north]"}, {"2 0 -44", "creative_battery"},
			{"-7 0 -47", "breaker_panel[facing=north]"}, {"-6 0 -47", "placer_panel[facing=north]"}, {"-5 0 -47", "interface_panel[facing=north]"}, {"-4 0 -47", "interface[facing=north]"}, {"-3 0 -46", "switch_cable"}, {"-2 0 -46", "importer[facing=east]"},
		};
		for (int x = -7; x <= 3; x++) {
			this.set("%d 0 -42".formatted(x), "bigfatmod:dense_cable");
		}

		for (int z = -45; z <= -43; z++) {
			this.set("-8 0 %d".formatted(z), z == -43 ? "bigfatmod:creative_battery" : "air");
		}

		for (int z = -46; z <= -43; z++) {
			this.set("-5 0 %d".formatted(z), "bigfatmod:network_cable");
		}

		for (int x = -7; x <= -4; x++) {
			this.set("%d 0 -46".formatted(x), "bigfatmod:network_cable");
		}

		for (String[] block : blocks) {
			this.set(block[0], "bigfatmod:" + block[1]);
		}

		for (int x = 4; x <= 6; x++) {
			for (int y = 0; y <= 2; y++) {
				for (int z = -43; z <= -42; z++) {
					int place = (x - 4) + 3 * y;
					String[] front = {"memory_1k", "processor", "memory_4k", "memory_64k", "monitor", "memory_256k", "processor", "memory_16k", "processor"};
					this.set("%d %d %d".formatted(x, y, z), "bigfatmod:mainframe_" + (z == -43 ? front[place] : "unit") + "[facing=north]");
				}
			}
		}

		// The level sensor keeps one mainframe busy, so the order needs its own.
		this.set("7 0 -42", "bigfatmod:network_cable");
		this.set("8 0 -42", "bigfatmod:mainframe_memory_4k[facing=north]");
		this.set("-5 2 -42", "furnace[facing=north]");
		this.set("-4 2 -42", "barrel[facing=up]");
		this.set("-3 2 -42", "chest[facing=north]");
		this.set("-2 0 -45", "air");
		this.set("-1 0 -46", "barrel[facing=up]");
		this.server.runOnServer(s -> {
			var level = s.overworld();
			DriveBayBlockEntity drive = (DriveBayBlockEntity)level.getBlockEntity(this.at("-7 0 -43"));
			drive.inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(16)));
			drive.inventory().setItem(1, new ItemStack(ModItems.FLUID_CELLS.get(4)));
			Entry log = entry(Items.OAK_LOG, 1);
			Entry plank = entry(Items.OAK_PLANKS, 1);
			Entry iron = entry(Items.IRON_INGOT, 1);
			Entry stick = entry(Items.STICK, 1);
			var wood = ((DispatcherBlockEntity)level.getBlockEntity(this.at("1 0 -43"))).inventory();
			wood.setItem(0, blueprint(level, Blueprint.Kind.CRAFTING, List.of(), log));
			wood.setItem(1, blueprint(level, Blueprint.Kind.CRAFTING, List.of(), plank, plank, null, plank, plank));
			wood.setItem(2, blueprint(level, Blueprint.Kind.CRAFTING, List.of(), plank, null, null, plank));
			wood.setItem(3, blueprint(level, Blueprint.Kind.CRAFTING, List.of(), iron, iron, iron, null, stick, null, null, stick));
			wood.setItem(4, blueprint(level, Blueprint.Kind.CRAFTING, List.of(), plank, plank, plank, plank, null, plank, plank, plank, plank));
			var coal = ((DispatcherBlockEntity)level.getBlockEntity(this.at("2 1 -43"))).inventory();
			coal.setItem(0, blueprint(level, Blueprint.Kind.MACHINE, List.of(entry(ModItems.COAL_DUST, 1)), entry(Items.COAL, 1)));
			((DeviceBlockEntity)level.getBlockEntity(this.at("2 1 -44"))).setItem(0, ItemStack.EMPTY);
		});
		this.context.waitTicks(40);
		this.server.runOnServer(s -> {
			DriveBayBlockEntity drive = (DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-7 0 -43"));
			try (Transaction transaction = Transaction.openOuter()) {
				for (Item item : List.of(Items.OAK_LOG, Items.IRON_INGOT, Items.COAL, Items.COBBLESTONE, Items.REDSTONE, ModItems.NEXITE_CRYSTAL)) {
					drive.stock().insert(ItemVariant.of(item), 640, transaction);
				}

				drive.stock().insert(ItemVariant.of(Items.OAK_PLANKS), 7, transaction);
				transaction.commit();
			}
		});
		this.server.runCommand("gamemode creative @a");

		// Settings for the pictures.
		this.openMenu("-5 1 -42", LogisticsScreen.class);
		this.ghost(0, Items.IRON_INGOT);
		this.ghost(1, Items.GOLD_INGOT);
		this.cards(Card.SPEED, Card.SPEED, Card.REDSTONE, Card.FILTER_SIZE);
		this.picture("screen_importer");
		this.openMenu("-3 1 -42", LogisticsScreen.class);
		this.picture("screen_storage_link");
		this.openMenu("-2 1 -42", LogisticsScreen.class);
		this.ghost(0, ModItems.COAL_DUST);
		this.cards(Card.CRAFTING);
		this.server.runOnServer(s -> ((LogisticsMenu)s.getPlayerList().getPlayers().getFirst().containerMenu).setNumber(LogisticsMenu.LIMIT, 64));
		this.picture("screen_sensor");
		this.openMenu("-4 0 -47", LogisticsScreen.class);
		this.ghost(0, Items.COBBLESTONE);
		this.ghost(1, Items.REDSTONE);
		this.context.waitTicks(20);
		this.picture("screen_interface");
		this.openMenu("-6 0 -47", LogisticsScreen.class);
		this.picture("screen_placer");
		this.openMenu("2 1 -44", DeviceScreen.class);
		this.server.runOnServer(s -> {
			var menu = s.getPlayerList().getPlayers().getFirst().containerMenu;
			menu.getSlot(menu.slots.size() - 3).set(new ItemStack(Card.SPEED.item()));
			menu.getSlot(menu.slots.size() - 2).set(new ItemStack(Card.POWER.item()));
		});
		this.picture("screen_machine_cards");

		// Escape closes a terminal, also while something is typed into the search box.
		this.openMenu("-1 1 -43", TerminalScreen.class);
		this.clickOn(140, 9, InputConstants.MOUSE_BUTTON_LEFT);
		this.context.getInput().typeChars("e");
		this.context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitForScreen(null);

		// The same way a player orders something.
		this.openMenu("-1 1 -43", TerminalScreen.class);
		this.server.runOnServer(s -> {
			TerminalMenu menu = (TerminalMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;
			Entry iron = entry(Items.IRON_INGOT, 1);
			Entry stick = entry(Items.STICK, 1);
			menu.handle(new TerminalMenu.FillDesk(menu.containerId, Blueprint.Kind.CRAFTING, List.of(new Blueprint.Input(0, iron), new Blueprint.Input(1, iron), new Blueprint.Input(3, iron), new Blueprint.Input(4, stick), new Blueprint.Input(7, stick)), List.of()));
			menu.slots.stream().filter(slot -> slot.x == TerminalMenu.DESK_PAPER_X).findFirst().orElseThrow().set(new ItemStack(ModItems.BLUEPRINT, 12));
		});
		this.picture("screen_blueprints");
		if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
			check(this.context.computeOnClient(client -> ReiCheck.fill((AbstractContainerScreen<?>)client.gui.screen(), Items.CHEST)), "no recipe filled the blueprint");
			this.context.waitTicks(5);
			check(this.context.computeOnClient(client -> client.player.containerMenu.slots.stream().anyMatch(slot -> slot.x == TerminalMenu.DESK_RESULT_X && slot.getItem().is(Items.CHEST))), "the blueprint does not make a chest");
		}

		this.clickOn(140, 9, InputConstants.MOUSE_BUTTON_LEFT);
		this.context.getInput().typeChars("iron pick");
		this.context.waitTicks(3);
		this.clickOn(TerminalMenu.LIST_X + 8, TerminalMenu.LIST_Y + 8, InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitForScreen(AmountScreen.class);
		this.context.getInput().typeChars("3*64/8");
		this.context.waitTicks(3);
		this.picture("screen_amount");
		this.context.getInput().pressKey(InputConstants.KEY_RETURN);
		this.context.waitForScreen(CraftingPlanScreen.class);
		this.context.waitTicks(3);
		this.picture("screen_plan");
		this.press(Component.translatable("gui.bigfatmod.plan.start"));
		this.context.waitForScreen(TerminalScreen.class);
		this.context.waitTicks(25);
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.context.setScreen(() -> null);
		this.look(1.2, 2.4, -48.5, 0, 14);
		this.context.waitTicks(20);
		this.context.takeScreenshot(TestScreenshotOptions.of("crafting_working").withSize(1600, 900));
		this.look(-0.5, 3.6, -51, 0, 20);
		this.context.waitTicks(20);
		this.context.takeScreenshot(TestScreenshotOptions.of("crafting").withSize(1600, 900));
		this.look(-4.5, 2.2, -50, 0, 18);
		this.context.waitTicks(20);
		this.context.takeScreenshot(TestScreenshotOptions.of("crafting_arms").withSize(1600, 900));
		this.context.runOnClient(client -> client.gui.hud.toggle());
		this.openMenu("-1 1 -43", TerminalScreen.class);
		this.press(Component.translatable("gui.bigfatmod.jobs"));
		this.context.waitForScreen(JobsScreen.class);
		this.context.waitTicks(15);
		this.picture("screen_jobs");
		this.press(Component.translatable("gui.back"));
		this.press(Component.translatable("gui.bigfatmod.terminal.settings"));
		this.context.waitForScreen(TerminalSettingsScreen.class);
		this.picture("screen_terminal_settings");
		this.context.setScreen(() -> null);
		this.openMenu("5 1 -43", MainframeScreen.class);
		this.context.waitTicks(15);
		this.picture("screen_mainframe");
		this.openMenu("1 0 -43", DispatcherScreen.class);
		this.picture("screen_dispatcher");
		this.openMenu("1 1 -43", FabricatorScreen.class);
		this.picture("screen_fabricator");
		this.openMenu("0 1 -43", MachineTerminalScreen.class);
		this.context.waitTicks(15);
		this.picture("screen_machine_terminal");
		this.context.setScreen(() -> null);
		long made = 0;
		for (int i = 0; i < 40 && made < 24; i++) {
			this.context.waitTicks(20);
			made = this.server.computeOnServer(s -> ((DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-7 0 -43"))).stock().amount(ItemVariant.of(Items.IRON_PICKAXE)));
		}

		check(made == 24, made + " of 24 pickaxes were made");
	}

	/** The far end: every screen, an open gate, a burning star and a pocket realm. Everything stands far to the west. */
	private void showFarEnd() {
		this.server.runCommand("gamemode creative @a");
		this.server.runCommand("clear @a");
		this.look(-72, 4, -8, 0, 10);
		this.context.waitTicks(40);
		// A network with one of each.
		for (int x = -60; x <= -50; x++) {
			this.set("%d 0 0".formatted(x), "bigfatmod:network_cable");
		}
		this.set("-61 0 0", "bigfatmod:power_inlet");
		this.set("-61 1 0", "bigfatmod:creative_battery");
		this.set("-60 1 0", "bigfatmod:drive_bay[facing=north]");
		this.server.runOnServer(s -> ((DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("-60 1 0"))).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(16))));
		this.set("-58 1 0", "bigfatmod:wormhole_link[facing=up]");
		this.set("-56 1 0", "bigfatmod:wormhole_link[facing=up]");
		this.set("-54 1 0", "bigfatmod:wireless_beacon");
		this.set("-52 1 0", "bigfatmod:chunk_anchor");
		// A room of 3 for the space folder.
		for (int i = 0; i < 8; i++) {
			this.set("%d %d %d".formatted(-50 + (i & 1) * 4, (i >> 1 & 1) * 4, 2 + (i >> 2) * 4), "bigfatmod:space_pylon");
		}
		this.set("-50 0 1", "bigfatmod:space_port[facing=north]");
		this.set("-48 1 4", "crafting_table");
		// Two gates.
		for (int gate = 0; gate < 2; gate++) {
			int left = -70 - gate * 8;
			for (int i = 0; i < 25; i++) {
				if (i % 5 == 0 || i % 5 == 4 || i / 5 == 0 || i / 5 == 4) {
					this.set("%d %d 3".formatted(left + i % 5, i / 5), "bigfatmod:quantum_gate");
				}
			}
			this.set("%d 0 3".formatted(left - 1), "bigfatmod:power_inlet");
			this.set("%d 1 3".formatted(left - 1), "bigfatmod:creative_battery");
		}
		BlockPos port = this.at("-50 0 1");
		BlockPos first = this.at("-70 0 3");
		BlockPos second = this.at("-78 0 3");
		BlockPos start = this.at("-58 1 0");
		BlockPos end = this.at("-56 1 0");
		BlockPos forgePos = this.at("-90 3 0");
		this.set("-90 3 0", "bigfatmod:starforge[facing=north]");
		this.set("-90 2 0", "bigfatmod:large_battery");
		this.server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			ItemStack linked = new ItemStack(ModItems.LINKED_SINGULARITY);
			linked.set(ModComponents.LINK, 4242L);
			((com.extractmaps.bigfatmod.far.SpaceFolderBlockEntity)level.getBlockEntity(port)).container().setItem(0, new ItemStack(ModItems.SPACE_CELLS.get(4)));
			for (BlockPos gate : List.of(first, second)) {
				((GateBlockEntity)level.getBlockEntity(gate)).container().setItem(0, linked.copy());
			}
			var player = s.getPlayerList().getPlayers().getFirst();
			ItemStack card = new ItemStack(ModItems.SETTINGS_CARD);
			player.setShiftKeyDown(true);
			SettingsCardItem.use(card, level.getBlockEntity(start), player);
			player.setShiftKeyDown(false);
			SettingsCardItem.use(card, level.getBlockEntity(end), player);
			StarforgeBlockEntity forge = (StarforgeBlockEntity)level.getBlockEntity(forgePos);
			forge.ring().forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.STAR_RING.defaultBlockState()));
			forge.insert(forge.capacity());
			forge.container().setItem(0, new ItemStack(ModItems.SINGULARITY));
			forge.container().setItem(1, new ItemStack(ModItems.DENSE_MATTER, 64));
		});
		this.look(-55, 4.5, -7, 0, 25);
		this.context.waitTicks(60);
		this.picture("far_network");
		this.look(-48, 4.5, -5, 0, 20);
		this.context.waitTicks(30);
		this.picture("far_folder");
		this.look(-72, 4, -8, 0, 10);
		this.context.waitTicks(60);
		this.picture("far_gates");
		this.server.runOnServer(s -> ((StarforgeBlockEntity)s.overworld().getBlockEntity(forgePos)).press(s.getPlayerList().getPlayers().getFirst(), StarforgeBlockEntity.BUTTON_LIGHT));
		for (int i = 0; i < 5; i++) {
			this.server.runOnServer(s -> ((StarforgeBlockEntity)s.overworld().getBlockEntity(forgePos)).press(s.getPlayerList().getPlayers().getFirst(), StarforgeBlockEntity.BUTTON_MORE));
		}
		this.server.runCommand("gamemode spectator @a");
		this.look(-90, 11, -7, 0, 30);
		this.context.waitTicks(300);
		this.picture("far_star");
		this.server.runCommand("gamemode creative @a");
		String[][] screens = {
			{"-58 1 0", "wormhole"}, {"-54 1 0", "beacon"}, {"-52 1 0", "anchor"}, {"-50 0 1", "folder"}, {"-70 0 3", "gate"}, {"-90 3 0", "starforge"}
		};
		for (String[] screen : screens) {
			this.screen(screen[0], "screen_" + screen[1], FarScreen.class);
		}

		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:quantum_connector 2");
		this.context.waitTicks(3);
		BlockPos into = this.at("-64 0 0");
		BlockPos out = this.at("-64 0 -4");
		this.set("-64 1 0", "bigfatmod:creative_battery");
		this.set("-64 1 -4", "bigfatmod:small_battery");
		this.server.runOnServer(s -> {
			ItemStack held = s.getPlayerList().getPlayers().getFirst().getMainHandItem();
			for (BlockPos pos : List.of(into, out)) {
				s.overworld().setBlockAndUpdate(pos, ModBlocks.QUANTUM_CONNECTOR.defaultBlockState());
				((ConnectorBlockEntity)s.overworld().getBlockEntity(pos)).applyComponentsFromItemStack(held);
			}
		});
		this.context.waitTicks(25);
		this.screen("-64 0 0", "screen_connector", FarScreen.class);
		this.visitRealm();
	}

	/** Building blocks, tools, the engineer and a drone. */
	private void showGear() {
		this.server.runCommand("gamemode creative @a");
		this.server.runCommand("clear @a");
		this.look(60, 5, -8, 0, 15);
		this.context.waitTicks(40);
		for (int x = 50; x <= 82; x++) {
			for (int z = -3; z <= 6; z++) {
				this.set("%d -1 %d".formatted(x, z), "smooth_stone");
			}
		}
		String[] sets = {"hull", "novium", "nexite"};
		for (int i = 0; i < sets.length; i++) {
			int x = 50 + i * 6;
			String name = "bigfatmod:" + sets[i];
			for (int dx = 0; dx < 3; dx++) {
				for (int y = 0; y < 3; y++) {
					this.set("%d %d 4".formatted(x + dx, y), name + "_bricks");
				}
				this.set("%d 0 2".formatted(x + dx), name + "_brick_wall[up=%s,%s]".formatted(dx != 1, dx == 0 ? "east=low" : dx == 2 ? "west=low" : "east=low,west=low"));
			}
			for (int y = 0; y < 3; y++) {
				this.set("%d %d 4".formatted(x + 3, y), name + "_pillar");
			}
			this.set("%d 0 3".formatted(x), name + "_brick_stairs[facing=south]");
			this.set("%d 0 3".formatted(x + 1), name + "_brick_slab");
			this.set("%d 0 3".formatted(x + 3), i == 0 ? "bigfatmod:hull_plating" : name + "_block");
		}
		for (int i = 0; i < 9; i++) {
			this.set("%d %d 4".formatted(69 + i % 3, i / 3), "bigfatmod:clear_glass");
			if (i != 2) {
				this.set("%d %d 4".formatted(73 + i % 3, i / 3), "bigfatmod:glowing_glass");
			}
		}
		this.set("69 0 3", "bigfatmod:light_fixture[facing=up]");
		this.set("71 0 3", "bigfatmod:sensor_light[facing=up,lit=false]");
		this.set("73 0 3", "bigfatmod:tiny_explosive");
		this.look(59, 4, -6, 0, 15);
		this.context.waitTicks(30);
		this.picture("gear_blocks");
		this.look(71, 3, -2, 0, 15);
		this.context.waitTicks(10);
		this.picture("gear_glass");

		// A network with a dock and a drive bay that gets no channel, because the cable to it is cut.
		for (int x = 77; x <= 81; x++) {
			this.set("%d 0 4".formatted(x), "bigfatmod:network_cable");
		}
		this.set("76 0 4", "bigfatmod:power_inlet");
		this.set("76 1 4", "bigfatmod:creative_battery");
		this.set("78 1 4", "bigfatmod:drive_bay[facing=north]");
		this.server.runOnServer(s -> ((DriveBayBlockEntity)s.overworld().getBlockEntity(this.at("78 1 4"))).inventory().setItem(0, new ItemStack(ModItems.ITEM_CELLS.get(16))));
		this.set("77 1 4", "bigfatmod:drone_dock");
		BlockPos dockPos = this.at("77 1 4");
		BlockPos gap = this.at("80 0 4");
		this.context.waitTicks(80);
		this.server.runOnServer(s -> {
			DroneDockBlockEntity dock = (DroneDockBlockEntity)s.overworld().getBlockEntity(dockPos);
			dock.setOwner(s.getPlayerList().getPlayers().getFirst());
			dock.container().setItem(0, new ItemStack(net.minecraft.world.item.Items.TORCH, 32));
			dock.container().setItem(1, new ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 16));
			check(dock.stock() != null, "the dock is " + dock.networkState());
			try (Transaction transaction = Transaction.openOuter()) {
				long put = dock.stock().insert(ItemVariant.of(ModItems.NETWORK_CABLE), 20, transaction);
				check(put == 20, "only " + put + " cables fit, power " + dock.network().storedPower());
				transaction.commit();
			}
			s.overworld().setBlockAndUpdate(gap, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		});
		this.look(79, 3, -1, 0, 20);
		for (int i = 0; i < 60 && !this.server.computeOnServer(s -> ((DroneDockBlockEntity)s.overworld().getBlockEntity(dockPos)).isFlying()); i++) {
			this.context.waitTick();
		}
		this.context.waitTicks(12);
		this.context.takeScreenshot("gear_drone");
		this.context.waitTicks(60);
		check(this.server.computeOnServer(s -> s.overworld().getBlockState(gap).is(ModBlocks.NETWORK_CABLE)), "the drone mended nothing: " + this.server.computeOnServer(s -> ((DroneDockBlockEntity)s.overworld().getBlockEntity(dockPos)).numbers().stream().map(n -> n.getAsLong()).toList() + " " + ((DroneDockBlockEntity)s.overworld().getBlockEntity(dockPos)).network().storedPower()));
		this.screen("77 1 4", "screen_dock", FarScreen.class);
		this.close();

		// With real clicks: the scanner on a network where nothing has power.
		this.set("76 1 4", "air");
		this.server.runCommand("setblock %d %d %d air".formatted(this.at("76 0 4").getX(), this.at("76 0 4").getY(), this.at("76 0 4").getZ()));
		this.context.waitTicks(20);
		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:network_scanner");
		this.look(79.5, 1.62, 1.5, 0, 22);
		this.context.waitTicks(10);
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		this.context.waitForScreen(com.extractmaps.bigfatmod.client.network.NetworkScreen.class);
		this.picture("screen_scanner");
		this.close();
		this.look(79, 3, -1, 0, 20);
		this.context.waitTicks(10);
		this.picture("gear_broken");

		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:guide_tablet");
		this.look(78.5, 2.9, -3, 180, -30);
		this.context.waitTicks(10);
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		this.context.waitForScreen(com.extractmaps.bigfatmod.client.GuideScreen.class);
		this.picture("screen_guide");
		this.context.setScreen(() -> {
			var guide = new com.extractmaps.bigfatmod.client.GuideScreen("guide-network");
			return guide;
		});
		this.picture("screen_guide_network");
		this.close();

		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:engraver");
		this.look(65, 3, -6, 180, -20);
		this.context.waitTicks(5);
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		this.context.waitForScreen(FarScreen.class);
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(0).set(new ItemStack(ModItems.STEEL_PLATE, 4)));
		this.context.waitTicks(3);
		this.context.getInput().typeChars("Ore line 1");
		this.context.waitTicks(5);
		this.picture("screen_engraver");
		this.close();

		BlockPos stand = this.at("65 0 -1");
		this.server.runCommand("summon villager %d %d %d {VillagerData:{profession:\"bigfatmod:engineer\",level:3,type:\"plains\"},NoAI:1b,Rotation:[180f,0f]}".formatted(stand.getX(), stand.getY(), stand.getZ()));
		this.set("66 0 -1", "bigfatmod:cell_workbench[facing=north]");
		String[] held = {"novium_sword", "nexite_pickaxe", "wrench", "color_sprayer", "heat_tool", "rail_cannon", "charged_staff", "network_scanner", "name_plate"};
		for (int i = 0; i < held.length; i++) {
			this.server.runCommand("item replace entity @a hotbar.%d with bigfatmod:%s".formatted(i, held[i]));
		}
		this.look(65.5, 1.9, -4, 0, 10);
		this.context.waitTicks(20);
		this.picture("gear_engineer");
		var villager = new java.util.concurrent.atomic.AtomicReference<String>();
		this.server.runOnServer(s -> {
			var found = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, new net.minecraft.world.phys.AABB(stand).inflate(2)).getFirst();
			villager.set(found.getName().getString() + " " + found.getOffers().size());
			var player = s.getPlayerList().getPlayers().getFirst();
			found.setTradingPlayer(player);
			found.openTradingScreen(player, found.getDisplayName(), 3);
		});
		check(villager.get().startsWith("Engineer") && !villager.get().endsWith(" 0"), "the villager is " + villager.get());
		this.context.waitTicks(10);
		this.picture("screen_trades");
		this.close();
	}

	private void visitRealm() {
		this.look(-64, 1.62, -10, 0, 0);
		this.context.waitTicks(5);
		net.minecraft.world.phys.Vec3 before = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
		this.server.runCommand("item replace entity @a weapon.mainhand with bigfatmod:quantum_ring");
		this.context.waitTicks(5);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Realms.DIMENSION, 200);
		this.context.waitTicks(40);
		this.picture("realm_small");
		this.server.runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			Realms realms = Realms.of(s);
			Realm realm = realms.ofOwner(player.getUUID());
			ServerLevel level = s.getLevel(Realms.DIMENSION);
			BlockPos wall = realm.pad().offset(5, 3, 0);
			check(level.getBlockState(wall).is(ModBlocks.REALM_WALL), "no wall");
			RealmConsoleBlockEntity console = (RealmConsoleBlockEntity)level.getBlockEntity(realm.console());
			console.container().setItem(0, new ItemStack(ModItems.REALM_EXPANSIONS.get(33)));
			console.press(player, RealmConsoleBlockEntity.BUTTON_EXPAND);
			check(realm.size() == 9, "it skipped a size");
			console.container().setItem(0, new ItemStack(ModItems.REALM_EXPANSIONS.get(17)));
			console.press(player, RealmConsoleBlockEntity.BUTTON_EXPAND);
			check(realm.size() == 17, "the realm is " + realm.size());
			check(level.getBlockState(wall).isAir(), "the old wall is still there");
			check(level.getBlockState(realm.pad().offset(9, 18, 9)).is(ModBlocks.REALM_WALL), "no new corner");
			check(realms.at(realm.console()) == realm, "the console does not find its realm");
			check(!realm.mayEnter(java.util.UUID.randomUUID()), "strangers may come in");
			player.openMenu(console);
		});
		this.context.waitForScreen(FarScreen.class);
		this.context.waitTicks(5);
		this.picture("screen_realm");
		this.context.setScreen(() -> null);
		this.picture("realm_large");
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, 200);
		this.context.waitTicks(20);
		double away = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position().distanceTo(before));
		check(away < 1.5, "came back " + away + " blocks away");
	}

	/** Needs the quality of life mod beside this one: the ring is put on with a real click, and used with that mod's key. */
	private void wearRing() {
		this.server.runCommand("gamemode survival @a");
		this.server.runCommand("clear @a");
		this.server.runCommand("item replace entity @a hotbar.0 with bigfatmod:quantum_ring");
		this.server.runCommand("item replace entity @a hotbar.1 with minecraft:stick");
		this.context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		this.context.waitTicks(5);
		Vec3 before = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());

		this.context.getInput().pressKey(options -> options.keyInventory);
		this.context.waitForScreen(net.minecraft.client.gui.screens.inventory.InventoryScreen.class);
		// Once carried into the slot by hand, and then off and on again as a shift click does it.
		this.clickSlot(36);
		this.clickSlot(47);
		check(!wornRing(this.server).isEmpty(), "the ring does not fit in its slot");
		for (int slot : new int[] {47, -1}) {
			this.context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, slot < 0 ? ringIn(client.player.containerMenu) : slot, 0, ContainerInput.QUICK_MOVE, client.player));
			this.context.waitTicks(3);
			check(wornRing(this.server).isEmpty() == (slot == 47), "shift click on slot " + slot);
		}
		this.picture("ring_worn");
		this.close();
		check(this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().countItem(ModItems.QUANTUM_RING)) == 0, "the ring is not worn");
		check(!wornRing(this.server).isEmpty(), "the ring is gone");

		var key = this.context.computeOnClient(client -> java.util.Arrays.stream(client.options.keyMappings).filter(each -> each.getName().contains("trinket")).findFirst().orElseThrow());
		this.context.runOnClient(client -> {
			for (var other : client.options.keyMappings) {
				check(other == key || other.getName().startsWith("key.debug") || !other.same(key), "the same key does " + other.getName());
			}
		});

		this.context.getInput().pressKey(key);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Realms.DIMENSION, 200);
		this.context.waitTicks(10);
		this.context.getInput().pressKey(key);
		this.context.waitTicks(10);
		check(this.context.computeOnClient(client -> client.level.dimension() == Realms.DIMENSION), "the ring did not wait");
		this.picture("ring_realm");
		this.context.waitTicks(40);
		this.context.getInput().pressKey(key);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, 200);
		this.context.waitTicks(50);
		double away = this.server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position().distanceTo(before));
		check(away < 1.5, "came back " + away + " blocks away");

		// With sneak it chooses the realm of someone who let this player in, and remembers that.
		java.util.UUID friend = java.util.UUID.randomUUID();
		this.server.runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			addRealm(Realms.of(s), friend, player.getUUID());
		});
		this.context.getInput().holdKey(options -> options.keyShift);
		this.context.waitTicks(5);
		this.context.getInput().pressKey(key);
		this.context.waitTicks(5);
		this.picture("ring_choice");
		this.context.getInput().releaseKey(options -> options.keyShift);
		this.context.waitTicks(5);
		check(friend.equals(wornRing(this.server).get(ModComponents.REALM)), "the worn ring did not remember the realm");
		this.context.getInput().pressKey(key);
		this.context.waitFor(client -> client.level != null && client.level.dimension() == Realms.DIMENSION, 200);
		this.context.waitTicks(5);
		check(this.server.computeOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			return friend.equals(Realms.of(s).at(player.blockPosition()).owner());
		}), "this is another realm");
		check(!wornRing(this.server).isEmpty(), "the ring was lost on the way");
	}

	private static int ringIn(net.minecraft.world.inventory.AbstractContainerMenu menu) {
		return menu.slots.stream().filter(slot -> slot.getItem().is(ModItems.QUANTUM_RING)).findFirst().orElseThrow().index;
	}

	private void clickSlot(int index) {
		int[] place = this.context.computeOnClient(client -> {
			var slot = client.player.containerMenu.getSlot(index);
			return new int[] {slot.x + 8, slot.y + 8};
		});
		this.click(place[0], place[1]);
	}

	/** A second player can't join this test, so their realm is made from the saved form. */
	@SuppressWarnings("unchecked")
	private static void addRealm(Realms realms, java.util.UUID owner, java.util.UUID guest) {
		try {
			var make = Realm.class.getDeclaredConstructor(java.util.UUID.class, String.class, int.class, int.class, int.class, int.class, List.class);
			make.setAccessible(true);
			var list = Realms.class.getDeclaredField("realms");
			list.setAccessible(true);
			((List<Realm>)list.get(realms)).add(make.newInstance(owner, "Friend", 1, 9, 0, 1, List.of(new Realm.Guest(guest, "Guest"))));
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** The quality of life mod is not there when this is compiled. */
	private static ItemStack wornRing(TestServerContext server) {
		return server.computeOnServer(s -> {
			try {
				var type = Class.forName("com.extractmaps.bigfatmod.qol.trinket.TrinketContainer");
				var worn = (net.minecraft.world.Container)type.getMethod("of", net.minecraft.world.entity.player.Player.class).invoke(null, s.getPlayerList().getPlayers().getFirst());
				for (int i = 0; i < worn.getContainerSize(); i++) {
					if (worn.getItem(i).is(ModItems.QUANTUM_RING)) {
						return worn.getItem(i);
					}
				}
				return ItemStack.EMPTY;
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("run this with the quality of life mod", e);
			}
		});
	}

	private static Entry entry(Item item, long amount) {
		return new Entry(ItemVariant.of(item), amount);
	}

	private static ItemStack blueprint(ServerLevel level, Blueprint.Kind kind, List<Entry> results, Entry... inputs) {
		Entry[] out = new Entry[Blueprint.OUTPUTS];
		for (int i = 0; i < results.size(); i++) {
			out[i] = results.get(i);
		}

		ItemStack stack = new ItemStack(ModItems.BLUEPRINT);
		stack.set(ModComponents.BLUEPRINT, Blueprint.write(level, kind, java.util.Arrays.copyOf(inputs, Blueprint.INPUTS), out, 0));
		return stack;
	}

	private void openMenu(String offset, Class<? extends Screen> type) {
		BlockPos pos = this.at(offset);
		this.context.setScreen(() -> null);
		this.server.runCommand("tp @a %d %d %d 0 20".formatted(pos.getX(), pos.getY() + 1, pos.getZ() - 3));
		this.server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(s.overworld().getBlockEntity(pos) instanceof MainframeBlockEntity mainframe ? mainframe.main() : (MenuProvider)s.overworld().getBlockEntity(pos)));
		this.context.waitForScreen(type);
		this.context.getInput().setCursorPos(1, 1);
		this.context.waitTicks(3);
	}

	/** As a player does it, so that the server knows too. */
	private void close() {
		this.context.runOnClient(client -> client.player.closeContainer());
		this.context.waitTicks(2);
	}

	private void picture(String name) {
		this.context.getInput().setCursorPos(1, 1);
		this.context.waitTicks(4);
		this.context.runOnClient(client -> client.gui.toastManager().clear());
		this.context.waitTick();
		this.context.takeScreenshot(name);
	}

	private void ghost(int index, Item item) {
		this.server.runOnServer(s -> {
			LogisticsMenu menu = (LogisticsMenu)s.getPlayerList().getPlayers().getFirst().containerMenu;
			for (int slot = 0; slot < menu.slots.size(); slot++) {
				if (menu.listIndex(slot) == index) {
					menu.setGhost(slot, ItemVariant.of(item));
				}
			}
		});
	}

	private void cards(Card... cards) {
		this.server.runOnServer(s -> {
			for (int i = 0; i < cards.length; i++) {
				s.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(i).set(new ItemStack(cards[i].item()));
			}
		});
	}

	/** Clicks a place on a screen of any size. */
	private void clickOn(int x, int y, int button) {
		double[] cursor = this.context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			PanelScreen<?> screen = (PanelScreen<?>)client.gui.screen();
			return new double[] {(screen.left() + x) * scale, (screen.top() + y) * scale};
		});
		this.context.getInput().setCursorPos(cursor[0], cursor[1]);
		this.context.waitTick();
		this.context.getInput().pressMouse(button);
		this.context.waitTicks(3);
	}

	/** Clicks the button with these words on it or in its tooltip. */
	private void press(Component text) {
		double[] cursor = this.context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			for (var child : client.gui.screen().children()) {
				if (child instanceof AbstractWidget widget && widget.isVisible() && (widget.getMessage().equals(text) || PanelScreen.isSideButton(client.gui.screen(), widget, text))) {
					return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
				}
			}

			throw new AssertionError("no button " + text);
		});
		this.context.getInput().setCursorPos(cursor[0], cursor[1]);
		this.context.waitTick();
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(3);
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
			this.countMeteorites(level, spread);
			for (int x = -2; x <= 1; x++) {
				for (int z = -2; z <= 1; z++) {
					ChunkPos chunk = spread.chosenChunk(level, x, z);
					BlockPos seed = chunk == null ? null : findSeed(level, chunk);
					tries[0]++;
					if (seed != null) {
						tries[1]++;
						best = seed;
						int ore = 0;
						for (BlockPos pos : BlockPos.betweenClosed(seed.offset(-8, -8, -8), seed.offset(8, 8, 8))) {
							ore += level.getBlockState(pos).is(ModBlocks.NOVIUM_ORE) ? 1 : 0;
						}
						System.out.println("zzz a meteorite with " + ore + " novium ore");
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

	/** How many there are within 1000 blocks of any place on a big part of the map. */
	private void countMeteorites(ServerLevel level, SpreadPlacement spread) {
		long start = System.nanoTime();
		java.util.List<BlockPos> all = new java.util.ArrayList<>();
		for (int x = -6; x < 6; x++) {
			for (int z = -6; z < 6; z++) {
				ChunkPos chunk = spread.chosenChunk(level, x, z);
				if (chunk != null) {
					all.add(chunk.getMiddleBlockPosition(0));
				}
			}
		}
		long time = (System.nanoTime() - start) / 1_000_000;
		int[] places = new int[8];
		int edge = 5 * spread.spacing() * 16;
		for (int x = -edge; x <= edge; x += 200) {
			for (int z = -edge; z <= edge; z += 200) {
				BlockPos here = new BlockPos(x, 0, z);
				places[(int)Math.min(7, all.stream().filter(pos -> pos.closerThan(here, 1000)).count())]++;
			}
		}
		double nearest = Double.MAX_VALUE;
		for (BlockPos a : all) {
			for (BlockPos b : all) {
				nearest = a.equals(b) ? nearest : Math.min(nearest, Math.sqrt(a.distSqr(b)));
			}
		}
		System.out.println("zzz " + all.size() + " of 144 squares have good land, in " + time + " ms. Meteorites within 1000 blocks: " + java.util.Arrays.toString(places) + ", nearest two " + (int)nearest);
		check(nearest >= 1000, "two meteorites are too close");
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
