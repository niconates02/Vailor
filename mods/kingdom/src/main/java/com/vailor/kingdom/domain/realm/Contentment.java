package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.style.Grade;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * How someone finds life here, and what makes it so. Every reason is something that is true of them
 * now, and together they are all there is to it.
 *
 * @param score from 0 to 1, for reckoning with. Nobody is ever shown it.
 * @param reasons everything that counts, the weightiest first
 */
public record Contentment(double score, List<Cause> reasons) {
	/** The keys name words the player reads. */
	public enum Level {
		MISERABLE(0), UNEASY(0.32), CONTENT(0.5), HAPPY(0.72);

		private final double from;

		Level(double from) {
			this.from = from;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		static Level of(double score) {
			return Stream.of(values()).filter(level -> score >= level.from).reduce(MISERABLE, (lower, higher) -> higher);
		}
	}

	public enum Reason {
		STARVING, HUNGRY, TIRED, LONELY, AFRAID, NO_WORK, NO_BED, BARE_HOME, WRONG_WORK, QUARREL, GRIEF, STRUCK, WENT_HUNGRY,
		CURFEW, STRANGERS, CROWDED_TABLE, TAXES,
		WELL_FED, COSY_HOME, FINE_HOME, FRIEND, CLOSE_FRIEND, RIGHT_WORK, GOOD_AT_WORK, GRANTED, PROMOTED, TREATED, FEAST, SAFE_NIGHTS, COMMON_TABLE;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		public boolean isGood() {
			return compareTo(WELL_FED) >= 0;
		}
	}

	/**
	 * @param word a name or a thing that goes with it, or nothing
	 * @param weight above 0 for something good
	 */
	public record Cause(Reason reason, String word, double weight) {
	}

	/** Where someone stands of whom nothing good or bad can be said. */
	private static final double ORDINARY = 0.56;
	private static final double WORTH_A_WORD = 0.02;
	private static final int REASONS_GIVEN = 3;
	private static final double BARE = 0.4;
	private static final double COSY = 0.65;

	public Contentment {
		reasons = List.copyOf(reasons);
	}

	public Level level() {
		return Level.of(score);
	}

	/** From -1 to 1, for whatever it makes easier or harder for them. */
	public double spirits() {
		return Math.clamp((score - ORDINARY) * 2.5, -1, 1);
	}

	/** The two or three that explain it best: what speaks for it first, and then the weightiest thing against it. */
	public List<Cause> told() {
		boolean good = isGood();
		List<Cause> forIt = reasons.stream().filter(cause -> cause.weight > 0 == good).toList();
		List<Cause> against = reasons.stream().filter(cause -> cause.weight > 0 != good).toList();
		int most = against.isEmpty() ? REASONS_GIVEN : REASONS_GIVEN - 1;
		return Stream.concat(forIt.stream().limit(most), against.stream().limit(forIt.isEmpty() ? REASONS_GIVEN : 1)).toList();
	}

	public boolean isGood() {
		return level() == Level.HAPPY || level() == Level.CONTENT;
	}

	public List<Cause> helping() {
		return told().stream().filter(cause -> cause.weight > 0).toList();
	}

	public List<Cause> weighing() {
		return told().stream().filter(cause -> cause.weight <= 0).toList();
	}

	private static Contentment of(List<Cause> all) {
		double score = ORDINARY + all.stream().mapToDouble(Cause::weight).sum();
		return new Contentment(Math.clamp(score, 0, 1), all.stream().filter(cause -> Math.abs(cause.weight) >= WORTH_A_WORD)
				.sorted(Comparator.comparingDouble((Cause cause) -> Math.abs(cause.weight)).reversed()).toList());
	}

	// ---- One person

	public static Contentment of(Realm realm, Map<String, BuildingKind> kinds, Subject who) {
		var all = new ArrayList<Cause>();
		needs(all, who);
		home(all, realm, who);
		work(all, realm, kinds, who);
		people(all, realm, who);
		memories(all, who, realm);
		decrees(all, realm, kinds, who);
		return of(all);
	}

	private static void add(List<Cause> all, Reason reason, String word, double weight, boolean holds) {
		if (holds) {
			all.add(new Cause(reason, word, weight));
		}
	}

	private static void needs(List<Cause> all, Subject who) {
		Needs needs = who.needs();
		add(all, Reason.STARVING, "", -0.32, needs.food() < 0.1);
		add(all, Reason.HUNGRY, "", -0.18, needs.food() >= 0.1 && needs.food() < 0.3);
		add(all, Reason.WELL_FED, "", 0.05, needs.food() > 0.75);
		add(all, Reason.TIRED, "", -0.1, needs.rest() < 0.2);
		add(all, Reason.LONELY, "", -0.12, needs.company() < 0.2);
		add(all, Reason.AFRAID, "", -0.18, needs.safety() < 0.5);
	}

	private static void home(List<Cause> all, Realm realm, Subject who) {
		Building home = realm.homeOf(who).orElse(null);
		if (home == null) {
			all.add(new Cause(Reason.NO_BED, "", -0.2));
			return;
		}
		Grade grade = home.survey().style() == null ? Grade.HOVEL : home.survey().style().grade();
		boolean fine = grade == Grade.HOUSE || grade == Grade.FINE_HOUSE;
		add(all, Reason.FINE_HOME, "", grade == Grade.FINE_HOUSE ? 0.15 : 0.1, fine);
		add(all, Reason.COSY_HOME, "", 0.07, !fine && home.survey().comfort() >= COSY);
		add(all, Reason.BARE_HOME, "", -0.06, !fine && home.survey().comfort() < BARE);
	}

