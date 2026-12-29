package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;

/** Someone new walks in from the road, stops by the hearth and looks the place over. */
final class ArriveErrand extends Errand {
	private static final int LOOKS_AROUND_FOR = 160;

	private int looking;
	private boolean greeted;

	ArriveErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		if (looking == 0 && go(town.hearth(), 3.5, WALK) == Walk.Progress.WALKING) {
			return Status.RUNNING;
		}
		if (looking++ % 10 == 0 && !greeted) {
			greeted = who.say("arrival", null);
		}
		if (looking % 40 == 0) {
			double angle = looking / 40 * Math.PI / 2;
			who.gazeAt(who.getX() + Math.cos(angle) * 8, who.getEyeY() + 0.5, who.getZ() + Math.sin(angle) * 8, 40);
		}
		return looking < LOOKS_AROUND_FOR ? Status.RUNNING : Status.DONE;
	}
}
