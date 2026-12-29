package com.vailor.wilds.application;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMember;
import com.vailor.wilds.domain.HerdMoodChanged;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Threat;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Every herd loaded in one dimension. An animal finds its herd with one map lookup, and the
 * surroundings are searched once per herd per interval, however many members ask.
 */
public final class HerdDirectory {
	/** Game ticks between two observations of the same herd. */
	public static final int INTERVAL = 10;
	static final double STRAY_DISTANCE = 40;
	static final double JOIN_DISTANCE = 20;
	/** Loners do not join a herd this large. Births can still take it higher. */
	static final int FULL = 16;
	private static final int LONER_SEARCH_EVERY = 10;
	/** Not the very first observation: herds that loaded with the loner may not have been placed yet. */
	private static final int FIRST_SEARCH = 1;

	/** What the world can tell about a herd. */
	public interface Surroundings {
		/** The given animals that are alive and loaded. */
		List<HerdMember> locate(Collection<UUID> members);

		/** Creatures the herd can currently sense. */
		List<Threat> threatsNear(List<HerdMember> herd);
	}

	private static final class Entry {
		private final Herd herd;
		private long dueAt = Long.MIN_VALUE;
		private int observations;

		private Entry(Herd herd) {
			this.herd = herd;
		}
	}

	private final Map<UUID, Entry> herds = new HashMap<>();
	private final Map<UUID, Entry> byMember = new HashMap<>();
	private final Consumer<HerdMoodChanged> onMoodChanged;

	public HerdDirectory(Consumer<HerdMoodChanged> onMoodChanged) {
		this.onMoodChanged = onMoodChanged;
	}

	/** Places an animal in the herd it was born into or saved with. */
	public Herd enter(UUID member, UUID herdId, double carriedAlarm) {
		leave(member);
		Entry entry = herds.computeIfAbsent(herdId, id -> new Entry(new Herd(id)));
		entry.herd.admit(member, carriedAlarm);
		byMember.put(member, entry);
		return entry.herd;
	}

	public void leave(UUID member) {
		Entry entry = byMember.remove(member);
		if (entry != null) {
			entry.herd.dismiss(member);
			if (entry.herd.size() == 0) {
				herds.remove(entry.herd.id());
			}
		}
	}

	public Optional<Herd> herdOf(UUID member) {
		return Optional.ofNullable(byMember.get(member)).map(entry -> entry.herd);
	}

	public int herdCount() {
		return herds.size();
	}

	/** Called by every active member every tick; does the work only when the herd is due. */
	public void attend(UUID member, long now, Surroundings surroundings) {
		Entry entry = byMember.get(member);
		if (entry == null || now < entry.dueAt) {
			return;
		}
		entry.dueAt = now + INTERVAL;
		Herd herd = entry.herd;
		Collection<UUID> expected = herd.memberIds();
		List<HerdMember> present = surroundings.locate(expected);
		List<Threat> threats = present.isEmpty() ? List.of() : surroundings.threatsNear(present);
		Optional<HerdMoodChanged> change = herd.observe(present, threats);
		Set<UUID> remaining = herd.memberIds();
		for (UUID id : expected) {
			if (!remaining.contains(id)) {
				byMember.remove(id);
			}
		}
		if (herd.size() == 0) {
			herds.remove(herd.id());
			return;
		}
		change.ifPresent(onMoodChanged);
		if (herd.size() == 1) {
			if (entry.observations++ % LONER_SEARCH_EVERY == FIRST_SEARCH) {
				findCompany(herd);
			}
		} else {
			releaseStrays(herd);
		}
	}

	/** An animal was hurt by something it can blame. */
	public void startle(UUID victim, Threat attacker) {
		Entry entry = byMember.get(victim);
		if (entry != null) {
			entry.herd.startle(victim, attacker).ifPresent(onMoodChanged);
		}
	}

	private void releaseStrays(Herd herd) {
		Spot centre = herd.centre().orElseThrow();
		for (HerdMember member : herd.members()) {
			if (herd.size() > 1 && !member.at().within(STRAY_DISTANCE, centre)) {
				enter(member.id(), UUID.randomUUID(), herd.alarmOf(member.id()));
			}
		}
	}

	private void findCompany(Herd loner) {
		HerdMember animal = loner.members().getFirst();
		Herd nearest = null;
		double best = JOIN_DISTANCE * JOIN_DISTANCE;
		for (Entry other : herds.values()) {
			if (other.herd == loner || other.herd.size() >= FULL || other.herd.centre().isEmpty()) {
				continue;
			}
			double distance = other.herd.centre().get().distanceSquaredTo(animal.at());
			if (distance <= best) {
				best = distance;
				nearest = other.herd;
			}
		}
		if (nearest != null) {
			enter(animal.id(), nearest.id(), loner.alarmOf(animal.id()));
		}
	}
}
