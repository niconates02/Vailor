package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import org.jspecify.annotations.Nullable;

/** Runs to someone lying hurt and gets them back on their feet. */
final class HelpErrand extends Errand {
	private @Nullable Settler hurt;
	private boolean kneeling;

	HelpErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		hurt = who.seen() == null ? null : who.seen().hurt();
	}

	@Override
	Status tick() {
		if (hurt == null || hurt.isRemoved() || !hurt.isDown()) {
			return Status.DONE;
		}
		hurt.expects(who);
		who.getLookControl().setLookAt(hurt);
		if (who.distanceTo(hurt) > 2.2) {
			kneel(false);
			if (go(hurt.blockPosition(), 1.6, RUN) == Walk.Progress.STUCK) {
				// Someone else in need may still be within reach, so this is not a failure to help.
				who.givesUpOn(hurt, town);
				return Status.DONE;
			}
			return Status.RUNNING;
		}
		who.getNavigation().stop();
		kneel(true);
		return hurt.tendedBy(who, subject) ? Status.DONE : Status.RUNNING;
	}

	private void kneel(boolean down) {
		if (kneeling != down) {
			kneeling = down;
			who.posture(down ? Settler.Posture.KNEELING : Settler.Posture.UPRIGHT);
		}
	}

	@Override
	void stop() {
		kneel(false);
	}
}
