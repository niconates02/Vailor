package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Who has fallen out with whom. There are never many at a time, and nobody has two on their hands. */
public final class Quarrels {
	/** Another one is possible for every so many people. */
	private static final int PEOPLE_PER_QUARREL = 7;
	private static final long DAY = 24000;
	/** Something that nobody spoke up about by then is let go. */
	private static final long RANKLES_FOR = DAY;
	/** Two who have made up do not fall out again for this long. */
	private static final long PEACE_LASTS = 3 * DAY;

	/** Something one holds against another and has not said yet. */
	private record Grievance(UUID against, Deed over, String about, long since) {
	}

	private final List<Quarrel> open = new ArrayList<>();
	/** Not saved. A grudge that small does not outlast a night away. */
	private final Map<UUID, Grievance> grievances = new HashMap<>();

	public Quarrels() {
	}

	public Quarrels(Collection<Quarrel> saved) {
		open.addAll(saved);
	}

	public List<Quarrel> open() {
		return List.copyOf(open);
	}

	public Optional<Quarrel> of(UUID who) {
		return open.stream().filter(quarrel -> quarrel.has(who)).findFirst();
	}

	public Optional<Quarrel> between(UUID one, UUID other) {
		return open.stream().filter(quarrel -> quarrel.isBetween(one, other)).findFirst();
	}

	/** Someone did something another minds. The worst of it is what they will bring up. */
	public void resent(UUID who, UUID against, Deed over, String about, long now) {
		Grievance known = grievances.get(who);
		if (!who.equals(against) && (known == null || now - known.since > RANKLES_FOR || over.warmer() < known.over.warmer())) {
			grievances.put(who, new Grievance(against, over, about, now));
		}
	}

	/** They fall out here and now, unless one of them has a quarrel already. For trying things out. */
	public Optional<Quarrel> provoke(UUID one, UUID other, Deed over, String about, long now) {
		if (of(one).isPresent() || of(other).isPresent()) {
			return Optional.empty();
		}
		var quarrel = new Quarrel(one, other, over, about, now, 0, false);
		open.add(quarrel);
		return Optional.of(quarrel);
	}

	/** Whatever it was, they have made up for it. */
	public void forgiven(UUID who, UUID other) {
		Grievance known = grievances.get(who);
		if (known != null && known.against.equals(other)) {
			grievances.remove(who);
		}
	}

	/**
	 * Two people begin to talk. If one of them has something to say to the other, it may come to a quarrel.
	 *
	 * @param luck 0 to 1. Friends and good-natured people swallow more.
	 */
	public Optional<Quarrel> speakUp(Subject one, Subject other, Temper temper, int population, long now, double luck) {
		Grievance known = grievances.get(one.id());
		if (known == null || !known.against.equals(other.id())) {
			return Optional.empty();
		}
		grievances.remove(one.id());
		boolean madeUpLately = one.memories().strongest(Memory.Kind.MADE_UP, other.id()).filter(memory -> now - memory.at() < PEACE_LASTS).isPresent();
		boolean enough = open.size() >= 1 + population / PEOPLE_PER_QUARREL || of(one.id()).isPresent() || of(other.id()).isPresent();
		Bond bond = one.bonds().with(other.id());
		double touchy = 0.9 * Math.sqrt(Math.clamp(temper.grudge(), 0.3, 2)) / temper.warmth() - Math.max(0, bond.warmth()) * 0.6;
		if (now - known.since > RANKLES_FOR || madeUpLately || enough || luck >= touchy) {
			return Optional.empty();
		}
		var quarrel = new Quarrel(one.id(), other.id(), known.over, known.about, now, 0, false);
		open.add(quarrel);
		return Optional.of(quarrel);
	}

	/** @return whether that was the second side of it, and both will come round now */
	public boolean heardFrom(UUID who) {
		Quarrel quarrel = of(who).orElse(null);
		if (quarrel == null || quarrel.isHeard()) {
			return false;
		}
		Quarrel now = quarrel.heardFrom(who);
		open.set(open.indexOf(quarrel), now);
		return now.isHeard();
	}

	/** A friend has put in a word. */
	public void talkedRound(UUID who) {
		of(who).ifPresent(quarrel -> open.set(open.indexOf(quarrel), quarrel.talkedRound()));
	}

	public void end(Quarrel quarrel) {
		open.removeIf(known -> known.isBetween(quarrel.one(), quarrel.other()));
		forgiven(quarrel.one(), quarrel.other());
		forgiven(quarrel.other(), quarrel.one());
	}

	/** They are gone. Nobody is cross with the dead for long. */
	void forget(UUID who) {
		open.removeIf(quarrel -> quarrel.has(who));
		grievances.remove(who);
		grievances.values().removeIf(grievance -> grievance.against.equals(who));
	}
}
