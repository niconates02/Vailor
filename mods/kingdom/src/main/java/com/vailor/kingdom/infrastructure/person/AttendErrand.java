package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Work a data pack added that has no behaviour of its own: they are there, and busy themselves. */
final class AttendErrand extends Errand {
	private @Nullable BlockPos to;
	private boolean there;
	private int lingers;

	AttendErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		to = who.workplace(town, subject).flatMap(this::spotIn).orElse(null);
		lingers = 100 + who.random().nextInt(200);
	}

	@Override
	boolean isUnderWay() {
		return there;
	}

	@Override
	Status tick() {
		if (to == null) {
			return Status.FAILED;
		}
		switch (go(to, 1, WALK)) {
			case WALKING -> {
			}
			case STUCK -> {
				return Status.FAILED;
			}
			case THERE -> {
				there = true;
				lookAbout();
				if (--lingers <= 0) {
					start();
				}
			}
		}
		return Status.RUNNING;
	}
}
