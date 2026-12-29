package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Walks back to the realm. When there is no way on foot and nobody is looking, they turn up there. */
final class ReturnErrand extends Errand {
	private static final double SEEN_WITHIN = 32;

	ReturnErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		ServerLevel home = town.level();
		if (home == null) {
			return Status.FAILED;
		}
		if (home != who.level()) {
			return turnUp(home);
		}
		return switch (go(town.hearth(), 5, WALK)) {
			case WALKING -> Status.RUNNING;
			case THERE -> Status.DONE;
			case STUCK -> turnUp(home);
		};
	}

	private Status turnUp(ServerLevel home) {
		BlockPos hearth = town.hearth();
		if (level().getNearestPlayer(who, SEEN_WITHIN) != null || !Spots.isLoaded(home, hearth)) {
			return Status.FAILED;
		}
		BlockPos at = Places.standingNear(home, hearth).orElse(hearth.above());
		who.teleportTo(home, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), who.getYRot(), 0, false);
		return Status.DONE;
	}
}
