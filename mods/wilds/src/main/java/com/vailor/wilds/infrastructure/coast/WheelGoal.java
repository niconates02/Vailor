package com.vailor.wilds.infrastructure.coast;

import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Flies in rings at a steady height above the water and the land, high over the shore or just above the waves. */
final class WheelGoal extends Goal {
	private final CoastBird bird;
	private final double radius;
	private final double height;
	private final int every;
	private final int lasts;
	private final Supplier<@Nullable Vec3> around;
	private @Nullable Vec3 centre;
	private double angle;
	private double turn;
	private int left;

	/**
	 * @param every  ticks between two flights, on average
	 * @param around the middle of the ring, asked once for each flight
	 */
	WheelGoal(CoastBird bird, double radius, double height, int every, int lasts, Supplier<@Nullable Vec3> around) {
		this.bird = bird;
		this.radius = radius;
		this.height = height;
		this.every = every;
		this.lasts = lasts;
		this.around = around;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		return !bird.isBaby() && bird.isActiveNow() && !bird.isLeashed() && !bird.isPassenger() && !bird.isInLove() && bird.getTarget() == null;
	}

	@Override
	public boolean canUse() {
		if (!isFree() || !bird.stands() || !Shore.isUnderTheSky(bird) || bird.getRandom().nextInt(reducedTickDelay(every)) != 0) {
			return false;
		}
		centre = around.get();
		return centre != null;
	}

	@Override
	public void start() {
		left = lasts + bird.getRandom().nextInt(lasts);
		turn = bird.getRandom().nextBoolean() ? 1 : -1;
		if (centre != null) {
			angle = Mth.atan2(bird.getZ() - centre.z, bird.getX() - centre.x);
		}
		bird.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return centre != null && left > 0 && isFree();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (centre == null) {
			return;
		}
		double x = centre.x + Math.cos(angle) * radius;
		double z = centre.z + Math.sin(angle) * radius;
		if (Mth.square(x - bird.getX()) + Mth.square(z - bird.getZ()) < 9 || bird.horizontalCollision) {
			angle += 0.3 * turn;
		}
		// Above the ground here as well as there, so that dunes and trees are flown over.
		double top = Math.max(Shore.top(bird, bird.getX(), bird.getZ()), Shore.top(bird, x, z));
		bird.getMoveControl().setWantedPosition(x, top + height, z, 1);
		bird.getLookControl().setLookAt(x, top + height, z);
	}

	@Override
	public void stop() {
		centre = null;
	}
}
