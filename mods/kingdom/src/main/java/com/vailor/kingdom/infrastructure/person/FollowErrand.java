package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Goes where the ruler goes. Like a pet, they are never left far behind. */
final class FollowErrand extends Errand {
	private static final double CLOSE = 3.5;
	private static final double HURRIES_FROM = 8;
	private static final double LEFT_BEHIND = 18;
	private static final int REMARKS_EVERY = 20 * 45;

	private int untilPath;
	private int walked;

	FollowErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		ServerPlayer ruler = town.ruler();
		if (ruler == null || ruler.level() != who.level()) {
			return Status.DONE;
		}
		double distance = who.distanceTo(ruler);
		who.getLookControl().setLookAt(ruler);
		if (distance > LEFT_BEHIND) {
			joinUp(who, ruler);
		} else if (distance > CLOSE) {
			if (--untilPath <= 0) {
				untilPath = 10;
				who.getNavigation().moveTo(ruler, (distance > HURRIES_FROM ? RUN : WALK) * Math.max(1, who.pace()));
			}
		} else {
			who.getNavigation().stop();
		}
		if (++walked % REMARKS_EVERY == 0) {
			who.say("on_the_way", null);
		}
		return Status.RUNNING;
	}

	/** Puts them down beside the ruler, if there is room and firm ground. */
	static void joinUp(Settler who, ServerPlayer ruler) {
		if (ruler.isSpectator()) {
			return;
		}
		ServerLevel level = ruler.level();
		for (int i = 0; i < 10; i++) {
			BlockPos at = ruler.blockPosition().offset(who.random().nextInt(7) - 3, who.random().nextInt(3) - 1, who.random().nextInt(7) - 3);
			if (Places.canStand(level, at)) {
				if (level == who.level()) {
					who.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, who.getYRot(), who.getXRot());
					who.getNavigation().stop();
				} else {
					who.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), who.getYRot(), who.getXRot(), false);
				}
				return;
			}
		}
	}
}
