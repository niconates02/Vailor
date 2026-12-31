package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Trick;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Does one trick from beginning to end, before whoever it is meant for. Whatever it was at waits so long. */
final class Perform extends Goal {
	/** Ticks after which a trick that could not begin is forgotten. */
	private static final int FORGOTTEN_AFTER = 40;
	/** The moment of a bark at which its mouth is open. */
	private static final int FIRST_BARK = 3;
	private final Dog dog;
	private @Nullable Trick asked;
	private @Nullable Entity before;
	private int askedAt;
	private int ticks;

	Perform(Dog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Replaces one it has not begun. */
	void ask(Trick trick, Entity audience) {
		if (!isPerforming()) {
			asked = trick;
			before = audience;
			askedAt = dog.tickCount;
		}
	}

	boolean isPerforming() {
		return dog.act().trick() != null;
	}

	@Override
	public boolean canUse() {
		if (asked != null && dog.tickCount - askedAt > FORGOTTEN_AFTER) {
			asked = null;
		}
		return asked != null && !dog.isPassenger() && !dog.isInWater() && dog.onGround();
	}

	@Override
	public boolean canContinueToUse() {
		return asked != null && ticks < asked.ticks() && !dog.isInWater();
	}

	@Override
	public void start() {
		ticks = 0;
		dog.getNavigation().stop();
		if (asked != null) {
			dog.act(Dog.Act.of(asked));
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (before != null) {
			dog.getLookControl().setLookAt(before, 30, 30);
			if (asked != Trick.ROLL_OVER) {
				dog.setYRot(Mth.rotateIfNecessary(dog.yHeadRot, dog.getYRot(), 20));
			}
		}
		if (asked == Trick.SPEAK && ticks % Trick.BARKS_EVERY == FIRST_BARK) {
			dog.makeSound(dog.voice());
		}
		ticks++;
	}

	@Override
	public void stop() {
		asked = null;
		before = null;
		dog.act(Dog.Act.NONE);
	}
}
