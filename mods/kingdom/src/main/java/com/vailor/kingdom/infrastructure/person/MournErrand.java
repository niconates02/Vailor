package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;

/** Stands by the hearth for a while, thinking of someone who is gone. */
final class MournErrand extends Errand {
	private int standing;

	MournErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		if (standing == 0 && go(town.hearth(), 3, STROLL) == Walk.Progress.WALKING) {
			return Status.RUNNING;
		}
		if (standing++ % 400 == 0) {
			who.say("grief", null);
		}
		// Eyes on the ground before the fire.
		who.getLookControl().setLookAt(town.hearth().getX() + 0.5, town.hearth().getY() - 0.5, town.hearth().getZ() + 0.5);
		return standing < 1600 ? Status.RUNNING : Status.DONE;
	}
}
