package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps beds and posts in order: takes back what is gone and hands out what is free. Run whenever a
 * building or the people change.
 */
public final class Stewardship {
	/** Something that changed, for telling people about it. */
	public sealed interface Change {
		Subject who();
	}

	public record MovedIn(Subject who, Building home) implements Change {
	}

	public record LostBed(Subject who) implements Change {
	}

	public record TookPost(Subject who, Building at, String post) implements Change {
	}

	public record LostPost(Subject who, String post) implements Change {
	}

	private Stewardship() {
	}

	public static List<Change> settle(Realm realm, Map<String, BuildingKind> kinds, long now) {
		var changes = new ArrayList<Change>();
		takeBack(realm, kinds, now, changes);
		giveBeds(realm, kinds, now, changes);
		fillPosts(realm, kinds, changes);
		giveQuarters(realm, kinds, changes);
		giveBeds(realm, kinds, now, changes);
		return changes;
	}

	private static void takeBack(Realm realm, Map<String, BuildingKind> kinds, long now, List<Change> changes) {
		for (Subject subject : realm.subjects()) {
			if (subject.job() != null && postOf(realm, kinds, subject).isEmpty()) {
				String post = subject.job().post();
				subject.takeUp(null);
				changes.add(new LostPost(subject, post));
			}
			if (subject.bed() != null && hasBed(realm, subject.bed()) && !mayStay(realm, kinds, subject)) {
				// Quarters go with the post. Nobody is hurt by it if there is another bed.
				subject.moveInto(null);
			}
			if (subject.bed() != null && !hasBed(realm, subject.bed())) {
				subject.moveInto(null);
				subject.memories().add(Memory.Kind.LOST_BED, null, "", now, 1);
				changes.add(new LostBed(subject));
			}
		}
	}

	/** A building that is only lacking something keeps its people: they wait for it to be put right. */
	private static boolean hasBed(Realm realm, Subject.Bed bed) {
		return realm.building(bed.building()).filter(home -> home.survey().beds().contains(bed.spot())).isPresent();
	}

	private static boolean mayStay(Realm realm, Map<String, BuildingKind> kinds, Subject subject) {
		BuildingKind kind = realm.building(subject.bed().building()).map(home -> kinds.get(home.kind())).orElse(null);
		return kind == null || !kind.quarters() || subject.job() != null && subject.job().building().equals(subject.bed().building());
	}

	/** Those who serve somewhere with beds of its own move in there, and leave theirs to others. */
	private static void giveQuarters(Realm realm, Map<String, BuildingKind> kinds, List<Change> changes) {
		for (Subject subject : realm.subjects()) {
			Building at = subject.job() == null ? null : realm.building(subject.job().building()).orElse(null);
			if (at == null || !at.isSound() || !kinds.containsKey(at.kind()) || !kinds.get(at.kind()).quarters()
					|| subject.bed() != null && subject.bed().building().equals(at.id())) {
				continue;
			}
			at.survey().beds().stream().map(spot -> new Subject.Bed(at.id(), spot)).filter(bed -> realm.sleeperIn(bed).isEmpty()).findFirst().ifPresent(bed -> {
				realm.giveBed(subject, bed);
				changes.add(new MovedIn(subject, at));
			});
		}
	}

	/** The post someone holds, if it still exists. */
	public static Optional<Post> postOf(Realm realm, Map<String, BuildingKind> kinds, Subject subject) {
		Subject.Job job = subject.job();
		return job == null ? Optional.empty()
				: realm.building(job.building()).map(at -> kinds.get(at.kind())).flatMap(kind -> kind.post(job.post()));
	}

	private static void giveBeds(Realm realm, Map<String, BuildingKind> kinds, long now, List<Change> changes) {
		for (Subject subject : realm.subjects()) {
			if (subject.bed() == null) {
				freeBeds(realm, kinds).stream().findFirst().ifPresent(bed -> {
					realm.giveBed(subject, bed);
					Building home = realm.building(bed.building()).orElseThrow();
					subject.memories().add(Memory.Kind.GIVEN_BED, null, "", now, 0.5 + home.survey().comfort());
					changes.add(new MovedIn(subject, home));
				});
			}
		}
	}

	/** Beds nobody has in sound homes, the most comfortable first. */
	public static List<Subject.Bed> freeBeds(Realm realm, Map<String, BuildingKind> kinds) {
		return realm.buildings().stream()
				.filter(building -> building.isSound() && kinds.containsKey(building.kind()) && kinds.get(building.kind()).housing() && !kinds.get(building.kind()).quarters())
				.sorted(Comparator.comparingDouble((Building building) -> building.survey().comfort()).reversed())
				.flatMap(home -> home.survey().beds().stream().map(spot -> new Subject.Bed(home.id(), spot)))
				.filter(bed -> realm.sleeperIn(bed).isEmpty())
				.toList();
	}

	private static void fillPosts(Realm realm, Map<String, BuildingKind> kinds, List<Change> changes) {
		for (Building building : byPriority(realm, kinds)) {
			List<Post> posts = kinds.get(building.kind()).posts();
			int most = posts.stream().mapToInt(Post::places).max().orElse(0);
			// One of each before a second of any, so that a place with a day and a night watch has both.
			for (int each = 1; each <= most; each++) {
				for (Post post : posts) {
					if (realm.holders(building.id(), post.id()) >= Math.min(each, post.places())) {
						continue;
					}
					var best = realm.subjects().stream().filter(s -> s.job() == null && !s.isExcused() && !s.isDown())
							.max(Comparator.comparingDouble(s -> fitness(s, post)));
					if (best.isEmpty()) {
						return;
					}
					realm.givePost(best.get(), new Subject.Job(building.id(), post.id(), false), post.places());
					changes.add(new TookPost(best.get(), building, post.id()));
				}
			}
		}
	}

	private static List<Building> byPriority(Realm realm, Map<String, BuildingKind> kinds) {
		return realm.buildings().stream().filter(building -> building.isSound() && kinds.containsKey(building.kind()))
				.sorted(Comparator.comparingInt((Building building) -> kinds.get(building.kind()).priority())).toList();
	}

	/** How well a post would suit someone. */
	public static double fitness(Subject subject, Post post) {
		double fitness = subject.skills().at(post.id());
		for (String trait : subject.personality().traits()) {
			fitness += post.suits().contains(trait) ? 0.5 : post.unsuited().contains(trait) ? -0.5 : 0;
		}
		return fitness;
	}
}
