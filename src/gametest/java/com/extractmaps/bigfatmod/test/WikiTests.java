package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.crafting.Blueprint;
import com.extractmaps.bigfatmod.crafting.DispatcherBlockEntity;
import com.extractmaps.bigfatmod.crafting.MainframeBlock;
import com.extractmaps.bigfatmod.logistics.LogisticsBlockEntity;
import com.extractmaps.bigfatmod.logistics.LogisticsMenu;
import com.extractmaps.bigfatmod.machine.DeviceMenu;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.storage.CellContents.Entry;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.extractmaps.bigfatmod.network.NexusCoreBlock;
import com.extractmaps.bigfatmod.network.NetworkDevice;
import com.extractmaps.bigfatmod.network.DriveBayBlockEntity;
import com.extractmaps.bigfatmod.machine.DeviceBlockEntity;
import com.extractmaps.bigfatmod.machine.DeviceStatus;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;

/**
 * Builds every layout that the wiki shows, and checks that it works. What the blocks look like then is written to wiki_states in the run folder, where
 * wiki/build.py finds it.
 */
public class WikiTests {
	private static final BlockPos ORIGIN = new BlockPos(1, 2, 1);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static BlockPos pos(JsonArray place) {
		return ORIGIN.offset(place.get(0).getAsInt(), place.get(1).getAsInt(), place.get(2).getAsInt());
	}

