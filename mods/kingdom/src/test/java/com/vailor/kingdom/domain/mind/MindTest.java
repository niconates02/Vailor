package com.vailor.kingdom.domain.mind;

import static com.vailor.kingdom.TestData.temper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Temper;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MindTest {
	static final Post FARMER = TestData.DATA.kinds().get("farm").post("farmer").orElseThrow();
	static final Post GUARD = TestData.DATA.kinds().get("guard_post").post("guard").orElseThrow();
	private static final Needs WELL = new Needs(0.8, 0.8, 0.8, 1, 0.8);
	private static final Needs WRETCHED = new Needs(0, 0, 0, 0, 0);

	private static Activity choice(Situation.Builder situation) {
		return choice(situation, null);
	}

	private static Activity choice(Situation.Builder situation, Activity current) {
		return Mind.decide(situation.build(), current, 0).activity();
	}

	private static Situation.Builder farmer(double hour, String... traits) {
		return Situation.at(hour).person(temper(traits), 7).needs(WELL).post(FARMER, true, 0);
	}

	private static Situation.Builder guard(double hour, String... traits) {
		return Situation.at(hour).person(temper(traits), 7).needs(WELL).post(GUARD, true, 0);
	}

	@Test
	void anOrdinaryDay() {
		assertEquals(Activity.WORK, choice(farmer(10)));
		assertEquals(Activity.SLEEP, choice(farmer(23)));
		assertEquals(Activity.EAT, choice(farmer(10).needs(new Needs(0.2, 0.8, 0.8, 1, 0.8))));
		assertEquals(Activity.TALK, choice(farmer(19).company(1, 0).needs(new Needs(0.8, 0.8, 0.2, 1, 0.8))));
		assertEquals(Activity.WORK, choice(guard(23)));
		assertEquals(Activity.SLEEP, choice(guard(11)));
	}

	@Test
	void theSamePersonInTheSameSituationChoosesTheSame() {
		var random = new Random(4);
		for (int i = 0; i < 500; i++) {
			Situation situation = anySituation(random);
			Activity current = random.nextBoolean() ? null : Activity.values()[random.nextInt(Activity.values().length)];
			int held = random.nextInt(600);
			assertEquals(Mind.decide(situation, current, held), Mind.decide(situation, current, held));
		}
	}

	// ---- Needs never deadlock

	@Test
	void whateverHappensThereIsSomethingSensibleToDo() {
		var random = new Random(9);
		for (int i = 0; i < 20000; i++) {
			Situation situation = anySituation(random);
			Decision decision = Mind.decide(situation, null, 0);
			String about = decision + " in " + situation;
			switch (decision.activity()) {
				case EAT -> assertTrue(situation.food(), about);
				case WORK -> assertTrue(situation.post() != null && situation.workplaceSound(), about);
				case TALK -> assertTrue(situation.company() > 0, about);
				case SHELTER -> assertTrue(situation.home() || situation.alarm(), about);
				case MUSTER -> assertTrue(situation.alarm(), about);
				case FLEE, FIGHT -> assertTrue(situation.threat() != null, about);
				case HELP -> assertTrue(Double.isFinite(situation.hurtNearby()), about);
				case FOLLOW -> assertTrue(Double.isFinite(situation.rulerDistance()), about);
				default -> {
				}
			}
			assertEquals(decision.activity() == Activity.WORK, decision.notWorking() == null, about);
		}
	}

	@Test
	void theWretchedTakeOneThingAtATime() {
		var wretched = Situation.at(14).needs(WRETCHED).post(FARMER, true, 0);
		assertEquals(Activity.FLEE, choice(wretched.threat(new Threat(5, 1))), "first get away");
		wretched.threat(null);
		assertEquals(Activity.EAT, choice(wretched), "then eat");
		assertEquals(Activity.SLEEP, choice(wretched.food(false)), "with nothing to eat, sleep");
		wretched.blocked(Set.of(Activity.SLEEP, Activity.EAT));
		assertNotEquals(Activity.FLEE, choice(wretched.home(false)), "nothing to run from");
	}

	@Test
	void someoneWithNothingAtAllWandersOrSleepsRough() {
		var nothing = Situation.at(12).needs(WELL).home(false).food(false);
		assertEquals(Activity.WANDER, choice(nothing));
		assertEquals(Activity.SLEEP, choice(Situation.at(1).needs(WELL).home(false).food(false)));
		nothing.blocked(EnumSet.allOf(Activity.class));
		assertEquals(Activity.WANDER, choice(nothing), "wandering is never ruled out");
	}

	// ---- What the ruler calls or orders

	@Test
	void everyoneButTheWatchComesToAFeast() {
		assertEquals(Activity.FEAST, choice(farmer(10).feast(true)), "work can wait");
		assertEquals(Activity.FEAST, choice(guard(15).feast(true)), "off duty");
		assertEquals(Activity.WORK, choice(guard(23).feast(true)), "somebody has to stand watch");
		assertEquals(Activity.FLEE, choice(farmer(10).feast(true).threat(new Threat(5, 1))));
		assertEquals(Activity.SLEEP, choice(farmer(23).feast(true).needs(new Needs(0.8, 0.05, 0.8, 1, 0.8))), "they fall asleep on their feet");
	}

	@Test
	void decreesHoldForEveryoneButTheWatch() {
		var talkative = new Needs(0.8, 0.8, 0.2, 1, 0.8);
		assertEquals(Activity.TALK, choice(farmer(19).company(1, 0).needs(talkative)));
		assertEquals(Activity.SHELTER, choice(farmer(19).company(1, 0).needs(talkative).decrees(true, false)));
		assertEquals(Activity.SLEEP, choice(farmer(23).decrees(true, false)), "a curfew is no reason to sit up");
		assertEquals(Activity.EAT, choice(farmer(19).decrees(true, false).needs(new Needs(0.1, 0.8, 0.8, 1, 0.8))), "sent home hungry");
		assertEquals(Activity.WORK, choice(guard(23).decrees(true, true)));
		assertEquals(Activity.WORK, choice(farmer(12.5).needs(new Needs(0.7, 0.8, 0.8, 1, 0.8))));
		assertEquals(Activity.EAT, choice(farmer(12.5).decrees(false, true).needs(new Needs(0.7, 0.8, 0.8, 1, 0.8))));
		assertEquals(Activity.WORK, choice(farmer(12.5).decrees(false, true).needs(new Needs(0.9, 0.8, 0.8, 1, 0.8))), "eats without being hungry");
	}

	// ---- No dithering

	@Test
	void nearTiesDoNotMakeThemSwitchBackAndForth() {
		var random = new Random(2);
		Activity current = null;
		int held = 0;
		int switches = 0;
		for (int i = 0; i < 2000; i++) {
			double jitter = random.nextGaussian() * 0.02;
			var now = farmer(12).company(1, 0).needs(new Needs(0.41 + jitter, 0.6 - jitter, 0.42 - jitter, 0.9, 0.5));
			Activity next = Mind.decide(now.build(), current, held).activity();
			switches += current != null && next != current ? 1 : 0;
			held = next == current ? held + 20 : 0;
			current = next;
		}
		assertTrue(switches <= 2, "switched " + switches + " times");
	}

	@Test
	void danger() {
		assertEquals(Activity.FLEE, choice(farmer(12).threat(new Threat(6, 1)), Activity.WORK), "danger interrupts at once");
		assertEquals(Activity.WORK, choice(farmer(12).threat(new Threat(14, 1)), Activity.WORK), "too far to notice");
		assertEquals(Activity.FLEE, choice(farmer(12).threat(new Threat(14, 1)), Activity.FLEE), "but not far enough to stop running");
		assertEquals(Activity.FIGHT, choice(guard(23).threat(new Threat(18, 1))), "a guard on watch sees further");
		assertEquals(Activity.FLEE, choice(guard(23).threat(new Threat(6, 1)).health(0.2)), "a badly hurt guard backs off");
		assertEquals(Activity.FIGHT, choice(farmer(12, "brave").threat(new Threat(6, 1))));
	}

	@Test
	void theBellCallsGuardsOutAndEveryoneElseIn() {
		assertEquals(Activity.MUSTER, choice(guard(11).alarm(true, false), Activity.SLEEP), "off duty or not");
		assertEquals(Activity.SHELTER, choice(farmer(12).alarm(true, false), Activity.WORK), "at once, not after the work");
		assertEquals(Activity.SHELTER, choice(farmer(12).alarm(true, false).home(false)), "even without a home");
		assertEquals(Activity.SLEEP, choice(farmer(23).alarm(true, false), Activity.SLEEP), "someone in bed is indoors");
		assertEquals(Reason.ALARM, reason(farmer(12).alarm(true, false)));
		assertEquals(Activity.MUSTER, choice(farmer(12).alarm(true, true)), "someone has to look when there is no guard");
		assertEquals(Activity.FLEE, choice(farmer(12).alarm(true, true).threat(new Threat(6, 1))), "but not into its arms");
		assertEquals(Activity.FIGHT, choice(guard(23).alarm(true, false).threat(new Threat(6, 1))));
		assertEquals(Activity.HELP, choice(guard(23).alarm(true, false).hurtNearby(10)), "a life before the bell");
		assertEquals(Activity.FOLLOW, choice(guard(23).alarm(true, false).orders(Orders.FOLLOW, 5)), "the ruler keeps who is with them");
		assertEquals(Reason.ALARM, Mind.decide(farmer(12).alarm(true, false).build(), null, 0).notWorking());
	}

	@Test
	void nobodyRaisesAHandAgainstAPlayer() {
		var random = new Random(9);
		var player = new Threat(3, 2.5, true);
		for (int i = 0; i < 2000; i++) {
			assertNotEquals(Activity.FIGHT, choice(new Situation.Builder[] {farmer(12, "brave"), guard(23, "brave")}[random.nextInt(2)].allies(3)
					.threat(new Threat(random.nextDouble() * 10, 0.1, true))));
		}
		assertEquals(Activity.FLEE, choice(farmer(12, "brave").threat(player)));
		assertEquals(Activity.WORK, choice(guard(23).threat(player)), "a guard stays, and says something");
	}

	@Test
	void whoeverIsUpATowerNeedNotRun() {
		assertEquals(Activity.FIGHT, choice(guard(23, "timid").aloft(true).threat(new Threat(10, 4))));
		assertEquals(Activity.FLEE, choice(guard(23, "timid").threat(new Threat(10, 4))));
	}

	@Test
	void theHurtComeBeforeEverythingButDanger() {
		assertEquals(Activity.HELP, choice(farmer(12).hurtNearby(10).needs(new Needs(0.1, 0.5, 0.5, 1, 0.5)), Activity.EAT));
		assertEquals(Activity.HELP, choice(farmer(23).hurtNearby(10), Activity.SLEEP));
		assertEquals(Activity.FLEE, choice(farmer(12).hurtNearby(10).threat(new Threat(5, 1))));
		assertEquals(Activity.WORK, choice(farmer(12).hurtNearby(60)));
	}

	// ---- Orders

	@Test
	void followingAndWaiting() {
		assertEquals(Activity.FOLLOW, choice(farmer(12).orders(Orders.FOLLOW, 5)));
		assertEquals(Activity.FOLLOW, choice(farmer(23).orders(Orders.FOLLOW, 5).onLand(false)), "even at bedtime");
		assertEquals(Activity.WAIT, choice(farmer(12).orders(Orders.WAIT, 50).onLand(false)));
		assertEquals(Activity.RETURN, choice(farmer(12).orders(Orders.WAIT, 50).onLand(false).needs(new Needs(0.05, 0.5, 0.5, 1, 0.5))),
				"nobody waits until they starve");
		assertEquals(Activity.RETURN, choice(farmer(12).orders(Orders.FOLLOW, Double.POSITIVE_INFINITY).onLand(false)),
				"with nobody to follow they go home");
		assertEquals(Activity.RETURN, choice(farmer(12).onLand(false)));
	}

	// ---- Reasons a player can read

	@Test
	void itIsAlwaysClearWhySomeoneIsNotWorking() {
		assertEquals(Reason.NO_POST, reason(Situation.at(12)));
		assertEquals(Reason.OFF_HOURS, reason(farmer(19)));
		assertEquals(Reason.WORKPLACE_LACKING, reason(farmer(12).post(FARMER, false, 0)));
		assertEquals(Reason.CANNOT_REACH, reason(farmer(12).blocked(Set.of(Activity.WORK))));
		assertEquals(Reason.RAIN, reason(farmer(12, "hates_rain").raining(true)));
		assertEquals(Reason.HUNGRY, reason(farmer(12).needs(new Needs(0.1, 0.8, 0.8, 1, 0.8))));
		assertEquals(Reason.DANGER, reason(farmer(12).threat(new Threat(4, 1))));
		assertEquals(Reason.ORDERED, reason(farmer(12).orders(Orders.FOLLOW, 3)));
	}

	private static Reason reason(Situation.Builder situation) {
		return Mind.decide(situation.build(), null, 0).notWorking();
	}

	// ---- Every trait changes what people do, in the way it says

	@Test
	void earlyRisersRiseEarlyAndNightOwlsLate() {
		assertTrue(farmer(5, "early_riser").build().hours().sleepUntil() < 5);
		assertEquals(Activity.WORK, choice(farmer(5.25, "early_riser")));
		assertEquals(Activity.SLEEP, choice(farmer(5.25)));
		assertEquals(Activity.SLEEP, choice(farmer(7, "night_owl")));
		assertNotEquals(Activity.SLEEP, choice(farmer(22.5, "night_owl")));
		assertEquals(Activity.SLEEP, choice(farmer(22.5)));
		assertEquals(Activity.SLEEP, choice(farmer(7, "sleepyhead")));
		assertEquals(Activity.WORK, choice(farmer(7)));
	}

	@Test
	void rain() {
		assertEquals(Activity.WORK, choice(farmer(12).raining(true)));
		assertEquals(Activity.SHELTER, choice(farmer(12, "hates_rain").raining(true)));
		assertEquals(Activity.WORK, choice(farmer(12, "hates_rain")));
		assertEquals(Activity.WANDER, choice(farmer(19, "loves_rain").raining(true)));
		assertEquals(Activity.SHELTER, choice(farmer(19).raining(true)));
	}

	@Test
	void courage() {
		assertEquals(Activity.FIGHT, choice(farmer(12, "brave").threat(new Threat(6, 1))));
		assertEquals(Activity.FLEE, choice(farmer(12).threat(new Threat(6, 1))));
		assertEquals(Activity.FLEE, choice(farmer(12, "timid").threat(new Threat(15, 1))), "from further off than others");
		assertEquals(Activity.FLEE, choice(guard(23, "timid").threat(new Threat(6, 1))), "a timid guard is a poor guard");
		assertEquals(Activity.FIGHT, choice(guard(23, "timid").threat(new Threat(6, 1)).allies(2)), "though not alone");
		assertEquals(Activity.FLEE, choice(farmer(12, "wary").threat(new Threat(12.5, 1))));
	}

	/** Someone for whom two things weigh about the same is tipped one way by one trait and the other way by its opposite. */
	@ParameterizedTest
	@CsvSource({"idle,WORK,-", "hard_working,WORK,+", "restless,WANDER,+", "homebody,SHELTER,+", "talkative,TALK,+", "solitary,TALK,-",
			"gluttonous,EAT,+", "kind,HELP,+", "hates_rain,WORK,-", "loves_rain,WANDER,+", "stargazer,WANDER,+", "afraid_of_dark,SHELTER,+",
			"afraid_of_dark,WORK,-", "sleepyhead,SLEEP,+", "loyal,TALK,+", "timid,SHELTER,+"})
	void leaningsGoTheStatedWay(String trait, Activity activity, String direction) {
		var everything = EnumSet.allOf(When.class);
		double pull = temper(trait).pull(activity, everything);
		assertTrue(direction.equals("+") ? pull > 0.05 : pull < -0.05, trait + " pulls " + pull);
	}

	@Test
	void eveningsDifferByTrait() {
		assertEquals(Activity.SHELTER, choice(farmer(20, "homebody")));
		assertEquals(Activity.WANDER, choice(farmer(20, "restless")));
		assertEquals(Activity.WANDER, choice(farmer(20.5, "stargazer")));
		assertEquals(Activity.SHELTER, choice(farmer(20.5, "afraid_of_dark")));
		var peckish = new Needs(0.44, 0.7, 0.8, 1, 0.8);
		assertEquals(Activity.EAT, choice(farmer(19, "gluttonous").needs(peckish)));
		var quiet = new Needs(0.8, 0.8, 0.5, 1, 0.8);
		assertEquals(Activity.TALK, choice(farmer(19, "talkative").company(3, 0).needs(quiet)));
		assertNotEquals(Activity.TALK, choice(farmer(19, "solitary").company(3, 0).needs(quiet)));
	}

	@Test
	void anIdlerSlipsAwayFromWorkSoonerThanAHardWorker() {
		var chatty = new Needs(0.6, 0.6, 0.35, 0.9, 0.9);
		assertEquals(Activity.TALK, choice(farmer(12, "idle").company(1, 0).needs(chatty)));
		assertEquals(Activity.WORK, choice(farmer(12, "hard_working").company(1, 0).needs(chatty)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"early_riser", "night_owl", "hates_rain", "loves_rain", "brave", "timid", "gluttonous", "light_eater", "hard_working",
			"idle", "talkative", "solitary", "restless", "homebody", "kind", "brisk", "unhurried", "loyal", "wary", "grudge_keeper", "forgiving",
			"afraid_of_dark", "stargazer", "quick_learner", "sleepyhead"})
	void everyTraitDoesSomething(String id) {
		var trait = TestData.trait(id);
		boolean plain = trait.leanings().isEmpty() && trait.needs().isEmpty() && trait.rise() == 0 && trait.retire() == 0 && trait.nerve() == 0
				&& trait.notice() == 1 && trait.pace() == 1 && trait.warmth() == 1 && trait.learning() == 1 && trait.grudge() == 1
				&& trait.gratitude() == 1;
		assertFalse(plain, id + " changes nothing");
	}

	@Test
	void allTraitsAreCovered() {
		assertTrue(TestData.DATA.traits().size() >= 16);
		assertEquals(25, TestData.DATA.traits().size(), "add new traits to everyTraitDoesSomething");
	}

	@Test
	void hoursPastMidnight() {
		assertTrue(Hours.isBetween(23, 21, 6));
		assertTrue(Hours.isBetween(3, 21, 6));
		assertFalse(Hours.isBetween(12, 21, 6));
		assertEquals(6, Hours.ofDayTime(0));
		assertEquals(0, Hours.ofDayTime(18000));
		assertEquals(5, Hours.ofDayTime(24000 * 3 - 1000));
	}

	private static Situation anySituation(Random random) {
		String[] traits = TestData.DATA.traits().keySet().toArray(String[]::new);
		Temper temper = temper(traits[random.nextInt(traits.length)], traits[random.nextInt(traits.length)]);
		var blocked = EnumSet.noneOf(Activity.class);
		for (Activity activity : Activity.values()) {
			if (random.nextInt(6) == 0) {
				blocked.add(activity);
			}
		}
		return Situation.at(random.nextDouble() * 24).person(temper, random.nextLong())
				.needs(new Needs(random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble(), random.nextDouble()))
				.raining(random.nextBoolean())
				.post(random.nextInt(3) == 0 ? null : random.nextBoolean() ? FARMER : GUARD, random.nextInt(4) != 0, random.nextDouble())
				.home(random.nextBoolean()).food(random.nextBoolean())
				.threat(random.nextInt(4) == 0 ? new Threat(random.nextDouble() * 30, 0.5 + random.nextDouble() * 2) : null)
				.health(random.nextDouble()).company(random.nextInt(5), random.nextDouble() * 2 - 1).allies(random.nextInt(4))
				.hurtNearby(random.nextInt(5) == 0 ? random.nextDouble() * 40 : Double.POSITIVE_INFINITY)
				.orders(Orders.values()[random.nextInt(3)], random.nextBoolean() ? random.nextDouble() * 50 : Double.POSITIVE_INFINITY)
				.onLand(random.nextInt(4) != 0).grief(random.nextDouble()).alarm(random.nextInt(4) == 0, random.nextInt(4) == 0).aloft(random.nextInt(8) == 0).blocked(blocked).build();
	}

	/** Seen in a real town: a lumberjack both idle and restless strolled about all day, every day. */
	@Test
	void evenTheLeastWillingDoSomeWork() {
		int unwilling = 0, willing = 0;
		for (int hour = 8; hour < 16; hour++) {
			unwilling += choice(farmer(hour + 0.5, "idle", "restless")) == Activity.WORK ? 1 : 0;
			willing += choice(farmer(hour + 0.5, "hard_working")) == Activity.WORK ? 1 : 0;
		}
		assertEquals(4, unwilling, "hours of eight");
		assertEquals(8, willing, "hours of eight");
	}

	/** Seen in a real town: a smith who was afraid of the dark and fond of home sat up in his house all night, every night. */
	@Test
	void whoeverIsInForTheNightGoesToBed() {
		var traits = TestData.DATA.traits();
		for (String one : traits.keySet()) {
			for (String two : traits.keySet()) {
				for (String three : traits.keySet()) {
					boolean allowed = one.compareTo(two) < 0 && two.compareTo(three) < 0 && Stream.of(one, two, three)
							.noneMatch(id -> traits.get(id).clashes().stream().anyMatch(Set.of(one, two, three)::contains));
					for (boolean rain : new boolean[] {false, true}) {
						if (allowed) {
							Situation late = farmer(2.5, one, two, three).raining(rain).build();
							assertNotEquals(Activity.SHELTER, Mind.decide(late, Activity.SHELTER, 300).activity(), one + ", " + two + ", " + three);
						}
					}
				}
			}
		}
		assertEquals(Activity.SLEEP, Mind.decide(farmer(23, "afraid_of_dark", "homebody", "timid").build(), Activity.SHELTER, 300).activity());
		assertEquals(Activity.SHELTER, Mind.decide(farmer(20, "afraid_of_dark", "homebody").build(), Activity.SHELTER, 300).activity(), "not before bedtime");
	}

	@Test
	void aChatIsNotLeftAfterTheFirstWord() {
		Situation idler = farmer(20, "idle", "restless").company(1, 0).build();
		assertEquals(Activity.WANDER, Mind.decide(idler, null, 0).activity(), "not one to begin a chat");
		assertEquals(Activity.TALK, Mind.decide(idler, Activity.TALK, 20).activity());
	}
}
