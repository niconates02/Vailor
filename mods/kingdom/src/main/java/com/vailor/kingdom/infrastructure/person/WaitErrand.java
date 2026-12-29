package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;

/** Stands where they were told to. */
final class WaitErrand extends Errand {
	WaitErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		if (subject.waitingAt() == null) {
			return Status.DONE;
		}
		if (go(Settler.pos(subject.waitingAt()), 1.5, WALK) != Walk.Progress.WALKING) {
			lookAbout();
		}
		return Status.RUNNING;
	}
}
