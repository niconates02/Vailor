package com.vailor.wilds.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HerdTest {
	private static final UUID WOLF = UUID.randomUUID();
	private final List<HerdMember> members = new ArrayList<>();
	private final Herd herd = new Herd(UUID.randomUUID());

	private HerdMember add(double x, boolean young, double boldness) {
		HerdMember member = new HerdMember(UUID.randomUUID(), new Spot(x, 0, 0), young, new Temperament(boldness));
		members.add(member);
		herd.admit(member.id(), 0);
		return member;
	}

	private static Threat threat(ThreatKind kind, double x) {
		return new Threat(WOLF, kind, new Spot(x, 0, 0));
	}

	private List<HerdMoodChanged> observe(int times, Threat... threats) {
		List<HerdMoodChanged> changes = new ArrayList<>();
		for (int i = 0; i < times; i++) {
			herd.observe(members, List.of(threats)).ifPresent(changes::add);
		}
		return changes;
	}

	@Test
	void anUndisturbedHerdKeepsGrazing() {
		add(0, false, 0.5);
		assertTrue(observe(50).isEmpty());
		assertEquals(HerdMood.GRAZING, herd.mood());
		assertEquals(0, herd.alertness());
	}

	@Test
	void alertnessRisesAsAThreatComesCloser() {
		add(0, false, 0.5);
		observe(10, threat(ThreatKind.MONSTER, 18));
		double far = herd.alertness();
		observe(10, threat(ThreatKind.MONSTER, 12));
		double near = herd.alertness();
		observe(10, threat(ThreatKind.MONSTER, 4));
		assertTrue(0 < far && far < near && near < herd.alertness());
	}

	@Test
	void nothingBeyondSenseRangeIsNoticed() {
		add(0, false, 0);
		observe(20, threat(ThreatKind.MONSTER, Threat.SENSE_RANGE));
		assertEquals(0, herd.alertness());
	}

	@Test
	void alarmSpreadsToMembersThatSenseNothing() {
		HerdMember lookout = add(0, false, 0.5);
		HerdMember far = add(-15, false, 0.5);
		Threat threat = threat(ThreatKind.MONSTER, 8);
		assertEquals(0, threat.pressureOn(far.at()));
		observe(1, threat);
		assertTrue(herd.alarmOf(far.id()) > 0);
		observe(20, threat);
		assertTrue(herd.alarmOf(far.id()) > 0.7);
		assertTrue(herd.alarmOf(far.id()) < herd.alarmOf(lookout.id()), "alarm weakens as it is passed on");
	}

	@Test
	void theHerdFallsSilentOnceAndCalmsOnce() {
		add(0, false, 0.5);
		add(2, false, 0.5);
		List<HerdMoodChanged> changes = observe(20, threat(ThreatKind.MONSTER, 14));
		assertEquals(1, changes.size());
		assertTrue(changes.getFirst().fellSilent());
		assertEquals(HerdMood.WATCHING, herd.mood());
		assertEquals(WOLF, changes.getFirst().cause().orElseThrow().source());
		assertEquals(new Spot(1, 0, 0), changes.getFirst().centre());

		changes = observe(60);
		assertEquals(1, changes.size());
		assertTrue(changes.getFirst().calmed());
		assertTrue(herd.threat().isEmpty());
	}

	@Test
	void alertnessHoveringAtTheThresholdDoesNotFlicker() {
		add(0, false, 0.5);
		observe(10, threat(ThreatKind.MONSTER, 16));
		assertEquals(HerdMood.WATCHING, herd.mood());
		List<HerdMoodChanged> changes = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			changes.addAll(observe(1, threat(ThreatKind.MONSTER, i % 2 == 0 ? 16.8 : 16)));
		}
		assertTrue(changes.isEmpty());
	}

	@Test
	void timidHerdsReactToWhatBoldHerdsOnlyWatch() {
		Threat threat = threat(ThreatKind.MONSTER, 11);
		add(0, false, 0);
		observe(20, threat);
		assertEquals(HerdMood.FLEEING, herd.mood());

		Herd bold = new Herd(UUID.randomUUID());
		HerdMember member = new HerdMember(UUID.randomUUID(), new Spot(0, 0, 0), false, new Temperament(1));
		for (int i = 0; i < 20; i++) {
			bold.observe(List.of(member), List.of(threat));
		}
		assertEquals(HerdMood.WATCHING, bold.mood());
	}

	@Test
	void aBoldHerdDefendsItsYoung() {
		add(0, false, 0.8);
		add(1, false, 0.8);
		add(2, true, 0.8);
		observe(10, threat(ThreatKind.PREDATOR, 5));
		assertEquals(HerdMood.DEFENDING, herd.mood());
	}

	@Test
	void withoutYoungEvenABoldHerdFlees() {
		add(0, false, 0.8);
		add(1, false, 0.8);
		observe(10, threat(ThreatKind.PREDATOR, 4));
		assertEquals(HerdMood.FLEEING, herd.mood());
	}

	@Test
	void aTimidHerdOrALoneParentFleesWithItsYoung() {
		add(0, false, 0.8);
		add(1, true, 0.8);
		observe(10, threat(ThreatKind.PREDATOR, 4));
		assertEquals(HerdMood.FLEEING, herd.mood(), "one adult is not enough");

		members.clear();
		add(0, false, 0.1);
		add(0, false, 0.1);
		add(1, true, 0.1);
		observe(40);
		observe(10, threat(ThreatKind.PREDATOR, 4));
		assertEquals(HerdMood.FLEEING, herd.mood());
	}

	@Test
	void defendersStopChasingOnceTheYoungAreSafe() {
		add(0, false, 0.8);
		add(1, false, 0.8);
		add(0, true, 0.8);
		observe(10, threat(ThreatKind.PREDATOR, 5));
		assertEquals(HerdMood.DEFENDING, herd.mood());
		observe(40, threat(ThreatKind.PREDATOR, 19));
		assertFalse(herd.mood().isReacting());
	}

	@Test
	void playersAreJudgedByHowTheyMove() {
		add(0, false, 0.5);
		observe(20, threat(ThreatKind.SNEAKING_PLAYER, 2));
		assertEquals(HerdMood.GRAZING, herd.mood());
		observe(20, threat(ThreatKind.WALKING_PLAYER, 2));
		assertEquals(HerdMood.WATCHING, herd.mood());
		observe(20, threat(ThreatKind.SPRINTING_PLAYER, 4));
		assertEquals(HerdMood.FLEEING, herd.mood());
		observe(60, threat(ThreatKind.OFFERING_FOOD, 2));
		assertEquals(HerdMood.GRAZING, herd.mood());
	}

	@Test
	void evenTheMostTimidHerdCanBeStalkedBySneaking() {
		add(0, false, 0);
		observe(50, threat(ThreatKind.SNEAKING_PLAYER, 0));
		assertEquals(HerdMood.GRAZING, herd.mood());
	}

	@Test
	void hurtingOneAnimalAlarmsAllAtOnceAndIsRemembered() {
		HerdMember victim = add(0, false, 0.5);
		add(5, false, 0.5);
		observe(1);
		Optional<HerdMoodChanged> change = herd.startle(victim.id(), threat(ThreatKind.ATTACKER, 3));
		assertTrue(change.orElseThrow().fellSilent());
		assertEquals(HerdMood.FLEEING, herd.mood());

		observe(20, threat(ThreatKind.OFFERING_FOOD, 3));
		assertEquals(HerdMood.FLEEING, herd.mood(), "food does not buy forgiveness");
		observe(Herd.GRUDGE + 40, threat(ThreatKind.OFFERING_FOOD, 3));
		assertEquals(HerdMood.GRAZING, herd.mood(), "but the memory fades");
	}

	@Test
	void anUntouchableAttackerIsFledFromNotFought() {
		HerdMember victim = add(0, false, 1);
		add(0, false, 1);
		add(0, true, 1);
		observe(1);
		herd.startle(victim.id(), threat(ThreatKind.UNTOUCHABLE_ATTACKER, 1));
		assertEquals(HerdMood.FLEEING, herd.mood());
	}

	@Test
	void strangersCannotStartleTheHerdAndAnEmptyHerdIsHarmless() {
		add(0, false, 0.5);
		assertTrue(herd.startle(UUID.randomUUID(), threat(ThreatKind.ATTACKER, 0)).isEmpty());
		assertTrue(herd.observe(List.of(), List.of(threat(ThreatKind.MONSTER, 0))).isEmpty());
		assertEquals(0, herd.size());
		assertEquals(0, herd.alertness());
		assertTrue(herd.centre().isEmpty());
	}

	@Test
	void anAnimalHurtBeforeTheFirstObservationStillReacts() {
		HerdMember victim = add(0, false, 0.5);
		assertEquals(HerdMood.FLEEING,
				herd.startle(victim.id(), threat(ThreatKind.ATTACKER, 1)).orElseThrow().to());
	}

	@Test
	void temperamentStaysInRangeAndIsInherited() {
		assertEquals(1, new Temperament(7).boldness());
		assertEquals(0, new Temperament(-1).boldness());
		assertEquals(0.5, new Temperament(Double.NaN).boldness());
		assertEquals(0.6, new Temperament(0.2).crossedWith(new Temperament(0.8), 0.1).boldness(), 1e-9);
		for (double b = 0; b <= 1; b += 0.1) {
			assertTrue(new Temperament(b).watchesAt() < new Temperament(b).reactsAt() - Herd.RELUCTANCE);
		}
	}
}
