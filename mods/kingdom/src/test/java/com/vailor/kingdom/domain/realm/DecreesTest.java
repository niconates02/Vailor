package com.vailor.kingdom.domain.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A throne, and what is said from it. */
class DecreesTest {
	private final Realm realm = Realm.found(new UUID(5, 5), "Nic", "Ashford", "blue", "minecraft:overworld", new Spot(0, 64, 0), 0);

	private void hall(boolean sound) {
		realm.add(new Building(new UUID(7, 1), Realm.THRONE, new Spot(1, 65, 0), new Survey(true, sound ? List.of() : List.of(new Shortfall("throne", 1, 0, List.of())), null,
				List.of(), List.of(), List.of(), List.of(), 20, 0.5), 0));
	}

	private static Subject person(String... traits) {
		return new Subject(new UUID(0, 1), new PersonName("P", ""), Looks.PLAIN, new Personality(List.of(traits), "plain", "bread", "fish", 1), 0);
	}

	private double without(Subject who) {
		realm.welcome(who);
		return Contentment.of(realm, TestData.DATA.kinds(), who).score();
	}

	@Test
	void nothingIsInForceByItselfOrWithoutAThrone() {
		hall(true);
		for (Decree decree : Decree.values()) {
			assertFalse(realm.inForce(decree), decree + " is on by default");
		}
		assertTrue(realm.decrees().proclaim(Decree.TAXES));
		assertTrue(realm.inForce(Decree.TAXES));
		hall(false);
		assertFalse(realm.inForce(Decree.TAXES), "a throne in ruins still rules");
	}

	@Test
	void onlyAFewStandAtATime() {
		assertTrue(realm.decrees().proclaim(Decree.TAXES) && realm.decrees().proclaim(Decree.CURFEW));
		assertFalse(realm.decrees().proclaim(Decree.OPEN_GATES));
		realm.decrees().repeal(Decree.CURFEW);
		assertTrue(realm.decrees().proclaim(Decree.OPEN_GATES));
	}

	@Test
	void aTenthIsOwedOfWhatWasMadeAndNoMore() {
		Decrees decrees = realm.decrees();
		decrees.proclaim(Decree.TAXES);
		decrees.made("bread", 9);
		assertEquals(0, decrees.owed("bread"));
		decrees.made("bread", 16);
		assertEquals(2, decrees.owed("bread"));
		assertEquals(0, decrees.owed("wheat"));
		decrees.paid("bread", 2);
		assertEquals(0, decrees.owed("bread"));
		decrees.made("bread", 5);
		assertEquals(1, decrees.owed("bread"), "what was left over is forgotten");
		decrees.repeal(Decree.TAXES);
		assertEquals(Map.of(), decrees.made(), "debts outlive the tax");
	}

	@Test
	void everyDecreeCostsSomebodySomething() {
		hall(true);
		for (Decree decree : Decree.values()) {
			for (String trait : List.of("night_owl", "wary", "solitary")) {
				double before = without(person(trait));
				realm.decrees().proclaim(decree);
				boolean minds = without(person(trait)) < before - 0.01;
				realm.decrees().repeal(decree);
				assertTrue(minds || decree == Decree.SHARED_MEALS && trait.equals("night_owl"), trait + " does not mind " + decree);
			}
		}
	}

	@Test
	void openGatesLetPeopleInSooner() {
		hall(true);
		realm.troubled(0);
		var town = new Arrivals.Town(6, 1, 12, false, Contentment.Level.UNEASY);
		assertEquals(List.of(Arrivals.Hindrance.NO_FOOD, Arrivals.Hindrance.NOT_SAFE), Arrivals.hindrances(realm, town, 100));
		realm.decrees().proclaim(Decree.OPEN_GATES);
		assertEquals(List.of(), Arrivals.hindrances(realm, town, 100));
		assertEquals(List.of(Arrivals.Hindrance.NO_FOOD), Arrivals.hindrances(realm, new Arrivals.Town(6, 1, 11, false), 100), "they still have to eat");
	}

	@Test
	void decreesAreSaved() {
		realm.decrees().proclaim(Decree.TAXES);
		realm.decrees().proclaim(Decree.SHARED_MEALS);
		realm.decrees().made("bread", 13);
		Decrees loaded = TestData.loaded(TestData.saved(realm)).decrees();
		assertEquals(Set.of(Decree.TAXES, Decree.SHARED_MEALS), loaded.standing());
		assertEquals(Map.of("bread", 13), loaded.made());
	}
}
