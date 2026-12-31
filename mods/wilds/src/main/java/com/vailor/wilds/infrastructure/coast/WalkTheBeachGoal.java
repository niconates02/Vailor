package com.vailor.wilds.infrastructure.coast;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A few steps along the sand, on foot. Its flying legs would hop over every block. Strays walk back to the others. */
final class WalkTheBeachGoal extends Goal {
	private static final int TRIES = 6;
	private static final int LONGEST = 140;
	private static final double LOOSE = 5;
	private static final double SEES = 20;
	private final CoastBird bird;
	private final double speed;
	private final int every;
	private @Nullable Vec3 to;
	private int left;

	WalkTheBeachGoal(CoastBird bird, double speed, int every) {
		this.bird = bird;
		this.speed = speed;
		this.every = every;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (!bird.stands() || bird.isLeashed() || bird.getRandom().nextInt(reducedTickDelay(every)) != 0) {
			return false;
		}
		CoastBird friend = bird.level().getEntitiesOfClass(CoastBird.class, bird.getBoundingBox().inflate(SEES, 4, SEES),
						other -> other != bird && other.getType() == bird.getType() && other.stands())
				.stream().min(Comparator.comparingDouble(bird::distanceToSqr)).orElse(null);
		boolean stray = friend != null && bird.distanceTo(friend) > LOOSE;
		for (int i = 0; i < TRIES; i++) {
			double angle = stray ? Math.atan2(friend.getZ() - bird.getZ(), friend.getX() - bird.getX()) + bird.getRandom().nextGaussian() * 0.5
					: bird.getRandom().nextDouble() * 2 * Math.PI;
			Vec3 spot = walk(angle, 2 + bird.getRandom().nextInt(5));
			if (spot != null) {
				to = spot;
				return true;
			}
		}
		return false;
	}

	/** As far that way as there is dry ground with no more than a step up or down, or null if that is nowhere. */
	private @Nullable Vec3 walk(double angle, int steps) {
		BlockPos ground = bird.blockPosition().below();
		Vec3 reached = null;
		for (int step = 1; step <= steps; step++) {
			Vec3 at = bird.position().add(Math.cos(angle) * step, 0, Math.sin(angle) * step);
			BlockPos next = BlockPos.containing(at.x, ground.getY(), at.z);
			next = Shore.isDry(bird.level(), next) ? next : Shore.isDry(bird.level(), next.above()) ? next.above() : next.below();
			if (!Shore.isDry(bird.level(), next) || !bird.isWithinHome(next)) {
				break;
			}
			ground = next;
			reached = step < 2 ? null : new Vec3(at.x, next.getY() + 1, at.z);
		}
		return reached;
	}

	@Override
	public void start() {
		left = LONGEST;
		bird.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return to != null && left > 0 && !bird.isInWater() && Math.hypot(to.x - bird.getX(), to.z - bird.getZ()) > 0.4;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (to != null) {
			// Pressed a little to the ground, so that it steps instead of floating.
			bird.getMoveControl().setWantedPosition(to.x, Math.min(to.y, bird.getY()) - 0.2, to.z, speed);
			bird.getLookControl().setLookAt(to.x, to.y + bird.getEyeHeight(), to.z);
		}
	}

	@Override
	public void stop() {
		to = null;
	}
}
