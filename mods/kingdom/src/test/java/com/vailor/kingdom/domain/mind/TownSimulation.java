package com.vailor.kingdom.domain.mind;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.PersonName;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * A town with no world: places are a walk apart, food runs out if nobody farms, it rains one day in
 * three, monsters come some nights and people now and then fail to get where they are going.
 */
final class TownSimulation {
	static final int STEP = 20;
	private static final int DAY = 24000;
	private static final int WALK = 160;

	static final class Person {
		final Subject subject;
		final Temper temper;
		final Post post;
		final Map<Activity, Integer> spent = new EnumMap<>(Activity.class);
		final EnumSet<Activity> blocked = EnumSet.noneOf(Activity.class);
		Activity doing;
		int held;
		int blockedFor;
		int meals;
		int talks;
		int switches;
		int longestAwakeAtOneThing;
		double lowestFood = 1;
		double lowestRest = 1;
		long wokeAt = -1;
		final List<Double> risings = new ArrayList<>();
		final List<Double> bedtimes = new ArrayList<>();

		Person(int number, Post post, String... traits) {
			this.post = post;
			temper = TestData.temper(traits);
			subject = new Subject(new UUID(0, number), new PersonName("P" + number, ""), Looks.PLAIN,
					new Personality(List.of(traits), "plain", "bread", "fish", number * 7919L), 0);
		}

		double share(Activity activity) {
			return spent.getOrDefault(activity, 0) / (double) spent.values().stream().mapToInt(Integer::intValue).sum();
		}
	}

	final List<Person> people = new ArrayList<>();
	private final Random random = new Random(11);
	int food = 60;

	Person add(Post post, String... traits) {
		var person = new Person(people.size() + 1, post, traits);
		people.add(person);
		return person;
	}

	void run(int days) {
		for (long now = 0; now < (long) days * DAY; now += STEP) {
			for (Person person : people) {
				step(person, now);
			}
		}
	}

	private void step(Person person, long now) {
		double hour = Hours.ofDayTime(now);
		long day = now / DAY;
		Threat threat = day % 4 == 2 && hour > 22 && hour < 22.4 ? new Threat(8, 1) : null;
		if (person.blockedFor > 0 && (person.blockedFor -= STEP) <= 0) {
			person.blocked.clear();
		}
		int company = (int) people.stream().filter(other -> other != person && isFree(other)).count();
		Situation situation = Situation.at(hour).person(person.temper, person.subject.personality().seed()).needs(person.subject.needs())
				.raining(day % 3 == 1).post(person.post, true, 0).food(food > 0).threat(threat)
				.company(company, 0.2).blocked(person.blocked).build();
		Activity next = Mind.decide(situation, person.doing, person.held).activity();
		if (next != person.doing) {
			begin(person, next, hour);
		}
		person.held += STEP;
		person.spent.merge(next, STEP, Integer::sum);
		// Strolling about all day is a day of many walks, not one long one.
		if (next != Activity.SLEEP && next != Activity.WANDER) {
			person.longestAwakeAtOneThing = Math.max(person.longestAwakeAtOneThing, person.held);
		}
		person.subject.live(STEP, now, next, person.temper, 0.6, threat != null, person.post == null ? null : person.post.id());
		person.lowestFood = Math.min(person.lowestFood, person.subject.needs().food());
		person.lowestRest = Math.min(person.lowestRest, person.subject.needs().rest());
		finish(person, now);
	}

	private void begin(Person person, Activity next, double hour) {
		person.switches += person.doing == null ? 0 : 1;
		if (person.doing == Activity.SLEEP) {
			person.risings.add(hour);
		}
		if (next == Activity.SLEEP) {
			person.bedtimes.add(hour);
		}
		person.doing = next;
		person.held = 0;
	}

	private void finish(Person person, long now) {
		if (person.doing == Activity.EAT && person.held >= WALK + 60) {
			if (random.nextInt(10) == 0) {
				person.blocked.add(Activity.EAT);
				person.blockedFor = 400;
			} else if (food > 0) {
				food--;
				person.meals++;
				person.subject.eat(0.45);
			}
			person.doing = null;
		} else if (person.doing == Activity.TALK && person.held >= WALK + 240) {
			person.talks++;
			List<Person> free = people.stream().filter(other -> other != person && isFree(other)).toList();
			if (!free.isEmpty()) {
				Person other = free.get(random.nextInt(free.size()));
				person.subject.bonds().met(other.subject.id(), 0.05, person.temper);
				person.subject.memories().add(Memory.Kind.GOOD_TALK, other.subject.id(), "", now, 1);
				other.subject.cheer(0.3);
				other.talks++;
			}
			person.doing = null;
		} else if (person.doing == Activity.WORK && person.post == MindTest.FARMER && random.nextInt(35) == 0) {
			food = Math.min(200, food + 1);
		}
	}

	private static boolean isFree(Person person) {
		return person.doing != Activity.SLEEP && person.doing != Activity.FLEE && person.doing != Activity.FIGHT;
	}
}
