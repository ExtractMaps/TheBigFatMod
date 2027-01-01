package com.extractmaps.bigfatmod.qol.mixin;

import com.extractmaps.bigfatmod.qol.trinket.TrinketContainer;
import com.extractmaps.bigfatmod.qol.trinket.TrinketSlot;
import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the trinket slots after all others, so that the numbers of those stay the same. */
@Mixin(InventoryMenu.class)
abstract class InventoryMenuMixin extends AbstractContainerMenu {
	private InventoryMenuMixin(MenuType<?> type, int id) {
		super(type, id);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void bigfatmod$addSlots(Inventory inventory, boolean active, Player owner, CallbackInfo callback) {
		TrinketContainer trinkets = TrinketContainer.of(owner);
		for (TrinketSlot place : TrinketSlot.values()) {
			this.addSlot(new Trinkets.InventorySlot(trinkets, place));
		}
	}

	/** A shift click wears the item if it can. */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void bigfatmod$wear(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> callback) {
		Slot slot = this.slots.get(slotIndex);
		if (slotIndex < InventoryMenu.INV_SLOT_START || slotIndex > InventoryMenu.SHIELD_SLOT || !slot.hasItem()) {
			return;
		}
		Slot free = Trinkets.freeSlot(this, slot.getItem());
		if (free != null) {
			ItemStack before = slot.getItem().copy();
			free.setByPlayer(slot.remove(1));
			callback.setReturnValue(slot.hasItem() ? ItemStack.EMPTY : before);
		}
	}
}
