package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.LurkIntent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turns the lurk's intent into movement. Makes no decisions of its own. */
final class LurkGoal extends Goal {
	private static final double CREEP = 0.3;
	private static final double CLOSE = 1;
	private static final double RETREAT = 1.1;
	/** Of its speed in water, this much is left on land. */
	private static final double ON_LAND = 0.4;
	private static final int TICKS_BETWEEN_PATHS = 10;
	private static final int TRIES_FOR_WATER = 24;
	private static final int FLEES_WITHIN = 12;

	private final Undermire mob;
	private int nextPathIn;
	private @Nullable Vec3 refuge;

	LurkGoal(Undermire mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return mob.intent() != LurkIntent.LIE_STILL;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nextPathIn = 0;
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
		refuge = null;
	}

	@Override
	public void tick() {
		nextPathIn--;
		if (mob.intent() != LurkIntent.GO_UNDER) {
			refuge = null;
		}
		switch (mob.intent()) {
			case LIE_STILL, LISTEN, GATHER, SLAM -> mob.getNavigation().stop();
			case REAR_UP -> {
				mob.getNavigation().stop();
				mob.lurk().target().ifPresent(mob::turnTowards);
			}
			case CREEP -> goToNoise(CREEP);
			case CLOSE_IN -> goToNoise(CLOSE);
			case GO_UNDER -> goUnder();
		}
	}

	private void goToNoise(double speed) {
		mob.lurk().target().map(Undermire::point).ifPresent(point -> goTo(point, speed));
	}

	private void goTo(Vec3 point, double speed) {
		double pace = mob.isInWater() ? speed : speed * ON_LAND;
		if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(point.x, point.y, point.z, pace);
		}
		if (mob.getNavigation().isDone()) {
			// No path gets it any closer, so it pushes on straight ahead through mud and shallows.
			mob.getMoveControl().setWantedPosition(point.x, mob.getY(), point.z, pace);
		}
	}

	/** Lies low where it is if that is water and nothing is wrong with it; otherwise it finds better water. */
	private void goUnder() {
		if (mob.isInWater() && !mob.isDriven()) {
			mob.getNavigation().stop();
			refuge = null;
			return;
		}
		// In the water near enough will do. On land it has to get all the way there.
		if (refuge == null || mob.position().subtract(refuge).horizontalDistance() < (mob.isInWater() ? 2 : 0.2)) {
			refuge = findRefuge();
		}
		if (refuge != null) {
			goTo(refuge, RETREAT);
		}
	}

	/** Water off protected ground: the nearest when it is stranded, the furthest when it is driven off. */
	private @Nullable Vec3 findRefuge() {
		Vec3 best = null;
		for (int i = 0; i < TRIES_FOR_WATER; i++) {
			BlockPos water = waterNear(mob.blockPosition().offset(within(FLEES_WITHIN), 3, within(FLEES_WITHIN)));
			if (water == null || CoreMod.sanctuaries().protects(Positions.of(mob.level(), water))) {
				continue;
			}
			Vec3 place = middleOf(water);
			boolean nearer = best == null || mob.distanceToSqr(place) < mob.distanceToSqr(best);
			if (best == null || nearer != mob.isInWater()) {
				best = place;
			}
		}
		return best;
	}

	/** It is wider than a block: at the very edge of the water it would come to rest on the bank. */
	private Vec3 middleOf(BlockPos water) {
		Vec3 sum = Vec3.ZERO;
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(water.offset(-1, 0, -1), water.offset(1, 0, 1))) {
			if (mob.level().getFluidState(pos).is(FluidTags.WATER)) {
				sum = sum.add(Vec3.atBottomCenterOf(pos));
				count++;
			}
		}
		return sum.scale(1.0 / count);
	}

	private int within(int blocks) {
		return mob.getRandom().nextInt(2 * blocks + 1) - blocks;
	}

	private @Nullable BlockPos waterNear(BlockPos top) {
		for (int down = 0; down <= 6; down++) {
			if (mob.level().getFluidState(top.below(down)).is(FluidTags.WATER)) {
				return top.below(down);
			}
		}
		return null;
	}
}
