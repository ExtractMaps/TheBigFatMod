package com.extractmaps.bigfatmod.far;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.registry.ModComponents;
import com.extractmaps.bigfatmod.terminal.WirelessTerminalItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Lets wireless terminals around it into its network. */
public class BeaconBlockEntity extends FarBlockEntity {
	private static final int RANGE = 16;
	public static final int RANGE_PER_BOOSTER = 8;
	private static final int POWER_USE = 5;

	public BeaconBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.BEACON, ModBlockEntities.WIRELESS_BEACON, pos, state);
	}

	public int range() {
		return RANGE + this.slots.getItem(0).getCount() * RANGE_PER_BOOSTER;
	}

	public boolean reaches(Player player) {
		return player.level() == this.level && player.position().closerThan(net.minecraft.world.phys.Vec3.atCenterOf(this.worldPosition), this.range());
	}

	@Override
	public int powerUse() {
		return POWER_USE + this.slots.getItem(0).getCount();
	}

	public void link(ItemStack terminal, Player player) {
		terminal.set(ModComponents.PLACE, GlobalPos.of(this.level.dimension(), this.worldPosition));
		player.sendOverlayMessage(Component.translatable("message.bigfatmod.wireless.linked"));
	}

	/** The terminals of this beacon that players have with them. */
	@Override
	public List<Component> lines() {
		List<Component> lines = new ArrayList<>();
		if (this.level instanceof ServerLevel serverLevel) {
			GlobalPos here = GlobalPos.of(serverLevel.dimension(), this.worldPosition);
			for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
				for (ItemStack stack : player.getInventory()) {
					if (stack.getItem() instanceof WirelessTerminalItem && here.equals(stack.get(ModComponents.PLACE))) {
						lines.add(Component.translatable("gui.bigfatmod.beacon." + (this.reaches(player) ? "near" : "far"), player.getDisplayName()));
						break;
					}
				}
			}
		}
		return lines;
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(() -> this.networkState().ordinal(), this::range, () -> this.slots.getItem(0).getCount(), () -> 0, () -> 0, () -> 0);
	}

	@Override
	public Component status() {
		return this.isOnline() ? Component.translatable("gui.bigfatmod.beacon.range", this.range()) : super.status();
	}
}
