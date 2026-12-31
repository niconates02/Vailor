package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Stands, lifts its nose and calls, of itself or in answer. */
final class CallGoal extends Goal {
	private static final int LIFTS_HEAD = 8;
	private static final int LASTS = 56;
	private final WildDog dog;
	private int ticks;

	CallGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return dog.isDueToAnswer() || dog.getRandom().nextInt(reducedTickDelay(dog.callsEvery())) == 0 && dog.mayBeginCall();
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < LASTS && dog.getTarget() == null && dog.getLastHurtByMobTimestamp() < dog.tickCount - ticks;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		if (dog.isDueToAnswer()) {
			dog.hasAnswered();
		} else {
			dog.beginChorus();
		}
		dog.getNavigation().stop();
		Gestures.set(dog, Gestures.HIGH, true);
	}

	@Override
	public void tick() {
		if (++ticks == LIFTS_HEAD) {
			dog.raiseVoice();
		}
	}

	@Override
	public void stop() {
		Gestures.set(dog, Gestures.HIGH, false);
	}
}
