package com.extractmaps.bigfatmod.qol.grave;

import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The items of a player who died, each with the slot it was in. */
public class GraveBlockEntity extends BlockEntity {
	/** The numbers of the trinket slots start here, after all slots of the inventory. */
	private static final int TRINKETS = 100;

	private final List<ItemStackWithSlot> items = new ArrayList<>();
	@Nullable
	private UUID owner;
	private String ownerName = "";

	public GraveBlockEntity(BlockPos pos, BlockState state) {
		super(QolBlocks.GRAVE_ENTITY, pos, state);
	}

	/** Takes everything out of the inventory and the trinket slots. */
	static List<ItemStackWithSlot> takeAll(ServerPlayer player) {
		List<ItemStackWithSlot> items = new ArrayList<>();
		takeAll(player.getInventory(), 0, items);
		takeAll(TrinketContainer.of(player), TRINKETS, items);
		return items;
	}

	private static void takeAll(Container container, int first, List<ItemStackWithSlot> items) {
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.removeItemNoUpdate(i);
			if (!stack.isEmpty()) {
				items.add(new ItemStackWithSlot(first + i, stack));
			}
		}
		container.setChanged();
	}

	void fill(ServerPlayer player, List<ItemStackWithSlot> items) {
		this.owner = player.getUUID();
		this.ownerName = player.getPlainTextName();
		this.items.addAll(items);
		this.setChanged();
	}

	boolean belongsTo(ServerPlayer player) {
		return player.getUUID().equals(this.owner);
	}

	void open(ServerPlayer player) {
		if (this.owner != null && !this.owner.equals(player.getUUID()) && !player.hasInfiniteMaterials()) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.grave_of", this.ownerName));
			return;
		}
		List<ItemStackWithSlot> all = List.copyOf(this.items);
		this.items.clear();
		this.level.removeBlock(this.worldPosition, false);

		// First everything that goes back where it was, and then the rest wherever there is room.
		List<ItemStack> rest = new ArrayList<>();
		for (ItemStackWithSlot item : all) {
			if (!putBack(player, item)) {
				rest.add(item.stack());
			}
		}
		for (ItemStack stack : rest) {
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
		this.level.playSound(null, this.worldPosition, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 1, 0.8F);
	}

	private static boolean putBack(ServerPlayer player, ItemStackWithSlot item) {
		boolean trinket = item.slot() >= TRINKETS;
		Container container = trinket ? TrinketContainer.of(player) : player.getInventory();
		int slot = trinket ? item.slot() - TRINKETS : item.slot();
		if (slot >= container.getContainerSize() || !container.getItem(slot).isEmpty() || trinket && !TrinketSlot.values()[slot].fits(item.stack())) {
			return false;
		}
		container.setItem(slot, item.stack());
		return true;
	}

	/** For the look-at panel. */
	@Nullable
	public Component status() {
		return this.owner == null ? null : Component.translatable("status.bigfatmod.grave", this.ownerName, this.items.size());
	}

	/** If it is removed in any other way, such as in creative mode, the items fall out. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level != null) {
			for (ItemStackWithSlot item : this.items) {
				Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), item.stack());
			}
			this.items.clear();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("owner", UUIDUtil.CODEC, this.owner);
		output.putString("owner_name", this.ownerName);
		var list = output.list("items", ItemStackWithSlot.CODEC);
		this.items.forEach(list::add);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		this.ownerName = input.getStringOr("owner_name", "");
		this.items.clear();
		input.listOrEmpty("items", ItemStackWithSlot.CODEC).forEach(this.items::add);
	}
}
