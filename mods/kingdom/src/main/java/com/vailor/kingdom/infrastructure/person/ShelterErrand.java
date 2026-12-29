package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Stays in at home, moving about a little. */
final class ShelterErrand extends Errand {
	private @Nullable BlockPos to;
	private int lingers;

	ShelterErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		Optional<Building> in = town.realm().homeOf(subject);
		if (in.isEmpty() && town.realm().defence().isAlarmed()) {
			// Any door will do.
			in = town.realm().buildings().stream().filter(building -> building.isSound() && !building.survey().entrances().isEmpty())
					.min(Comparator.comparingDouble(building -> Settler.pos(building.charter()).distSqr(who.blockPosition())));
		}
		to = in.flatMap(this::spotIn).orElse(null);
		lingers = 200 + who.random().nextInt(300);
	}

	@Override
	Status tick() {
		if (to == null) {
			return Status.FAILED;
		}
		return switch (go(to, 0.9, town.realm().defence().isAlarmed() ? RUN : WALK)) {
			case WALKING -> Status.RUNNING;
			case STUCK -> Status.FAILED;
			case THERE -> {
				lookAbout();
				if (--lingers <= 0) {
					start();
				}
				yield Status.RUNNING;
			}
		};
	}
}