	private static void work(List<Cause> all, Realm realm, Map<String, BuildingKind> kinds, Subject who) {
		Optional<Post> post = Stewardship.postOf(realm, kinds, who);
		if (post.isEmpty()) {
			add(all, Reason.NO_WORK, "", -0.08, !who.isExcused() && !who.personality().has("idle"));
			return;
		}
		double skill = who.skills().at(post.get().id()), suits = Stewardship.fitness(who, post.get()) - skill;
		add(all, Reason.RIGHT_WORK, "", 0.08, suits > 0);
		add(all, Reason.WRONG_WORK, "", -0.12, suits < 0);
		add(all, Reason.GOOD_AT_WORK, "", 0.05, suits == 0 && skill > 0.5);
	}

	private static void people(List<Cause> all, Realm realm, Subject who) {
		Subject dearest = realm.subjects().stream().filter(other -> other != who && who.bonds().with(other.id()).isFriend())
				.max(Comparator.comparingDouble(other -> who.bonds().with(other.id()).warmth())).orElse(null);
		if (dearest != null) {
			Bond bond = who.bonds().with(dearest.id());
			all.add(new Cause(bond.isClose() ? Reason.CLOSE_FRIEND : Reason.FRIEND, dearest.name().given(), bond.isClose() ? 0.13 : 0.08));
		}
		@Nullable Quarrel quarrel = realm.quarrels().of(who.id()).orElse(null);
		if (quarrel != null) {
			realm.subject(quarrel.otherThan(who.id())).ifPresent(rival -> all.add(new Cause(Reason.QUARREL, rival.name().given(), -0.1)));
		}
	}

	private static void memories(List<Cause> all, Subject who, Realm realm) {
		who.memories().strongest(Memory.Kind.LOSS).filter(loss -> who.memories().grief() > 0.1)
				.ifPresent(loss -> all.add(new Cause(Reason.GRIEF, loss.detail(), -0.3 * who.memories().grief())));
		remembers(all, who, Memory.Kind.GRANTED, Reason.GRANTED, 0.14);
		remembers(all, who, Memory.Kind.PROMOTED, Reason.PROMOTED, 0.1);
		remembers(all, who, Memory.Kind.TREATED, Reason.TREATED, 0.08);
		remembers(all, who, Memory.Kind.FEASTED, Reason.FEAST, 0.12);
		remembers(all, who, Memory.Kind.WENT_HUNGRY, Reason.WENT_HUNGRY, -0.14);
		who.memories().strongest(Memory.Kind.HURT_BY, realm.ruler()).ifPresent(blow -> all.add(new Cause(Reason.STRUCK, "", -0.15 * blow.strength())));
	}

	/** Nobody likes all of them, and some mind more than others. */
	private static void decrees(List<Cause> all, Realm realm, Map<String, BuildingKind> kinds, Subject who) {
		boolean watch = Stewardship.postOf(realm, kinds, who).filter(Post::fights).isPresent();
		if (realm.inForce(Decree.CURFEW) && !watch) {
			boolean glad = is(who, "timid", "afraid_of_dark", "homebody");
			add(all, Reason.SAFE_NIGHTS, "", 0.06, glad);
			add(all, Reason.CURFEW, "", is(who, "night_owl", "stargazer", "talkative", "restless") ? -0.1 : -0.05, !glad);
		}
		if (realm.inForce(Decree.OPEN_GATES)) {
			add(all, Reason.STRANGERS, "", is(who, "wary", "timid", "solitary") ? -0.1 : -0.04, !is(who, "kind", "talkative"));
		}
		if (realm.inForce(Decree.SHARED_MEALS) && !watch) {
			boolean minds = is(who, "solitary", "wary");
			add(all, Reason.COMMON_TABLE, "", 0.05, !minds);
			add(all, Reason.CROWDED_TABLE, "", -0.07, minds);
		}
		add(all, Reason.TAXES, "", is(who, "loyal") ? -0.03 : -0.08, realm.inForce(Decree.TAXES) && !watch);
	}

	private static boolean is(Subject who, String... traits) {
		return Stream.of(traits).anyMatch(who.personality()::has);
	}

	private static void remembers(List<Cause> all, Subject who, Memory.Kind kind, Reason reason, double weight) {
		who.memories().strongest(kind).ifPresent(memory -> all.add(new Cause(reason, memory.detail(), weight * memory.strength())));
	}

	// ---- Everyone together

	/** The town as a whole, with what most of its people have in common. No names, since it is not about one of them. */
	public static Contentment ofAll(List<Contentment> people) {
		if (people.isEmpty()) {
			return new Contentment(ORDINARY, List.of());
		}
		var sums = new EnumMap<Reason, Double>(Reason.class);
		people.forEach(one -> one.reasons.forEach(cause -> sums.merge(cause.reason, cause.weight / people.size(), Double::sum)));
		double score = people.stream().mapToDouble(Contentment::score).average().orElse(ORDINARY);
		return new Contentment(score, sums.entrySet().stream().filter(sum -> Math.abs(sum.getValue()) >= WORTH_A_WORD / 2)
				.map(sum -> new Cause(sum.getKey(), "", sum.getValue())).sorted(Comparator.comparingDouble((Cause cause) -> Math.abs(cause.weight)).reversed()).toList());
	}
}
