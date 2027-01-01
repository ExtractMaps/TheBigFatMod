package com.extractmaps.bigfatmod.world.client;

import com.extractmaps.bigfatmod.world.BigFatWorld;
import com.extractmaps.bigfatmod.world.gen.OverworldLayout;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;

/**
 * The sounds of the regions. The game can give a biome a sound too, but would play it far below the ground and sing birdsong at
 * night, so this listens for open sky and the time of day. The player sets how loud it is with "Ambient/Environment".
 */
public final class Ambience {
	private enum Air {
		BREEZE, LEAVES, COLD_WIND, DRY_WIND, JUNGLE, SURF, ALIEN;

		private final SoundEvent sound = event(name().toLowerCase(java.util.Locale.ROOT));
	}

	private enum Call {
		SONGBIRD(0.35F, 9.0F), CRICKET(0.16F, 5.0F), GULL(0.22F, 14.0F), FROG(0.25F, 9.0F), OWL(0.3F, 40.0F), CHIME(0.22F, 20.0F);

		private final SoundEvent sound = event(name().toLowerCase(java.util.Locale.ROOT));
		private final float volume;
		private final int ticksBetween;

		Call(float volume, float secondsBetween) {
			this.volume = volume;
			this.ticksBetween = Math.round(secondsBetween * 20.0F);
		}
	}

	private record Place(Air air, List<Call> day, List<Call> night) {
	}

	private static final Place FIELDS = new Place(Air.BREEZE, List.of(Call.SONGBIRD), List.of(Call.CRICKET));
	private static final Place WOODS = new Place(Air.LEAVES, List.of(Call.SONGBIRD), List.of(Call.CRICKET, Call.OWL));
	private static final Place WETLAND = new Place(Air.BREEZE, List.of(Call.SONGBIRD, Call.FROG), List.of(Call.CRICKET, Call.FROG));
	private static final Place HIGHLAND = new Place(Air.COLD_WIND, List.of(), List.of());
	private static final Place COAST = new Place(Air.SURF, List.of(Call.GULL), List.of());
	private static final Place DRY = new Place(Air.DRY_WIND, List.of(), List.of(Call.CRICKET));
	private static final Place JUNGLE = new Place(Air.JUNGLE, List.of(Call.SONGBIRD, Call.FROG), List.of(Call.CRICKET, Call.FROG));
	private static final Place ALIEN = new Place(Air.ALIEN, List.of(Call.CHIME), List.of(Call.CHIME));
	private static final Map<ResourceKey<Biome>, Place> PLACES = new HashMap<>();

	static {
		put(FIELDS, OverworldLayout.HEARTHLANDS);
		put(WOODS, OverworldLayout.AMBERWOOD);
		put(HIGHLAND, OverworldLayout.HIGHCROWN);
		put(HIGHLAND, OverworldLayout.NORTHREACH);
		put(COAST, OverworldLayout.COASTS);
		put(DRY, OverworldLayout.EMBERLANDS);
		put(DRY, OverworldLayout.SUNSPAN);
		put(JUNGLE, OverworldLayout.GREENDEEP);
		put(ALIEN, OverworldLayout.SKYFALL);
		put(WOODS, List.of(OverworldLayout.BLUEBELL_WOOD, OverworldLayout.GLOWCAP_HOLLOW, OverworldLayout.FROSTFERN_GLADE));
		put(WETLAND, List.of(OverworldLayout.WILLOWMERE, OverworldLayout.CRANBERRY_BOG, OverworldLayout.LOTUS_DELTA, OverworldLayout.WISTERIA_COURT));
		put(HIGHLAND, List.of(OverworldLayout.DRIFTING_ISLES));
		put(ALIEN, List.of(OverworldLayout.STARFALL_CRATER));
	}

	private static final Map<Air, Loop> PLAYING = new EnumMap<>(Air.class);

	private Ambience() {
	}

	private static void put(Place place, List<ResourceKey<Biome>> biomes) {
		biomes.forEach(biome -> PLACES.put(biome, place));
	}

	private static SoundEvent event(String name) {
		return SoundEvent.createVariableRangeEvent(BigFatWorld.id("ambient." + name));
	}

	static void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			PLAYING.clear();
			return;
		}
		if (client.isPaused()) {
			return;
		}

		Level level = client.level;
		BlockPos ear = BlockPos.containing(client.player.getEyePosition());
		Place place = level.dimension() == Level.OVERWORLD && !client.player.isUnderWater() ? place(level.getBiome(ear)) : null;
		float open = level.getBrightness(LightLayer.SKY, ear) / 15.0F;
		float loud = open * open;
		PLAYING.values().removeIf(Loop::isStopped);
		for (Loop loop : PLAYING.values()) {
			loop.wanted = place != null && place.air == loop.air ? loud : 0.0F;
		}
		if (place == null || loud < 0.05F) {
			return;
		}

		if (!PLAYING.containsKey(place.air)) {
			Loop loop = new Loop(place.air);
			loop.wanted = loud;
			PLAYING.put(place.air, loop);
			client.getSoundManager().play(loop);
		}
		if (level.isRaining()) {
			return;
		}
		RandomSource random = level.getRandom();
		for (Call call : level.isBrightOutside() ? place.day : place.night) {
			if (random.nextInt(call.ticksBetween) == 0) {
				float angle = random.nextFloat() * Mth.TWO_PI;
				float away = 6.0F + random.nextFloat() * 8.0F;
				client.getSoundManager().play(new SimpleSoundInstance(
					call.sound, SoundSource.AMBIENT, call.volume * loud, 0.9F + random.nextFloat() * 0.2F, SoundInstance.createUnseededRandom(),
					client.player.getX() + Mth.cos(angle) * away, client.player.getEyeY() + 3.0, client.player.getZ() + Mth.sin(angle) * away
				));
			}
		}
	}

	private static Place place(Holder<Biome> biome) {
		Place ours = biome.unwrapKey().map(PLACES::get).orElse(null);
		if (ours != null) {
			return ours;
		}
		// The land of the game itself sounds like the region around it.
		return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) ? COAST : biome.is(BiomeTags.IS_JUNGLE) ? JUNGLE
			: biome.is(BiomeTags.IS_MOUNTAIN) ? HIGHLAND : biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) ? WOODS : null;
	}

	/** Wind that fades in and out while the player walks. */
	private static final class Loop extends AbstractTickableSoundInstance {
		private final Air air;
		private float wanted;

		private Loop(Air air) {
			super(air.sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
			this.air = air;
			this.looping = true;
			this.delay = 0;
			this.volume = 0.01F;
			this.relative = true;
			this.attenuation = Attenuation.NONE;
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			volume = Mth.approach(volume, wanted * 0.7F, 0.01F);
			if (volume <= 0.0F) {
				stop();
			}
		}
	}
}
