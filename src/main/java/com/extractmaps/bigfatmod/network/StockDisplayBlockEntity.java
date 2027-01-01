package com.extractmaps.bigfatmod.network;

import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import com.extractmaps.bigfatmod.storage.Stock;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Shows how much of one item is in the network. */
public class StockDisplayBlockEntity extends NetworkDevice {
	private ItemVariant item = ItemVariant.blank();
	private long amount;

	public StockDisplayBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.STOCK_DISPLAY, pos, state);
	}

	public ItemVariant item() {
		return this.item;
	}

	public long amount() {
		return this.amount;
	}

	@Override
	public int powerUse() {
		return 1;
	}

	/** An empty display takes any item, and one that shows something only while the player sneaks. */
	boolean wants(Player player) {
		return this.item.isBlank() || player.isShiftKeyDown();
	}

	void show(ItemStack stack) {
		this.item = ItemVariant.of(stack);
		this.count();
		this.send();
	}

	private void count() {
		Stock stock = this.stock();
		this.amount = stock == null || this.item.isBlank() ? 0 : stock.amount(this.item);
	}

	private void send() {
		this.setChanged();
		this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	protected void slowTick(ServerLevel level) {
		long before = this.amount;
		this.count();
		if (before != this.amount) {
			this.send();
		}
	}

	/** One item, or a stack for a player who sneaks. */
	void take(Player player) {
		Stock stock = this.stock();
		if (stock == null) {
			player.sendOverlayMessage(this.status());
		} else if (this.item.isBlank()) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.stock_display.empty"));
		} else {
			try (Transaction transaction = Transaction.openOuter()) {
				int taken = (int)stock.extract(this.item, player.isShiftKeyDown() ? this.item.toStack().getMaxStackSize() : 1, transaction);
				transaction.commit();
				if (taken > 0) {
					player.getInventory().placeItemBackInInventory(this.item.toStack(taken), Prediction.SERVER_ONLY);
				}
			}

			this.slowTick((ServerLevel)this.level);
		}
	}

	/** Stores what the player holds, if it is the item on the display. */
	void add(Player player) {
		ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
		Stock stock = this.stock();
		if (stock != null && !this.item.isBlank() && this.item.matches(held)) {
			try (Transaction transaction = Transaction.openOuter()) {
				held.shrink((int)stock.insert(this.item, held.getCount(), transaction));
				transaction.commit();
			}

			this.slowTick((ServerLevel)this.level);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.item = input.read("item", ItemVariant.CODEC).orElse(ItemVariant.blank());
		this.amount = input.getLongOr("amount", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!this.item.isBlank()) {
			output.store("item", ItemVariant.CODEC, this.item);
		}

		output.putLong("amount", this.amount);
	}
}
