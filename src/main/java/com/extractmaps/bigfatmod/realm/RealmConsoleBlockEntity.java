package com.extractmaps.bigfatmod.realm;

import com.extractmaps.bigfatmod.far.FarKind;
import com.extractmaps.bigfatmod.far.FarMachineBlockEntity;
import com.extractmaps.bigfatmod.far.RealmExpansionItem;
import com.extractmaps.bigfatmod.progression.Steps;
import com.extractmaps.bigfatmod.registry.ModBlockEntities;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Everything about a pocket realm that can be changed. Only its owner can change it. */
public class RealmConsoleBlockEntity extends FarMachineBlockEntity {
	public static final int BUTTON_EXPAND = 0;
	public static final int BUTTON_HOME = 1;
	public static final int BUTTON_COLOR = 10;
	public static final int BUTTON_LIGHT = 20;
	public static final int BUTTON_REMOVE_GUEST = 100;
	private static final int MAX_GUESTS = 16;

	public RealmConsoleBlockEntity(BlockPos pos, BlockState state) {
		super(FarKind.REALM, ModBlockEntities.REALM_CONSOLE, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
	}

	private @Nullable Realm realm() {
		return this.level instanceof ServerLevel serverLevel && serverLevel.dimension() == Realms.DIMENSION ? Realms.of(serverLevel.getServer()).at(this.worldPosition) : null;
	}

	@Override
	public void press(ServerPlayer player, int button) {
		ServerLevel level = (ServerLevel)this.level;
		Realms realms = Realms.of(level.getServer());
		Realm realm = this.realm();
		if (button == BUTTON_HOME) {
			player.closeContainer();
			realms.leave(player);
			return;
		} else if (realm == null) {
			return;
		} else if (!realm.owner.equals(player.getUUID())) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.realm.not_yours", realm.name));
			return;
		}
		int oldSize = realm.size;
		if (button == BUTTON_EXPAND) {
			if (realm.nextSize() == 0 || RealmExpansionItem.sizeOf(this.slots.getItem(0)) != realm.nextSize()) {
				return;
			}
			this.slots.removeItem(0, 1);
			realm.size = realm.nextSize();
			level.playSound(null, this.worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.5F, 1.5F);
			if (realm.size >= 33) {
				Steps.finish(player, "far_end/bigger_realm");
			}
		} else if (button >= BUTTON_COLOR && button < BUTTON_COLOR + RealmWallBlock.COLORS) {
			realm.color = button - BUTTON_COLOR;
		} else if (button >= BUTTON_LIGHT && button < BUTTON_LIGHT + RealmWallBlock.LIGHTS.length) {
			realm.light = button - BUTTON_LIGHT;
		} else if (button >= BUTTON_REMOVE_GUEST && button - BUTTON_REMOVE_GUEST < realm.guests.size()) {
			realm.guests.remove(button - BUTTON_REMOVE_GUEST);
			realms.setDirty();
			return;
		} else {
			return;
		}
		realms.setDirty();
		Realms.build(level, realm, oldSize);
	}

	/** Invites a player by name. */
	@Override
	public void write(ServerPlayer player, String text) {
		Realm realm = this.realm();
		ServerPlayer guest = text.isEmpty() ? null : player.level().getServer().getPlayerList().getPlayerByName(text);
		if (realm == null || !realm.owner.equals(player.getUUID())) {
			return;
		} else if (guest == null) {
			player.sendOverlayMessage(Component.translatable("message.bigfatmod.realm.nobody", text));
		} else if (!realm.mayEnter(guest.getUUID()) && realm.guests.size() < MAX_GUESTS) {
			realm.guests.add(new Realm.Guest(guest.getUUID(), guest.getGameProfile().name()));
			Realms.of(player.level().getServer()).setDirty();
			guest.sendSystemMessage(Component.translatable("message.bigfatmod.realm.invited", player.getDisplayName()));
			Steps.finish(player, "far_end/realm_guest");
		}
	}

	/** The owner, and after that the guests. */
	@Override
	public List<Component> lines() {
		Realm realm = this.realm();
		return realm == null ? List.of() : java.util.stream.Stream.concat(java.util.stream.Stream.of(realm.name), realm.guests.stream().map(Realm.Guest::name)).<Component>map(Component::literal).toList();
	}

	@Override
	public List<LongSupplier> numbers() {
		return List.of(
			() -> this.realm() instanceof Realm realm ? realm.size : 0,
			() -> this.realm() instanceof Realm realm ? realm.nextSize() : 0,
			() -> this.realm() instanceof Realm realm ? realm.color : 0,
			() -> this.realm() instanceof Realm realm ? realm.light : 0,
			() -> this.realm() instanceof Realm realm && realm.nextSize() > 0 && RealmExpansionItem.sizeOf(this.slots.getItem(0)) == realm.nextSize() ? 1 : 0,
			() -> 0,
			() -> 0,
			() -> 0
		);
	}

	@Override
	public Component status() {
		Realm realm = this.realm();
		return realm == null ? Component.empty() : Component.translatable("gui.bigfatmod.realm.of", realm.name);
	}
}
