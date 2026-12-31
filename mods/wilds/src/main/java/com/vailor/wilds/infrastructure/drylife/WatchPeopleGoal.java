package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.drylife.Wariness;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sees somebody far off, stands and looks for a while, then trots away. */
final class WatchPeopleGoal extends Goal {
	private static final int LOOKS_EVERY = 20;
	private static final int LONGEST = 120;
	private static final int SHORTEST = 60;
	private static final int RESTS_FOR = 400;
	private final WildDog dog;
	private @Nullable Player someone;
	private int left;
	private int restsUntil;

	WatchPeopleGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (dog.tickCount < restsUntil || dog.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || !dog.isActiveNow()) {
			return false;
		}
		someone = dog.level().getNearestPlayer(dog, Wariness.SEES);
		return someone != null && dog.wariness(someone) == Wariness.WATCHES && Noticing.notices(dog, someone, Wariness.SEES)
				&& dog.hasLineOfSight(someone);
	}

	@Override
	public void start() {
		left = adjustedTickDelay(SHORTEST + dog.getRandom().nextInt(LONGEST - SHORTEST));
		dog.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return someone != null && someone.isAlive() && (left > 0 ? dog.wariness(someone) == Wariness.WATCHES : !dog.getNavigation().isDone());
	}

	@Override
	public void tick() {
		if (someone == null) {
			return;
		}
		if (left > 0) {
			dog.getLookControl().setLookAt(someone, 30, 30);
			if (--left == 0) {
				Vec3 away = DefaultRandomPos.getPosAway(dog, 14, 6, someone.position());
				if (away != null) {
					dog.getNavigation().moveTo(away.x, away.y, away.z, 1);
				}
			}
		}
	}

	@Override
	public void stop() {
		someone = null;
		restsUntil = dog.tickCount + RESTS_FOR;
		dog.getNavigation().stop();
	}
}
