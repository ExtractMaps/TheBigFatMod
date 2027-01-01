package com.extractmaps.bigfatmod.client.network;

import com.extractmaps.bigfatmod.client.ScreenParts;
import com.extractmaps.bigfatmod.crafting.DispatcherMenu;
import com.extractmaps.bigfatmod.network.NetworkState;
import com.extractmaps.bigfatmod.registry.ModBlocks;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Nine blueprints, and when the machines get them. */
public class DispatcherScreen extends PanelScreen<DispatcherMenu> {
	public DispatcherScreen(DispatcherMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 166);
	}

	private Component waits(String end) {
		return Component.translatable("gui.bigfatmod.dispatcher." + this.menu.waits().name().toLowerCase(Locale.ROOT) + end);
	}

	@Override
	public void init() {
		super.init();
		this.addSideButton(
			6, Component.empty(),
			() -> new ItemStack(switch (this.menu.waits()) {
				case FOR_ROOM -> Items.HOPPER;
				case UNTIL_DONE -> Items.CLOCK;
				case NEVER -> Items.FEATHER;
			}),
			() -> this.waits(".hint"), () -> this.press(0)
		);
		this.addSideButton(
			28, Component.empty(), () -> new ItemStack(Items.LADDER), () -> Component.translatable("gui.bigfatmod.priority", this.menu.priority()),
			() -> this.askPriority(this.menu.priority(), -1)
		);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		graphics.text(this.font, Component.translatable("gui.bigfatmod.dispatcher.list"), 8, 18, ScreenParts.TEXT_COLOR, false);
		NetworkState state = this.menu.state();
		if (state != NetworkState.ONLINE) {
			this.drawProblem(graphics, state.text(), state.hint(), 98, DispatcherMenu.SLOT_Y + 27);
			return;
		}

		ItemStack machine = this.menu.machine();
		boolean none = machine.is(ModBlocks.DISPATCHER.asItem());
		graphics.text(
			this.font, none ? Component.translatable("gui.bigfatmod.dispatcher.alone") : Component.translatable("gui.bigfatmod.dispatcher.feeds", machine.getHoverName()),
			29, DispatcherMenu.SLOT_Y + 22, none ? ScreenParts.WARNING_COLOR : ScreenParts.TEXT_COLOR, false
		);
		graphics.text(this.font, this.waits(""), 29, DispatcherMenu.SLOT_Y + 32, 0xFF2F62B8, false);
	}
}
