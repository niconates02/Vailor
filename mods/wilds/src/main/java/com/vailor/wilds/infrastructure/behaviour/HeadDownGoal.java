package com.vailor.wilds.infrastructure.behaviour;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.ai.goal.Goal;

/** Now and then puts its head to the ground, to graze, root or sniff, and holds it there a while. */
public final class HeadDownGoal extends Goal {
	private final WildAnimal animal;
	private final int every;
	private final int lasts;
	private final BooleanSupplier when;
	private final Runnable found;
	private int left;

	/**
	 * @param every ticks between two times, on average
	 * @param when  whether it may, also asked while its head is down
	 * @param found what happens as it lifts its head, unless it was disturbed
	 */
	public HeadDownGoal(WildAnimal animal, int every, int lasts, BooleanSupplier when, Runnable found) {
		this.animal = animal;
		this.every = every;
		this.lasts = lasts;
		this.when = when;
		this.found = found;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		return animal.getTarget() == null && !animal.isVehicle() && when.getAsBoolean();
	}

	@Override
	public boolean canUse() {
		return animal.getRandom().nextInt(reducedTickDelay(every)) == 0 && isFree();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && isFree();
	}

	@Override
	public void start() {
		left = adjustedTickDelay(lasts);
		animal.getNavigation().stop();
		Gestures.set(animal, Gestures.LOW, true);
	}

	@Override
	public void tick() {
		if (--left == 0) {
			found.run();
		}
	}

	@Override
	public void stop() {
		Gestures.set(animal, Gestures.LOW, false);
	}
}
