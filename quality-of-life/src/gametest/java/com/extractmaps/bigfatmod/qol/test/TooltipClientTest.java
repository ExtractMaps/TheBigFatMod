package com.extractmaps.bigfatmod.qol.test;

import com.extractmaps.bigfatmod.qol.client.tooltip.TooltipEffects;
import com.extractmaps.bigfatmod.qol.client.tooltip.Tooltips;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** Points the mouse at one item of every tier and takes pictures of the tooltips. */
public class TooltipClientTest implements FabricClientGameTest {
	private static final String[][] ITEMS = {
		{"common", "bread"},
		{"uncommon", FabricLoader.getInstance().isModLoaded("bigfatmod") ? "bigfatmod:millstone" : "golden_helmet"},
		{"rare", "diamond_chestplate"},
		{"epic", "diamond_pickaxe[enchantments={efficiency:5,unbreaking:2,mending:1}]"},
		{"legendary", "netherite_sword[enchantments={sharpness:5,looting:2,fire_aspect:1,vanishing_curse:1}]"},
		{"artifact", "elytra[enchantments={unbreaking:3,mending:1}]"},
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.runs("tooltip")) {
			return;
		}
		checkPlace();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamemode survival @a");
			for (int i = 0; i < ITEMS.length; i++) {
				server.runCommand("item replace entity @a hotbar.%d with %s".formatted(i, ITEMS[i][1]));
			}
			context.waitTicks(10);
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(3);

			for (int i = 0; i < ITEMS.length; i++) {
				int slot = i;
				double[] cursor = context.computeOnClient(client -> {
					double scale = client.getWindow().getGuiScale();
					int left = (client.getWindow().getGuiScaledWidth() - 176) / 2;
					int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
					return new double[] {(left + 16 + slot * 18) * scale, (top + 150) * scale};
				});
				context.getInput().setCursorPos(cursor[0], cursor[1]);
				context.waitTicks(4);
				for (int frame = 0; frame < 2; frame++) {
					context.takeScreenshot("tooltip_" + ITEMS[i][0] + "_" + frame);
					context.waitTicks(9);
				}

				String last = context.computeOnClient(client -> {
					List<net.minecraft.network.chat.Component> lines = Screen.getTooltipFromItem(client, client.player.getInventory().getItem(slot));
					return Tooltips.plain(lines.getLast().getString());
				});
				if (!last.startsWith(ITEMS[i][0].toUpperCase(java.util.Locale.ROOT) + " ")) {
					throw new AssertionError(ITEMS[i][1] + " says \"" + last + "\" instead of " + ITEMS[i][0]);
				}
			}
			if (FabricLoader.getInstance().isModLoaded("roughlyenoughitems")) {
				context.getInput().setCursorPos(816, 200);
				context.waitTicks(6);
				context.takeScreenshot("item_list_right");
				context.getInput().setCursorPos(640, 200);
				context.waitTicks(6);
				context.takeScreenshot("item_list_left");
			}
			context.setScreen(() -> null);
			checkSearch(context);
		}
	}

	/** Next to the cursor there is space on both sides, and a tooltip that fits on neither side stays on the right. */
	private static void checkPlace() {
		var style = ItemTier.RARE.style();
		int right = TooltipEffects.besideCursor(0, 100, 80, 400, style);
		int left = TooltipEffects.besideCursor(0, 350, 80, 400, style);
		int neither = TooltipEffects.besideCursor(0, 100, 380, 400, style);
		if (right != 122 || left != 248 || neither != 122) {
			throw new AssertionError("tooltips start at " + right + ", " + left + " and " + neither);
		}
	}

	/** The plates change the text of the tooltips, which the search of the creative inventory reads. */
	private static void checkSearch(ClientGameTestContext context) {
		context.runOnClient(client -> {
			var level = client.level;
			ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
			book.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 4);
			var trees = client.player.connection.searchTrees();
			trees.updateCreativeTooltips(level.registryAccess(), List.of(book, new ItemStack(Items.DRAGON_EGG)));
			for (String words : new String[] {"sharpness iv", "artifact"}) {
				if (trees.creativeNameSearch().search(words).size() != 1) {
					throw new AssertionError("searching for \"" + words + "\" does not find the item");
				}
			}
		});
	}
}
