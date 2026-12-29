package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Walks up to someone for a talk, or stands still for someone who has come for one. */
final class TalkErrand extends Errand {
	private @Nullable Conversation conversation;
	private boolean begun;

	TalkErrand(Settler who, Town town, Subject subject, @Nullable Conversation joined) {
		super(who, town, subject);
		conversation = joined;
	}

	@Override
	void start() {
		if (conversation != null) {
			return;
		}
		List<Settler> company = who.seen() == null ? List.of() : who.seen().company().stream()
				.filter(other -> other.conversation() == null && other.isFreeToTalkTo(who) && Together.areSpeaking(town, who, other)).toList();
		Settler toMakeUpWith = Together.toMakeUpWith(town, subject).orElse(null);
		// Mostly friends, but not always the same one.
		company.stream().max(Comparator.comparingDouble(other -> other == toMakeUpWith ? 9 : subject.bonds().with(other.subjectId()).warmth() + who.random().nextDouble()))
				.ifPresent(other -> {
					conversation = new Conversation(who, other);
					who.conversation(conversation);
					other.joinIn(conversation);
				});
	}

	@Override
	boolean isUnderWay() {
		return begun;
	}

	@Override
	Status tick() {
		if (conversation == null) {
			return Status.FAILED;
		}
		if (conversation.isOver()) {
			return begun ? Status.DONE : Status.FAILED;
		}
		Settler other = conversation.other(who);
		who.getLookControl().setLookAt(other);
		if (conversation.isTogether()) {
			begun = true;
			who.getNavigation().stop();
		} else if (conversation.isLedBy(who) && go(other.blockPosition(), 2.2, WALK) == Walk.Progress.STUCK) {
			return Status.FAILED;
		}
		if (conversation.isLedBy(who)) {
			conversation.tick();
		}
		return Status.RUNNING;
	}

	@Override
	void stop() {
		if (conversation != null) {
			conversation.end();
		}
	}
}
