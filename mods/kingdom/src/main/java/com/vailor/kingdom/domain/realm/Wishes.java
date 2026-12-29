package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Subject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/**
 * What people ask of their ruler: only what suits them, only what can be done, and never much at a
 * time. Whether it was done is seen in the world.
 */
public final class Wishes {
	/** What has to be looked up in the world. */
	public interface Site {
		int windows(Building home);

		boolean hasFlower(Building home, String flower);

		/** The colour of the bed at a place, or nothing if there is none. */
		String bedColour(Spot bed);

		/** Whether the tool someone works with has a name of its own, and which. Nothing if it has none. */
		String toolName(Subject who);
	}

	/** Flowers that grow in many places. */
	public static final List<String> FLOWERS = List.of("minecraft:dandelion", "minecraft:poppy", "minecraft:cornflower", "minecraft:oxeye_daisy",
			"minecraft:azure_bluet", "minecraft:pink_tulip", "minecraft:white_tulip");
	public static final List<String> COLOURS = List.of("red", "orange", "yellow", "green", "cyan", "blue", "purple", "white");

	private static final long DAY = 24000;
	private static final long SETTLES_IN_FOR = DAY / 2;
	private static final long CONTENT_FOR = 3 * DAY;
	/** After this they have got used to doing without. */
	private static final long GIVES_UP_AFTER = 8 * DAY;
	private static final int PEOPLE_PER_WISH = 7;
	private static final int WINDOWS_WANTED = 3;
	private static final double COSY = 0.75;
	private static final double COSIER_BY = 0.08;
	/** How much better another post must suit them. */
	private static final double SUITS_BETTER_BY = 0.5;

	private Wishes() {
	}

	/** One each, and few in the town, so that a request stays something special. */
	public static boolean mayAsk(Realm realm, Subject who, long now) {
		long open = realm.subjects().stream().filter(other -> other.wish() != null).count();
		return who.wish() == null && open < 1 + realm.population() / PEOPLE_PER_WISH && now - who.arrivedAt() >= SETTLES_IN_FOR
				&& (who.wishedAt() == 0 || now - who.wishedAt() >= CONTENT_FOR);
	}

	/** Something they would like and could have, or nothing. */
	public static Optional<Wish> think(Realm realm, Map<String, BuildingKind> kinds, Subject who, Site site, long now, RandomGenerator random) {
		List<Wish> wishes = possible(realm, kinds, who, site, now);
		return wishes.isEmpty() ? Optional.empty() : Optional.of(wishes.get(random.nextInt(wishes.size())));
	}

	static List<Wish> possible(Realm realm, Map<String, BuildingKind> kinds, Subject who, Site site, long now) {
		var wishes = new ArrayList<Wish>();
		Building home = home(realm, kinds, who);
		if (home != null) {
			int windows = site.windows(home);
			if (windows < WINDOWS_WANTED) {
				wishes.add(new Wish(Wish.Kind.WINDOW, "", home.id(), windows, now));
			}
			String flower = favourite(FLOWERS, who, 1);
			if (!home.survey().entrances().isEmpty() && !site.hasFlower(home, flower)) {
				wishes.add(new Wish(Wish.Kind.FLOWER, flower, home.id(), 0, now));
			}
			String colour = favourite(COLOURS, who, 2);
			if (!site.bedColour(who.bed().spot()).equals(colour)) {
				wishes.add(new Wish(Wish.Kind.BED, colour, null, 0, now));
			}
			if (home.survey().comfort() < COSY) {
				wishes.add(new Wish(Wish.Kind.COSIER, "", home.id(), home.survey().comfort(), now));
			}
			dearest(realm, kinds, who).filter(friend -> freeBedNear(realm, kinds, friend).isEmpty())
					.ifPresent(friend -> wishes.add(new Wish(Wish.Kind.MOVE_IN, friend.name().given(), friend.id(), 0, now)));
		}
		Optional<Post> post = Stewardship.postOf(realm, kinds, who);
		if (post.isPresent()) {
			betterPost(realm, kinds, who, post.get()).ifPresent(better -> wishes.add(new Wish(Wish.Kind.POST, better, null, 0, now)));
			if (!post.get().work().tool().isEmpty() && site.toolName(who).isEmpty()) {
				wishes.add(new Wish(Wish.Kind.NAMED_TOOL, "", null, 0, now));
			}
		}
		return wishes;
	}

