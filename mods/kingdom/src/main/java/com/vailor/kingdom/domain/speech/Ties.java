package com.vailor.kingdom.domain.speech;

import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Bonds;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.domain.realm.Realm;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.jspecify.annotations.Nullable;

/**
 * The people someone has on their mind, and why.
 *
 * @param friend one of their friends, not always the same
 * @param close whether they are the closest of friends
 * @param liked what did most for it, if that is known
 * @param rival who they have fallen out with
 * @param quarrel what about
 * @param torn two of their friends who have fallen out with each other
 */
public record Ties(@Nullable Subject friend, boolean close, @Nullable Deed liked, @Nullable Subject rival, @Nullable Quarrel quarrel, List<Subject> torn) {
	private static final Ties NONE = new Ties(null, false, null, null, null, List.of());

	public static Ties of(Realm realm, Subject who, RandomGenerator random) {
		if (realm.population() < 2) {
			return NONE;
		}
		Bonds bonds = who.bonds();
		var friends = new ArrayList<Subject>();
		Subject friend = null;
		double best = 0;
		for (Subject other : realm.subjects()) {
			Bond bond = bonds.with(other.id());
			if (other != who && bond.isFriend()) {
				friends.add(other);
				double comesToMind = bond.warmth() * (0.3 + random.nextDouble());
				if (comesToMind > best) {
					best = comesToMind;
					friend = other;
				}
			}
		}
		Quarrel quarrel = realm.quarrels().of(who.id()).orElse(null);
		Optional<Subject> rival = quarrel == null ? Optional.empty() : realm.subject(quarrel.otherThan(who.id()));
		List<Subject> torn = realm.quarrels().open().stream().map(each -> friends.stream().filter(one -> each.has(one.id())).toList())
				.filter(both -> both.size() == 2).findFirst().orElse(List.of());
		return new Ties(friend, friend != null && bonds.with(friend.id()).isClose(), friend == null ? null : bonds.why(friend.id()).orElse(null),
				rival.orElse(null), rival.isPresent() ? quarrel : null, torn);
	}

	/** Facts such as {@code friend.shared_meal} and {@code rival.taste}, and the names to go with them. */
	void add(Facts facts, Subject who) {
		if (friend != null) {
			facts.add("friend").add("friend.close", close).word("friend", friend.name().given());
			facts.add(liked == null ? "friend.somehow" : "friend." + liked.key());
			facts.add("friend.lives_here", who.bed() != null && friend.bed() != null && who.bed().building().equals(friend.bed().building()));
		}
		if (rival != null && quarrel != null) {
			facts.add("rival").add("rival." + quarrel.over().key()).word("rival", rival.name().given()).word("over", quarrel.about());
			// Only one of the two has something to complain about. The other sees it differently.
			facts.add("wronged", quarrel.one().equals(who.id())).add("blamed", !quarrel.one().equals(who.id()));
		}
		if (torn.size() == 2) {
			facts.add("torn").word("one", torn.getFirst().name().given()).word("two", torn.getLast().name().given());
		}
	}
}