	private static long water(GameTestHelper helper, BlockPos pos) {
		long amount = 0;
		for (StorageView<FluidVariant> view : FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), null).nonEmptyViews()) {
			amount += view.getResource().isOf(Fluids.WATER) ? view.getAmount() : 0;
		}

		return amount;
	}

	private static boolean works(GameTestHelper helper, BlockPos pos, String wanted, long poured) {
		return switch (wanted) {
			case "WORKING" -> helper.getBlockEntity(pos, DeviceBlockEntity.class).deviceStatus() == DeviceStatus.WORKING;
			case "ONLINE" -> helper.getBlockEntity(pos, NetworkDevice.class).isOnline();
			case "FORMED" -> helper.getBlockState(pos).getValue(MainframeBlock.FORMED);
			case "CORE" -> helper.getBlockState(pos).getValue(NexusCoreBlock.COMPLETE);
			case "WATER" -> water(helper, pos) > poured;
			default -> helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof DriveBayBlockEntity drive ? drive.stock() != null && drive.stock().amount(ItemVariant.of(item(wanted))) > 0 : helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof Container container
				&& container.countItem(BuiltInRegistries.ITEM.getValue(Identifier.parse(wanted))) > 0;
		};
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	private static Entry[] entries(JsonArray items, int length) {
		Entry[] out = new Entry[length];
		for (int i = 0; i < items.size(); i++) {
			out[i] = items.get(i).getAsString().isEmpty() ? null : new Entry(ItemVariant.of(item(items.get(i).getAsString())), 1);
		}

		return out;
	}

	private static void each(JsonObject layout, String key, Consumer<JsonArray> use) {
		if (layout.has(key)) {
			layout.getAsJsonArray(key).forEach(entry -> use.accept(entry.getAsJsonArray()));
		}
	}

	/** What a player sets in the screens: lists, blueprints and the chest button. */
	private static void setUp(GameTestHelper helper, JsonObject layout) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		each(layout, "list", list -> {
			player.snapTo(helper.absoluteVec(Vec3.atCenterOf(pos(list))));
			LogisticsMenu menu = (LogisticsMenu)helper.getBlockEntity(pos(list), LogisticsBlockEntity.class).createMenu(1, player.getInventory(), player);
			for (int slot = 0; slot < menu.slots.size(); slot++) {
				if (menu.listIndex(slot) == list.get(3).getAsInt()) {
					menu.setGhost(slot, ItemVariant.of(item(list.get(4).getAsString())));
				}
			}
		});
		each(layout, "eject", at -> helper.getBlockEntity(pos(at), DeviceBlockEntity.class).createMenu(1, player.getInventory(), player).clickMenuButton(player, DeviceMenu.BUTTON_EJECT));
		each(layout, "blueprints", written -> {
			ItemStack stack = new ItemStack(ModItems.BLUEPRINT);
			stack.set(ModComponents.BLUEPRINT, Blueprint.write(helper.getLevel(), Blueprint.Kind.valueOf(written.get(3).getAsString()), entries(written.get(4).getAsJsonArray(), Blueprint.INPUTS), entries(written.get(5).getAsJsonArray(), Blueprint.OUTPUTS), 0));
			Container papers = helper.getBlockEntity(pos(written), DispatcherBlockEntity.class).inventory();
			int slot = 0;
			while (!papers.getItem(slot).isEmpty()) {
				slot++;
			}

			papers.setItem(slot, stack);
		});
		helper.runAtTickTime(40, () -> each(layout, "stock", stored -> {
			try (Transaction transaction = Transaction.openOuter()) {
				helper.getBlockEntity(pos(stored), DriveBayBlockEntity.class).stock().insert(ItemVariant.of(item(stored.get(3).getAsString())), stored.get(4).getAsInt(), transaction);
				transaction.commit();
			}
		}));
		helper.runAtTickTime(60, () -> each(layout, "order", order -> {
			var crafting = helper.getBlockEntity(pos(order), DriveBayBlockEntity.class).network().crafting();
			helper.assertTrue(crafting.start(crafting.plan(ItemVariant.of(item(order.get(3).getAsString())), order.get(4).getAsInt()), null), "the order did not start");
		}));
	}

	private static void build(GameTestHelper helper, String name) {
		JsonObject layout;
		try (var reader = new InputStreamReader(WikiTests.class.getResourceAsStream("/wiki_layouts.json"), StandardCharsets.UTF_8)) {
			layout = GSON.fromJson(reader, JsonObject.class).getAsJsonObject(name);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}

		Map<String, BlockPos> places = new TreeMap<>();
		layout.getAsJsonArray("steps").forEach(step -> step.getAsJsonArray().get(1).getAsJsonArray().forEach(entry -> {
			JsonArray block = entry.getAsJsonArray();
			String state = block.get(3).getAsString();
			if (state.startsWith("item:")) {
				return;
			}

			try {
				helper.setBlock(pos(block), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
			} catch (CommandSyntaxException e) {
				throw new IllegalStateException(state, e);
			}

			places.put(block.get(0) + "," + block.get(1) + "," + block.get(2), pos(block));
		}));

		// What a player places looks at its neighbours first.
		places.values().forEach(at -> {
			BlockPos there = helper.absolutePos(at);
			helper.getLevel().setBlock(there, Block.updateFromNeighbourShapes(helper.getLevel().getBlockState(there), helper.getLevel(), there), Block.UPDATE_CLIENTS);
		});

		long poured = 0;
		if (layout.has("pour")) {
			JsonArray pour = layout.getAsJsonArray("pour").get(0).getAsJsonArray();
			poured = pour.get(3).getAsInt() * FluidConstants.BUCKET;
			try (Transaction transaction = Transaction.openOuter()) {
				FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos(pour)), null).insert(FluidVariant.of(Fluids.WATER), poured, transaction);
				transaction.commit();
			}
		}

		layout.getAsJsonArray("fill").forEach(entry -> {
			JsonArray fill = entry.getAsJsonArray();
			BlockEntity filled = helper.getLevel().getBlockEntity(helper.absolutePos(pos(fill)));
			(filled instanceof DriveBayBlockEntity drive ? drive.inventory() : (Container)filled)
				.setItem(fill.get(3).getAsInt(), new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(fill.get(4).getAsString())), fill.get(5).getAsInt()));
		});

		setUp(helper, layout);
		List<JsonArray> checks = new ArrayList<>();
		layout.getAsJsonArray("check").forEach(check -> checks.add(check.getAsJsonArray()));
		Set<JsonArray> done = new HashSet<>();
		long before = poured;
		helper.succeedWhen(() -> {
			checks.stream().filter(check -> works(helper, pos(check), check.get(3).getAsString(), before)).forEach(done::add);
			checks.forEach(check -> helper.assertTrue(done.contains(check), name + " is not working yet: " + check));
			helper.assertTrue(helper.getTick() > 20, "still settling");
			Map<String, String> states = new TreeMap<>();
			places.forEach((place, at) -> states.put(place, BlockStateParser.serialize(helper.getBlockState(at))));
			try {
				Files.createDirectories(Path.of("wiki_states"));
				Files.writeString(Path.of("wiki_states", name + ".json"), GSON.toJson(states));
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	@GameTest(maxTicks = 200)
	public void firstPower(GameTestHelper helper) {
		build(helper, "first-power");
	}

	@GameTest(maxTicks = 200)
	public void powerAroundCorners(GameTestHelper helper) {
		build(helper, "power-around-corners");
	}

	@GameTest(maxTicks = 200)
	public void batteryTower(GameTestHelper helper) {
		build(helper, "battery-tower");
	}

	@GameTest(maxTicks = 600)
	public void smallBoiler(GameTestHelper helper) {
		build(helper, "small-boiler");
	}

	@GameTest(maxTicks = 300)
	public void pumpToTank(GameTestHelper helper) {
		build(helper, "pump-to-tank");
	}

	@GameTest(maxTicks = 800)
	public void oreLine(GameTestHelper helper) {
		build(helper, "ore-line");
	}

	@GameTest(maxTicks = 800)
	public void chipLine(GameTestHelper helper) {
		build(helper, "chip-line");
	}

	@GameTest(maxTicks = 100)
	public void crystalGarden(GameTestHelper helper) {
		build(helper, "crystal-garden");
	}

	@GameTest(maxTicks = 100)
	public void waterMixing(GameTestHelper helper) {
		build(helper, "water-mixing");
	}

	@GameTest(maxTicks = 1000)
	public void sapTap(GameTestHelper helper) {
		build(helper, "sap-tap");
	}

	@GameTest(maxTicks = 400)
	public void solarField(GameTestHelper helper) {
		build(helper, "solar-field");
	}

	@GameTest(maxTicks = 300)
	public void fastCrystals(GameTestHelper helper) {
		build(helper, "fast-crystals");
	}

	@GameTest(maxTicks = 500)
	public void drillSite(GameTestHelper helper) {
		build(helper, "drill-site");
	}

	@GameTest(maxTicks = 200)
	public void cablePower(GameTestHelper helper) {
		build(helper, "cable-power");
	}

	@GameTest(maxTicks = 200)
	public void firstNetwork(GameTestHelper helper) {
		build(helper, "first-network");
	}

	@GameTest(maxTicks = 300)
	public void largeNetwork(GameTestHelper helper) {
		build(helper, "large-network");
	}

	@GameTest(maxTicks = 200)
	public void colouredBranches(GameTestHelper helper) {
		build(helper, "coloured-branches");
	}

	@GameTest(maxTicks = 600)
	public void furnaceLoop(GameTestHelper helper) {
		build(helper, "furnace-loop");
	}

	@GameTest(maxTicks = 600)
	public void firstCrafting(GameTestHelper helper) {
		build(helper, "first-crafting");
	}

	@GameTest(maxTicks = 600)
	public void machineCrafting(GameTestHelper helper) {
		build(helper, "machine-crafting");
	}

	@GameTest(maxTicks = 600)
	public void largeMainframe(GameTestHelper helper) {
		build(helper, "large-mainframe");
	}

	@GameTest(maxTicks = 200)
	public void wormhole(GameTestHelper helper) {
		build(helper, "wormhole");
	}

	@GameTest(maxTicks = 200)
	public void gate(GameTestHelper helper) {
		build(helper, "gate");
	}

	@GameTest(maxTicks = 200)
	public void spaceFolder(GameTestHelper helper) {
		build(helper, "space-folder");
	}

	@GameTest(maxTicks = 200)
	public void droneDock(GameTestHelper helper) {
		build(helper, "drone-dock");
	}
}
