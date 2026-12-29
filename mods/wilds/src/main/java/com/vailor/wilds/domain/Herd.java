package com.vailor.wilds.domain;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Animals that share their alarm. Each member senses threats for itself, alarm passes between
 * members, and the average is the herd's alertness. Temperament turns that into one mood.
 *
 * <p>Time passes in observations, two per second in the game.
 */
public final class Herd {
	/** Most a member's alarm can rise in one observation. */
	static final double RISE = 0.25;
	/** How much alarm fades in one observation. */
	static final double FADE = 0.03;
	/** Share of the most alarmed member's alarm that reaches the others. */
	static final double CARRY = 0.9;
	/** Part of the way to that level the others move in one observation. */
	static final double SPREAD = 0.5;
	/** How far alertness must drop below a threshold before the herd steps back down. */
	static final double RELUCTANCE = 0.12;
	/** Observations for which a herd remembers who hurt it. */
	static final int GRUDGE = 60;
	private static final double DEFENCE_STARTS_WITHIN = 10;
	private static final double DEFENCE_ENDS_BEYOND = 14;

	private final UUID id;
	private final Map<UUID, Double> alarm = new LinkedHashMap<>();
	private final Map<UUID, Integer> grudges = new HashMap<>();
	private List<HerdMember> members = List.of();
	private HerdMood mood = HerdMood.GRAZING;
	private double alertness;
	private Threat threat;
	private boolean threatInSight;

	public Herd(UUID id) {
		this.id = id;
	}

	/** Adds an animal with the alarm it already carries. */
	public void admit(UUID member, double carriedAlarm) {
		alarm.put(member, Double.isNaN(carriedAlarm) ? 0 : Math.clamp(carriedAlarm, 0.0, 1.0));
		alertness = averageAlarm();
	}

	public void dismiss(UUID member) {
		alarm.remove(member);
		members = members.stream().filter(m -> !m.id().equals(member)).toList();
		alertness = averageAlarm();
	}

	/**
	 * Takes in the current state of the herd and what its members can sense.
	 * Members missing from {@code present} are gone.
	 */
	public Optional<HerdMoodChanged> observe(Collection<HerdMember> present, Collection<Threat> threats) {
		members = List.copyOf(present);
		Set<UUID> ids = new HashSet<>();
		members.forEach(m -> ids.add(m.id()));
		alarm.keySet().retainAll(ids);
		if (members.isEmpty()) {
			alertness = 0;
			return Optional.empty();
		}

		List<Threat> sensed = threats.stream()
				.map(t -> t.kind().canBeFought() && grudges.containsKey(t.source()) ? t.asAttacker() : t).toList();
		grudges.replaceAll((source, left) -> left - 1);
		grudges.values().removeIf(left -> left <= 0);

		threatInSight = false;
		double worst = 0;
		for (HerdMember member : members) {
			double pressure = 0;
			for (Threat t : sensed) {
				double p = t.pressureOn(member.at());
				pressure = Math.max(pressure, p);
				if (p > worst) {
					worst = p;
					threat = t;
					threatInSight = true;
				}
			}
			double before = alarm.getOrDefault(member.id(), 0.0);
			alarm.put(member.id(), pressure > before
					? Math.min(pressure, before + RISE)
					: Math.max(pressure, before - FADE));
		}
		spread();
		alertness = averageAlarm();
		return settle();
	}

	/** A member was hurt. Its cry reaches everyone at once. */
	public Optional<HerdMoodChanged> startle(UUID victim, Threat attacker) {
		if (!alarm.containsKey(victim)) {
			return Optional.empty();
		}
		alarm.replaceAll((member, level) -> member.equals(victim) ? 1.0 : Math.max(level, CARRY));
		if (attacker.kind().canBeFought()) {
			grudges.put(attacker.source(), GRUDGE);
		}
		threat = attacker;
		threatInSight = true;
		alertness = averageAlarm();
		return settle();
	}

	private void spread() {
		double carried = CARRY * alarm.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
		alarm.replaceAll((member, level) -> level < carried ? level + (carried - level) * SPREAD : level);
	}

	private double averageAlarm() {
		return alarm.values().stream().mapToDouble(Double::doubleValue).average().orElse(0);
	}

	private Optional<HerdMoodChanged> settle() {
		HerdMood next = decide();
		if (next == mood) {
			return Optional.empty();
		}
		HerdMoodChanged change = new HerdMoodChanged(
				id, mood, next, alertness, alarm.size(), centre().orElseGet(() -> threat.at()), Optional.ofNullable(threat));
		mood = next;
		if (mood == HerdMood.GRAZING) {
			threat = null;
		}
		return Optional.of(change);
	}

	private HerdMood decide() {
		Temperament temperament = Temperament.of(members);
		double watchesAt = temperament.watchesAt() - (mood.isSilent() ? RELUCTANCE : 0);
		double reactsAt = temperament.reactsAt() - (mood.isReacting() ? RELUCTANCE : 0);
		if (threat != null && alertness >= reactsAt) {
			return standsItsGround(temperament) ? HerdMood.DEFENDING : HerdMood.FLEEING;
		}
		return threat != null && alertness >= watchesAt ? HerdMood.WATCHING : HerdMood.GRAZING;
	}

	private boolean standsItsGround(Temperament temperament) {
		if (!threatInSight || !threat.kind().canBeFought() || !temperament.defendsYoung()) {
			return false;
		}
		double reach = mood == HerdMood.DEFENDING ? DEFENCE_ENDS_BEYOND : DEFENCE_STARTS_WITHIN;
		long adults = members.stream().filter(m -> !m.young()).count();
		return adults >= 2 && members.stream().anyMatch(m -> m.young() && m.at().within(reach, threat.at()));
	}

	public UUID id() {
		return id;
	}

	public HerdMood mood() {
		return mood;
	}

	/** Shared alertness, 0 to 1. */
	public double alertness() {
		return alertness;
	}

	public double alarmOf(UUID member) {
		return alarm.getOrDefault(member, 0.0);
	}

	public int size() {
		return alarm.size();
	}

	public Set<UUID> memberIds() {
		return Set.copyOf(alarm.keySet());
	}

	/** Members as of the last observation. */
	public List<HerdMember> members() {
		return members;
	}

	/** What the herd is reacting to, or last reacted to while it is still uneasy. */
	public Optional<Threat> threat() {
		return Optional.ofNullable(threat);
	}

	/** Empty until the herd has been observed once. */
	public Optional<Spot> centre() {
		return members.isEmpty() ? Optional.empty() : Optional.of(Spot.middleOf(members));
	}
}
