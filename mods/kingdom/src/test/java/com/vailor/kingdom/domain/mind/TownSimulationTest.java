package com.vailor.kingdom.domain.mind;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.domain.building.Post;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Thirty days of a small town. */
class TownSimulationTest {
	private static final int DAYS = 30;

	private static TownSimulation town() {
		var town = new TownSimulation();
		town.add(MindTest.FARMER, "early_riser", "hates_rain");
		town.add(MindTest.FARMER, "hard_working", "solitary");
		town.add(MindTest.FARMER, "talkative", "gluttonous");
		town.add(MindTest.GUARD, "brave", "stargazer");
		town.add(MindTest.GUARD, "timid", "loyal");
		town.add(null, "restless", "light_eater");
		town.add(null, "homebody", "kind");
		town.add(null, "sleepyhead", "idle");
		return town;
	}

	@Test
	void everyoneEatsSleepsWorksAndTalksInSaneProportions() {
		var town = town();
		town.run(DAYS);
		for (var person : town.people) {
			String about = person.subject.personality().traits() + " spent " + person.spent + ", " + person.meals + " meals, " + person.talks + " talks";
			assertBetween(0.2, 0.5, person.share(Activity.SLEEP), "sleep of " + about);
			assertBetween(1, 5, person.meals / (double) DAYS, "meals a day of " + about);
			assertBetween(0.2, 6, person.talks / (double) DAYS, "talks a day of " + about);
			if (person.post != null) {
				assertBetween(0.2, 0.55, person.share(Activity.WORK), "work of " + about);
			}
			assertTrue(person.share(Activity.FLEE) + person.share(Activity.FIGHT) < 0.02, about);
		}
	}

	@Test
	void nobodyGetsStuckOrRunsDown() {
		var town = town();
		town.run(DAYS);
		for (var person : town.people) {
			String about = person.subject.personality().traits().toString();
			assertTrue(person.lowestFood > 0.05, about + " got as hungry as " + person.lowestFood);
			assertTrue(person.lowestRest > 0.05, about + " got as tired as " + person.lowestRest);
			// A whole shift without a break happens: 14740 ticks at most over 40 different towns.
			assertTrue(person.longestAwakeAtOneThing < 15000, about + " did one thing for " + person.longestAwakeAtOneThing);
			assertBetween(3, 60, person.switches / (double) DAYS, "changes of mind a day of " + about);
		}
	}

	@Test
	void aTownWithoutFoodStillGoesOn() {
		var town = new TownSimulation();
		town.food = 0;
		var hungry = town.add(null, "gluttonous");
		town.add(null, "brave");
		town.run(DAYS);
		assertBetween(0.2, 0.7, hungry.share(Activity.SLEEP), "sleep");
		assertTrue(hungry.switches / DAYS >= 2, "changed only " + hungry.switches + " times");
		assertTrue(hungry.share(Activity.EAT) == 0, "ate nothing");
	}

	@Test
	void traitsLeadToDifferentDays() {
		assertTrue(rising("early_riser") < rising() - 1, "early risers rise " + rising("early_riser") + ", others " + rising());
		assertTrue(rising("night_owl") > rising() + 1);
		assertTrue(rising("sleepyhead") > rising() + 0.75);
		assertMore(Activity.WORK, "hard_working", "idle", 1.1);
		assertMore(Activity.WORK, null, "hates_rain", 1.2);
		assertMore(Activity.TALK, "talkative", "solitary", 1.8);
		assertMore(Activity.WANDER, "restless", "homebody", 1.5);
		assertMore(Activity.SHELTER, "homebody", "restless", 1.5);
		assertMore(Activity.EAT, "gluttonous", "light_eater", 1.8);
		assertMore(Activity.WANDER, "loves_rain", "hates_rain", 1.2);
		assertMore(Activity.WANDER, "stargazer", "afraid_of_dark", 1.3);
	}

	private static double rising(String... traits) {
		List<Double> hours = alone(MindTest.FARMER, traits).risings;
		return hours.stream().filter(hour -> hour > 3 && hour < 11).mapToDouble(Double::doubleValue).average().orElseThrow();
	}

	private static void assertMore(Activity activity, String more, String less, double times) {
		double high = alone(MindTest.FARMER, more == null ? new String[0] : new String[] {more}).share(activity);
		double low = alone(MindTest.FARMER, less).share(activity);
		assertTrue(high > low * times, activity + ": " + more + " " + high + ", " + less + " " + low);
	}

	/** One person among ordinary neighbours, so only their own trait differs. */
	private static TownSimulation.Person alone(Post post, String... traits) {
		var town = new TownSimulation();
		var person = town.add(post, traits);
		town.add(MindTest.FARMER);
		town.add(MindTest.FARMER);
		town.run(DAYS);
		return person;
	}

	private static void assertBetween(double low, double high, double value, String what) {
		assertTrue(value >= low && value <= high, what + ": " + value + " is not from " + low + " to " + high);
	}
}
