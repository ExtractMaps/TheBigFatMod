package com.extractmaps.bigfatmod.qol.villager;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.world.WorldRules;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import org.jspecify.annotations.Nullable;

/**
 * Gives every villager and wandering trader a name of their own. It is not the name of a name tag, because mobs with one of those never disappear and
 * the game treats them differently in other ways too.
 */
public final class VillagerNames {
	private static final AttachmentType<String> NAME = AttachmentRegistry.create(
		QualityOfLife.id("villager_name"), builder -> builder.persistent(Codec.STRING).syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all())
	);
	private static final String[] NAMES = {
		"Ada", "Alba", "Aldo", "Alma", "Amos", "Anka", "Anso", "Arlo", "Asta", "Bela", "Benno", "Berta", "Bodo", "Bram", "Brana", "Cato", "Cleo",
		"Corin", "Dalia", "Dara", "Dorin", "Dova", "Edda", "Egon", "Elio", "Elka", "Emil", "Enna", "Ephra", "Esme", "Fanni", "Fenna", "Fero",
		"Fiona", "Flint", "Frida", "Gerda", "Gilda", "Gorm", "Greta", "Gus", "Hanne", "Hedda", "Hilda", "Hugo", "Ida", "Ignaz", "Ilka", "Ilse",
		"Imre", "Ines", "Ivo", "Jana", "Jasper", "Jette", "Joris", "Juna", "Kai", "Karla", "Kasimir", "Kira", "Klara", "Knut", "Lars", "Lena",
		"Leta", "Levin", "Linus", "Lotte", "Lucan", "Ludo", "Mabel", "Magda", "Maia", "Malin", "Mara", "Marek", "Marta", "Mato", "Mila", "Milo",
		"Mira", "Nadia", "Nela", "Nestor", "Niko", "Nils", "Nora", "Odo", "Olga", "Oskar", "Otis", "Otto", "Pavo", "Pella", "Perrin", "Petra",
		"Pia", "Pim", "Quill", "Ragna", "Ralf", "Remo", "Rika", "Roan", "Romy", "Rosa", "Rufus", "Runa", "Saga", "Selma", "Silas", "Sina",
		"Solveig", "Stellan", "Suri", "Tamsin", "Tarik", "Tessa", "Theo", "Tilda", "Timo", "Toma", "Tove", "Ugo", "Ula", "Uma", "Ursa", "Valda",
		"Vera", "Vigo", "Viola", "Wanda", "Wendel", "Wilma", "Wim", "Yara", "Yorick", "Ysolde", "Zeno", "Zita"
	};

	private VillagerNames() {
	}

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractVillager && !entity.hasAttached(NAME) && WorldRules.isOn(level, WorldRules.VILLAGER_NAMES)) {
				entity.setAttached(NAME, NAMES[level.getRandom().nextInt(NAMES.length)]);
			}
		});
		// A villager who turns into a zombie keeps the name, and still has it after the cure.
		ServerLivingEntityEvents.MOB_CONVERSION.register((before, after, params) -> {
			String name = before.getAttached(NAME);
			if (name != null) {
				after.setAttached(NAME, name);
			}
		});
	}

	/** Null if it has none, or if somebody gave it another one with a name tag. */
	@Nullable
	public static String of(Entity entity) {
		return entity.hasCustomName() ? null : entity.getAttached(NAME);
	}

	/** The title of the trading screen: the name and the job. */
	public static Component title(Entity villager, Component title) {
		String name = of(villager);
		return name == null ? title : Component.literal(name + ", ").append(title);
	}
}
