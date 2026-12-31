package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.drylife.Upland;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Runs from what frightens the herd, and of all ways out takes the one that leads up. */
final class FleeUphillGoal extends Goal {
	private static final int WAYS = 10;
	private final Bighorn animal;
	private final double speed;
	private final SoundEvent alarm;

	FleeUphillGoal(Bighorn animal, double speed, SoundEvent alarm) {
		this.animal = animal;
		this.speed = speed;
		this.alarm = alarm;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	private boolean shouldRun() {
		HerdMood mood = animal.bond().mood();
		return !animal.isTame() && (mood == HerdMood.FLEEING || mood == HerdMood.DEFENDING && animal.isBaby());
	}

	private boolean run() {
		Vec3 best = way();
		return best != null && animal.getNavigation().moveTo(best.x, best.y, best.z, speed);
	}

	private @Nullable Vec3 way() {
		Threat threat = animal.bond().threat();
		if (threat == null) {
			return DefaultRandomPos.getPos(animal, 14, 7);
		}
		Vec3 danger = new Vec3(threat.at().x(), threat.at().y(), threat.at().z());
		double now = animal.position().distanceTo(danger);
		Vec3 best = null;
		double most = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < WAYS; i++) {
			Vec3 there = DefaultRandomPos.getPosAway(animal, 16, 7, danger);
			double worth = there == null ? Double.NEGATIVE_INFINITY : Upland.worth(there.y - animal.getY(), now, there.distanceTo(danger));
			if (worth > most) {
				most = worth;
				best = there;
			}
		}
		return best;
	}

	@Override
	public boolean canUse() {
		return shouldRun() && run();
	}

	@Override
	public void start() {
		animal.setResting(false);
		// One or two voices, not a chorus.
		if (animal.getRandom().nextInt(3) == 0) {
			animal.makeSound(alarm);
		}
	}

	@Override
	public boolean canContinueToUse() {
		return shouldRun() && (!animal.getNavigation().isDone() || run());
	}

	@Override
	public void stop() {
		animal.getNavigation().stop();
	}
}
