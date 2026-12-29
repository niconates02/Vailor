package com.vailor.kingdom.infrastructure.realm;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Hours;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Calls a feast, plays the music and says when it is over. */
public final class Feasting {
	private static final int BEAT = 5;
	private static final int REST = -99;
	/** A round dance of our own, in steps of half a tone around F sharp. */
	private static final int[] TUNE = {-2, 3, 5, 7, REST, 5, 3, REST, 5, 7, 10, 7, REST, 5, 7, REST, 10, 12, 10, 7, REST, 5, 3, REST, 5, 3, 0, 3, REST, -2, REST, REST};
	private static final int[] BASS = {-9, -9, -5, -5, -7, -7, -9, -2};

	private Feasting() {
	}

	/** @return why not, or nothing when everyone is on their way */
	public static Optional<Component> call(ServerLevel level, Town town) {
		int meals = town.realm().buildings().stream().mapToInt(Building::meals).sum();
		Optional<Feasts.Refusal> refusal = Feasts.refusal(town.realm(), meals, Hours.ofDayTime(level.getOverworldClockTime()), town.now());
		if (refusal.isPresent()) {
			return Optional.of(Texts.text("feast.refused." + refusal.get().key()));
		}
		town.realm().feasts().call(town.now());
		town.changed();
		level.playSound(null, town.hearth(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.5F, 1.4F);
		town.bodies().forEach(Settler::reconsider);
		town.tell(Texts.text("feast.called"));
		return Optional.empty();
	}

	static void tick(ServerLevel level, Town town, long now) {
		Feasts feasts = town.realm().feasts();
		if (!feasts.isOn()) {
			return;
		}
		Feasts.Stage stage = feasts.stage(now);
		if (stage == null) {
			end(town);
		} else if (stage == Feasts.Stage.DANCE) {
			play(level, town.hearth(), feasts.into(now));
		}
	}

	private static void play(ServerLevel level, BlockPos hearth, int into) {
		if (into % BEAT != 0) {
			return;
		}
		int beat = into / BEAT, note = TUNE[beat % TUNE.length];
		if (note != REST) {
			level.playSound(null, hearth, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 0.9F, pitch(note));
			level.sendParticles(ParticleTypes.NOTE, hearth.getX() + 0.5, hearth.getY() + 1.6, hearth.getZ() + 0.5, 1, 0.6, 0.2, 0.6, 1);
		}
		if (beat % 4 == 0) {
			level.playSound(null, hearth, SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.RECORDS, 0.8F, pitch(BASS[beat / 4 % BASS.length]));
		}
		if (beat % 2 == 0) {
			level.playSound(null, hearth, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.RECORDS, 0.3F, 1);
		}
	}

	private static float pitch(int halfTones) {
		return (float) Math.pow(2, halfTones / 12.0);
	}

	private static void end(Town town) {
		Set<UUID> guests = town.realm().feasts().end();
		guests.forEach(guest -> town.realm().subject(guest).ifPresent(who ->
				who.memories().add(Memory.Kind.FEASTED, null, town.realm().name(), town.now(), 1)));
		town.tell(guests.isEmpty() ? Texts.text("feast.nobody") : Texts.text("feast.over", guests.size()));
		town.changed();
	}
}
