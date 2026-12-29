package com.vailor.wilds.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMember;
import com.vailor.wilds.domain.HerdMoodChanged;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Temperament;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.ThreatKind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HerdDirectoryTest {
	private static final class World implements HerdDirectory.Surroundings {
		final Map<UUID, HerdMember> animals = new HashMap<>();
		List<Threat> threats = List.of();
		int searches;

		UUID animal(double x) {
			UUID id = UUID.randomUUID();
			move(id, x);
			return id;
		}

		void move(UUID id, double x) {
			animals.put(id, new HerdMember(id, new Spot(x, 0, 0), false, Temperament.STEADY));
		}

		@Override
		public List<HerdMember> locate(Collection<UUID> members) {
			return members.stream().map(animals::get).filter(Objects::nonNull).toList();
		}

		@Override
		public List<Threat> threatsNear(List<HerdMember> herd) {
			searches++;
			return threats;
		}
	}

	private final World world = new World();
	private final List<HerdMoodChanged> events = new ArrayList<>();
	private final HerdDirectory directory = new HerdDirectory(events::add);

	private void run(long from, int ticks) {
		for (long t = from; t < from + ticks; t++) {
			for (UUID id : List.copyOf(world.animals.keySet())) {
				directory.attend(id, t, world);
			}
		}
	}

	@Test
	void oneSearchPerHerdPerIntervalHoweverManyMembers() {
		for (int h = 0; h < 20; h++) {
			UUID herd = UUID.randomUUID();
			for (int i = 0; i < 50; i++) {
				directory.enter(world.animal(h * 1000 + i % 5), herd, 0);
			}
		}
		run(0, 100);
		assertEquals(20 * 100 / HerdDirectory.INTERVAL, world.searches);
	}

	@Test
	void savedHerdIdBringsAnimalsBackTogether() {
		UUID herd = UUID.randomUUID();
		Herd first = directory.enter(world.animal(0), herd, 0.4);
		assertSame(first, directory.enter(world.animal(1), herd, 0.2));
		assertEquals(0.3, first.alertness(), 1e-9);
	}

	@Test
	void aLonerJoinsTheNearestHerdInReach() {
		UUID near = UUID.randomUUID();
		UUID far = UUID.randomUUID();
		for (int i = 0; i < 3; i++) {
			directory.enter(world.animal(10), near, 0);
			directory.enter(world.animal(-15), far, 0);
		}
		UUID loner = world.animal(0);
		directory.enter(loner, UUID.randomUUID(), 0);
		run(0, 120);
		assertEquals(near, directory.herdOf(loner).orElseThrow().id());
		assertEquals(2, directory.herdCount());
	}

	/** When animals load together, some herds are seen before others. The order must not matter. */
	@Test
	void aLonerDoesNotSettleForTheFirstHerdItHearsOf() {
		UUID near = UUID.randomUUID();
		UUID nearAnimal = world.animal(10);
		UUID farAnimal = world.animal(-15);
		UUID loner = world.animal(0);
		directory.enter(nearAnimal, near, 0);
		directory.enter(farAnimal, UUID.randomUUID(), 0);
		directory.enter(world.animal(10), near, 0);
		directory.enter(world.animal(-15), directory.herdOf(farAnimal).orElseThrow().id(), 0);
		directory.enter(loner, UUID.randomUUID(), 0);
		for (long now = 0; now < 120; now++) {
			directory.attend(farAnimal, now, world);
			directory.attend(loner, now, world);
			directory.attend(nearAnimal, now, world);
		}
		assertEquals(near, directory.herdOf(loner).orElseThrow().id());
	}

	@Test
	void aLonerOutOfReachStaysAlone() {
		UUID a = world.animal(0);
		UUID b = world.animal(HerdDirectory.JOIN_DISTANCE + 1);
		directory.enter(a, UUID.randomUUID(), 0);
		directory.enter(b, UUID.randomUUID(), 0);
		run(0, 250);
		assertEquals(2, directory.herdCount());
	}

	@Test
	void anAnimalLedFarAwayLeavesItsHerd() {
		UUID herd = UUID.randomUUID();
		UUID led = world.animal(0);
		directory.enter(led, herd, 0);
		for (int i = 0; i < 4; i++) {
			directory.enter(world.animal(0), herd, 0);
		}
		run(0, 10);
		world.move(led, 200);
		run(10, 10);
		assertNotEquals(herd, directory.herdOf(led).orElseThrow().id());
		assertEquals(2, directory.herdCount());
	}

	@Test
	void missingAnimalsAndEmptyHerdsAreForgotten() {
		UUID herd = UUID.randomUUID();
		UUID gone = world.animal(0);
		UUID stays = world.animal(0);
		directory.enter(gone, herd, 0);
		directory.enter(stays, herd, 0);
		world.animals.remove(gone);
		run(0, 10);
		assertTrue(directory.herdOf(gone).isEmpty());
		directory.leave(stays);
		directory.leave(stays);
		assertEquals(0, directory.herdCount());
	}

	@Test
	void moodChangesAreAnnounced() {
		UUID animal = world.animal(0);
		directory.enter(animal, UUID.randomUUID(), 0);
		world.threats = List.of(new Threat(UUID.randomUUID(), ThreatKind.MONSTER, new Spot(14, 0, 0)));
		run(0, 60);
		assertEquals(1, events.size());
		assertTrue(events.getFirst().fellSilent());
	}
}
