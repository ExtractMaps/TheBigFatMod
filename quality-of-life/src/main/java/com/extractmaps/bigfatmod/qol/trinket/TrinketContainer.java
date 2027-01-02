package com.extractmaps.bigfatmod.qol.trinket;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What a player wears in the extra slots. */
public class TrinketContainer extends SimpleContainer {
	private static final String KEY = "bigfatmod:trinkets";
	private final ItemStack[] active = new ItemStack[TrinketSlot.values().length];

	public TrinketContainer() {
		super(TrinketSlot.values().length);
		java.util.Arrays.fill(this.active, ItemStack.EMPTY);
	}

	public static TrinketContainer of(Player player) {
		return ((TrinketHolder)player).bigfatmod$trinkets();
	}

	public ItemStack get(TrinketSlot slot) {
		return this.getItem(slot.ordinal());
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** Puts on what is new and takes off what is gone. Called every tick, because commands and other mods can change the slots too. */
	public void update(ServerPlayer player) {
		for (TrinketSlot slot : TrinketSlot.values()) {
			ItemStack now = this.get(slot);
			ItemStack before = this.active[slot.ordinal()];
			if (now.getItem() == before.getItem()) {
				continue;
			}
			this.active[slot.ordinal()] = now.isEmpty() ? ItemStack.EMPTY : new ItemStack(now.getItem());
			if (before.getItem() instanceof TrinketItem trinket) {
				AttributeInstance attribute = player.getAttribute(trinket.attribute());
				if (attribute != null) {
					attribute.removeModifier(id(slot));
				}
			}
			if (now.getItem() instanceof TrinketItem trinket) {
				AttributeInstance attribute = player.getAttribute(trinket.attribute());
				if (attribute != null) {
					attribute.addOrUpdateTransientModifier(new AttributeModifier(id(slot), trinket.amount(), trinket.operation()));
				}
			}
			if (slot == TrinketSlot.BACK) {
				// Everyone who sees the player has to know this, but not what is inside.
				player.setAttached(Trinkets.WORN_BACKPACK, this.active[slot.ordinal()]);
			}
			if (player.getHealth() > player.getMaxHealth()) {
				player.setHealth(player.getMaxHealth());
			}
		}
	}

	private static net.minecraft.resources.Identifier id(TrinketSlot slot) {
		return QualityOfLife.id("trinket/" + slot.name().toLowerCase(java.util.Locale.ROOT));
	}

	public void save(ValueOutput output) {
		var list = output.list(KEY, ItemStackWithSlot.CODEC);
		for (int i = 0; i < this.getContainerSize(); i++) {
			if (!this.getItem(i).isEmpty()) {
				list.add(new ItemStackWithSlot(i, this.getItem(i)));
			}
		}
	}

	public void load(ValueInput input) {
		this.clearContent();
		for (ItemStackWithSlot item : input.listOrEmpty(KEY, ItemStackWithSlot.CODEC)) {
			if (item.isValidInContainer(this.getContainerSize())) {
				this.setItem(item.slot(), item.stack());
			}
		}
	}
}
