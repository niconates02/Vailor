package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Rapport;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Quarrel;
import com.vailor.kingdom.domain.realm.Quarrels;
import com.vailor.kingdom.infrastructure.realm.Town;
import org.jspecify.annotations.Nullable;

/** Two people taking turns to speak: a chat, or what has to be said between them. */
final class Conversation {
	/** What kind of talk it is. The key names what is said in it. */
	private enum Sort {
		CHAT("chat", 0), QUARREL("quarrel", 4), MAKING_UP("make_up", 3), PUTTING_IN_A_WORD("mediate", 3);

		private final String key;
		private final int turns;

		Sort(String key, int turns) {
			this.key = key;
			this.turns = turns;
		}
	}

	private static final int PAUSE = 25;
	/** After waiting this long for others to finish, a nod does instead of words. */
	private static final int WAITS_FOR_QUIET = 160;
	private static final double GOOD_FROM = 0.03;

	private final Settler first;
	private final Settler second;
	private int turns;
	private int turn;
	private int wait;
	private int waited;
	private boolean over;
	private Sort sort = Sort.CHAT;
	private Settler opens;
	private @Nullable Quarrel quarrel;

	Conversation(Settler first, Settler second) {
		this.first = first;
		this.second = second;
		this.opens = first;
		this.turns = 4 + first.random().nextInt(5);
	}

	boolean has(Settler who) {
		return who == first || who == second;
	}

	Settler other(Settler than) {
		return than == first ? second : first;
	}

	boolean isOver() {
		return over;
	}

	boolean isTogether() {
		return first.distanceTo(second) < 3.2 && Math.abs(first.getY() - second.getY()) < 1.5;
	}

	/** Runs once a tick, by the one who began it. */
	void tick() {
		if (over || !isTogether() || first.isSpeaking() || second.isSpeaking() || --wait > 0) {
			return;
		}
		if (turn == 0 && waited == 0) {
			settleOnATopic();
		}
		if (turn >= turns) {
			finish();
			return;
		}
		Settler speaker = turn % 2 == 0 ? opens : other(opens);
		if (!speaker.hasQuiet() && ++waited < WAITS_FOR_QUIET) {
			return;
		}
		waited = 0;
		Settler listener = other(speaker);
		listener.subject().ifPresent(heard -> speaker.say(sort.key + (turn == 0 ? "_open" : "_reply"), heard));
		if (sort == Sort.QUARREL) {
			speaker.fume();
		}
		turn++;
		wait = PAUSE;
	}

	/** Something between them comes first, then something between one of them and a friend of the other's. */
	private void settleOnATopic() {
		Town town = first.town().orElse(null);
		Subject one = first.subject().orElse(null), two = second.subject().orElse(null);
		if (town == null || one == null || two == null) {
			return;
		}
		quarrel = Together.between(town, first, second).orElse(null);
		if (quarrel != null) {
			begin(Sort.MAKING_UP, first);
		} else if (speaksUp(town, first, one, two) || speaksUp(town, second, two, one)) {
			Together.fallOut(town, first, second, quarrel);
		} else if (canPutInAWord(town, one, two)) {
			begin(Sort.PUTTING_IN_A_WORD, first);
		} else if (canPutInAWord(town, two, one)) {
			begin(Sort.PUTTING_IN_A_WORD, second);
		}
	}

	private void begin(Sort what, Settler speaksFirst) {
		sort = what;
		turns = what.turns;
		opens = speaksFirst;
	}

	private boolean speaksUp(Town town, Settler speaker, Subject wronged, Subject other) {
		quarrel = town.realm().quarrels().speakUp(wronged, other, Together.temper(wronged), town.realm().population(), town.now(), speaker.random().nextDouble()).orElse(null);
		if (quarrel == null) {
			return false;
		}
		begin(Sort.QUARREL, speaker);
		return true;
	}

	/** Only a friend may, who has nothing against the other one either. */
	private static boolean canPutInAWord(Town town, Subject friend, Subject quarrelling) {
		Quarrel theirs = town.realm().quarrels().of(quarrelling.id()).orElse(null);
		return theirs != null && !Together.isReady(town, theirs) && friend.bonds().with(quarrelling.id()).isFriend()
				&& !friend.bonds().with(theirs.otherThan(quarrelling.id())).isDisliked();
	}

	private void finish() {
		first.town().ifPresent(town -> first.subject().ifPresent(one -> second.subject().ifPresent(two -> {
			switch (sort) {
				case CHAT -> {
					double accord = Rapport.talk(one.personality(), two.personality());
					boolean news = part(town, one, two, accord) | part(town, two, one, accord);
					if (news) {
						Together.befriended(town, first, second);
					}
				}
				case QUARREL -> {
				}
				case MAKING_UP -> Together.makeUp(town, first, second, quarrel);
				case PUTTING_IN_A_WORD -> {
					Quarrels quarrels = town.realm().quarrels();
					quarrels.talkedRound(other(opens).subjectId());
					Together.share(town, first, second, Deed.BROUGHT_TOGETHER, 1);
				}
			}
		})));
		end();
	}

	/** @return whether they have become fond of them just now */
	private static boolean part(Town town, Subject one, Subject other, double accord) {
		var before = one.bonds().with(other.id());
		one.bonds().met(other.id(), accord, Together.temper(one));
		one.bonds().remember(other.id(), Deed.GOOD_TALK, Math.max(0, accord));
		var now = one.bonds().with(other.id());
		if (accord > GOOD_FROM && now.warmth() > before.warmth()) {
			one.memories().add(Memory.Kind.GOOD_TALK, other.id(), other.name().given(), town.now(), 1);
		}
		return !before.isFriend() && now.isFriend();
	}

	/** Also called when one of them is called away. */
	void end() {
		over = true;
		if (first.conversation() == this) {
			first.conversation(null);
		}
		if (second.conversation() == this) {
			second.conversation(null);
		}
	}

	boolean isLedBy(Settler who) {
		return who == first;
	}
}