	/** Always the same for the same person, though nobody knows before they ask. */
	private static String favourite(List<String> of, Subject who, int salt) {
		long mixed = (who.personality().seed() + salt) * 0x9E3779B97F4A7C15L;
		return of.get((int) Math.floorMod(mixed >>> 17, (long) of.size()));
	}

	/** An ordinary home. Quarters are not theirs to change. */
	private static @Nullable Building home(Realm realm, Map<String, BuildingKind> kinds, Subject who) {
		return realm.homeOf(who).filter(Building::isSound).filter(home -> kinds.containsKey(home.kind()) && !kinds.get(home.kind()).quarters()).orElse(null);
	}

	/** A friend who feels the same, and lives in another house. */
	private static Optional<Subject> dearest(Realm realm, Map<String, BuildingKind> kinds, Subject who) {
		return realm.subjects().stream().filter(other -> other != who && who.bonds().with(other.id()).isFriend() && other.bonds().with(who.id()).isFriend())
				.filter(other -> home(realm, kinds, other) != null && !other.bed().building().equals(who.bed().building()))
				.max(Comparator.comparingDouble(other -> who.bonds().with(other.id()).warmth()));
	}

	/** A bed nobody has in someone's house. */
	public static Optional<Subject.Bed> freeBedNear(Realm realm, Map<String, BuildingKind> kinds, Subject friend) {
		return friend.bed() == null ? Optional.empty()
				: Stewardship.freeBeds(realm, kinds).stream().filter(bed -> bed.building().equals(friend.bed().building())).findFirst();
	}

	private static Optional<String> betterPost(Realm realm, Map<String, BuildingKind> kinds, Subject who, Post now) {
		return realm.buildings().stream().filter(place -> place.isSound() && kinds.containsKey(place.kind()))
				.flatMap(place -> kinds.get(place.kind()).posts().stream().filter(post -> realm.holders(place.id(), post.id()) < post.places()))
				.filter(post -> !post.id().equals(now.id()) && Stewardship.fitness(who, post) - who.skills().at(post.id())
						>= Stewardship.fitness(who, now) - who.skills().at(now.id()) + SUITS_BETTER_BY)
				.max(Comparator.comparingDouble(post -> Stewardship.fitness(who, post))).map(Post::id);
	}

	/** Whether they have what they asked for now, whoever saw to it. */
	public static boolean isGranted(Realm realm, Map<String, BuildingKind> kinds, Subject who, Wish wish, Site site) {
		Building about = realm.building(wish.about()).orElse(null);
		return switch (wish.kind()) {
			case WINDOW -> about != null && site.windows(about) > wish.had();
			case FLOWER -> about != null && site.hasFlower(about, wish.what());
			case BED -> who.bed() != null && site.bedColour(who.bed().spot()).equals(wish.what());
			case COSIER -> about != null && about.survey().comfort() >= wish.had() + COSIER_BY;
			case MOVE_IN -> realm.subject(wish.about()).filter(friend -> friend.bed() != null && who.bed() != null
					&& friend.bed().building().equals(who.bed().building())).isPresent();
			case POST -> Stewardship.postOf(realm, kinds, who).filter(post -> post.id().equals(wish.what())).isPresent();
			case NAMED_TOOL -> !site.toolName(who).isEmpty();
		};
	}

	/** Whether there is no longer any sense in it. */
	public static boolean isMoot(Realm realm, Map<String, BuildingKind> kinds, Subject who, Wish wish, long now) {
		return now - wish.since() > GIVES_UP_AFTER || switch (wish.kind()) {
			case WINDOW, FLOWER, COSIER -> who.bed() == null || !who.bed().building().equals(wish.about());
			case BED -> false;
			case MOVE_IN -> realm.subject(wish.about()).filter(friend -> friend.bed() != null).isEmpty() || realm.quarrels().between(who.id(), wish.about()).isPresent();
			case POST -> realm.buildings().stream().noneMatch(place -> kinds.containsKey(place.kind()) && kinds.get(place.kind()).post(wish.what()).isPresent());
			case NAMED_TOOL -> Stewardship.postOf(realm, kinds, who).filter(post -> !post.work().tool().isEmpty()).isEmpty();
		};
	}
}
