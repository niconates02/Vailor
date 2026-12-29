package com.vailor.kingdom.domain.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Feasts.Refusal;
import com.vailor.kingdom.domain.realm.Feasts.Stage;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** What a feast costs, and that it cannot be had twice for the price of one. */
class FeastsTest {
	private final Realm realm = Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 64, 0), 0);

	private Optional<Refusal> refusal(int meals, double hour, long now) {
		return Feasts.refusal(realm, meals, hour, now);
	}

	private void people(int count) {
		for (int i = 0; i < count; i++) {
			realm.welcome(new Subject(new UUID(0, i), new PersonName("P" + i, ""), Looks.PLAIN, new Personality(List.of(), "plain", "bread", "fish", i), 0));
		}
	}

	@Test
	void aFeastNeedsPeopleFoodAndTheRightHour() {
		people(2);
		assertEquals(Optional.of(Refusal.TOO_FEW), refusal(99, 14, 0));
		people(4);
		assertEquals(Optional.of(Refusal.NO_FOOD), refusal(7, 14, 0));
		assertEquals(Optional.of(Refusal.NOT_NOW), refusal(8, 23, 0));
		assertEquals(Optional.empty(), refusal(8, 14, 0));
		realm.hearthLost();
		assertEquals(Optional.of(Refusal.NO_HEARTH), refusal(8, 14, 0));
	}

	@Test
	void nobodyCanLiveOnFeasts() {
		people(4);
		realm.feasts().call(1000);
		assertEquals(Optional.of(Refusal.ALREADY), refusal(99, 14, 1500));
		assertTrue(realm.feasts().eats(new UUID(0, 1)));
		assertFalse(realm.feasts().eats(new UUID(0, 1)), "ate twice");
		assertEquals(Set.of(new UUID(0, 1)), realm.feasts().end());
		assertFalse(realm.feasts().eats(new UUID(0, 2)), "ate after it was over");
		assertEquals(Optional.of(Refusal.TOO_SOON), refusal(99, 14, 1000 + Feasts.APART - 1));
		assertEquals(Optional.empty(), refusal(99, 14, 1000 + Feasts.APART));
	}

	@Test
	void itGoesFromGatheringToStoriesAndThenEnds() {
		Feasts feasts = realm.feasts();
		assertNull(feasts.stage(0));
		feasts.call(100);
		assertEquals(Stage.GATHER, feasts.stage(100));
		assertEquals(Stage.EAT, feasts.stage(100 + 700));
		assertEquals(Stage.DANCE, feasts.stage(100 + 1700));
		assertEquals(20, feasts.into(100 + 1720));
		assertEquals(Stage.TELL, feasts.stage(100 + Feasts.LASTS - 1));
		assertNull(feasts.stage(100 + Feasts.LASTS));
	}

	@Test
	void aFeastIsSaved() {
		people(4);
		realm.feasts().call(1000);
		realm.feasts().eats(new UUID(0, 1));
		Feasts loaded = TestData.loaded(TestData.saved(realm)).feasts();
		assertTrue(loaded.isOn() && loaded.hasEaten(new UUID(0, 1)) && !loaded.hasEaten(new UUID(0, 2)));
		assertEquals(1000, loaded.calledAt());
	}
}
