package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.pets.Trees;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Up the bark head first when somebody comes near, for the night, or just so. Comes down head first too. */
final class ClimbTrunk extends Goal {
	private static final double SHY_OF = 7;
	private static final double SAFE_BEYOND = 11;
	private static final int LOOKS_ROUND_EVERY = 5;
	private static final int CLIMBS_EVERY = 500;
	private static final int GOES_TO_BED_EVERY = 80;
	private static final int LONGEST_WALK = 160;
	private static final int LONGEST_CLIMB = 200;
	private static final int TRIES_AGAIN_AFTER = 60;
	private static final double SPEED = 0.18;
	private final Squirrel squirrel;
	private Trees.@Nullable Climb way;
	private Direction trunk = Direction.NORTH;
	private double height;
	private boolean startled;
	private boolean goesDown;
	private boolean done;
	private int walked;
	private int climbed;
	private int stays;
	private int notBefore;

	ClimbTrunk(Squirrel squirrel) {
		this.squirrel = squirrel;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** Somebody near who neither creeps nor brings food. */
	private boolean isSomebodyWithin(double range) {
		Player player = squirrel.level().getNearestPlayer(squirrel, range);
		return player != null && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isCrouching()
				&& !player.isHolding(squirrel::isFood) && Noticing.notices(squirrel, player, range);
	}

	private boolean once(int every) {
		return squirrel.getRandom().nextInt(reducedTickDelay(every)) == 0;
	}

	@Override
	public boolean canUse() {
		if (squirrel.isLeashed() || squirrel.isInLove() || squirrel.tickCount < notBefore) {
			return false;
		}
		startled = once(LOOKS_ROUND_EVERY) && isSomebodyWithin(SHY_OF);
		if (!startled && !once(squirrel.isActiveNow() ? CLIMBS_EVERY : GOES_TO_BED_EVERY)) {
			return false;
		}
		way = Trees.climbNear(squirrel.level(), squirrel.blockPosition(), 8, 2).orElse(null);
		if (way == null) {
			notBefore = squirrel.tickCount + TRIES_AGAIN_AFTER;
			return false;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (isLog(way.top().getY(), side)) {
				trunk = side;
			}
		}
		chooseSide();
		return true;
	}

	/** Any side it can climb as high as the one it found, but out of sight of whoever scared it. */
	private void chooseSide() {
		BlockPos log = way.foot().relative(trunk);
		int high = way.top().getY() - way.foot().getY();
		Player player = startled ? squirrel.level().getNearestPlayer(squirrel, SHY_OF) : null;
		double best = Double.NEGATIVE_INFINITY;
		for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(squirrel.getRandom())) {
			BlockPos foot = log.relative(side);
			double worth = player == null ? 0 : player.distanceToSqr(Vec3.atBottomCenterOf(foot));
			if (worth > best && isFree(foot, high)) {
				best = worth;
				way = new Trees.Climb(foot, foot.above(high));
				trunk = side.getOpposite();
			}
		}
	}

	private boolean isFree(BlockPos foot, int high) {
		for (int up = 0; up <= high; up++) {
			if (!squirrel.level().isEmptyBlock(foot.above(up))) {
				return false;
			}
		}
		return !squirrel.level().isEmptyBlock(foot.below());
	}

	private boolean isLog(int y, Direction side) {
		return squirrel.level().getBlockState(way.foot().atY(y).relative(side)).is(BlockTags.LOGS);
	}

	@Override
	public void start() {
		int highest = way.top().getY() - way.foot().getY();
		height = way.foot().getY() + (startled ? highest : 1 + squirrel.getRandom().nextInt(highest));
		goesDown = false;
		done = false;
		walked = 0;
		climbed = 0;
		stays = 100 + squirrel.getRandom().nextInt(240);
	}

	@Override
	public boolean canContinueToUse() {
		return !done;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	/** Where its feet go: flat against the bark. */
	private Vec3 hold(double y) {
		double out = 0.5 - squirrel.getBbWidth() / 2 - 0.01;
		return new Vec3(way.foot().getX() + 0.5 + trunk.getStepX() * out, y, way.foot().getZ() + 0.5 + trunk.getStepZ() * out);
	}

	@Override
	public void tick() {
		Vec3 foot = Vec3.atBottomCenterOf(way.foot());
		if (!squirrel.isClimbing()) {
			if (Math.hypot(foot.x - squirrel.getX(), foot.z - squirrel.getZ()) > 0.6 || squirrel.getY() < foot.y - 0.6) {
				squirrel.walkRightTo(foot, startled ? 1.7 : 1.1);
				done = ++walked > LONGEST_WALK;
				if (done) {
					notBefore = squirrel.tickCount + TRIES_AGAIN_AFTER;
				}
				return;
			}
			squirrel.getNavigation().stop();
		}
		if (!isLog(Math.max(way.foot().getY() + 1, squirrel.blockPosition().getY()), trunk)) {
			done = true;
			return;
		}
		Vec3 to = hold(goesDown ? foot.y : height).subtract(squirrel.position());
		boolean there = Math.abs(to.y) < 0.05;
		Gestures.set(squirrel, goesDown ? Gestures.HIGH : Gestures.LOW, false);
		Gestures.set(squirrel, goesDown ? Gestures.LOW : Gestures.HIGH, true);
		squirrel.setDeltaMovement(to.length() > SPEED ? to.normalize().scale(SPEED) : to);
		squirrel.resetFallDistance();
		squirrel.faceTrunk(trunk);
		if (!there) {
			done = ++climbed > LONGEST_CLIMB;
		} else if (goesDown) {
			done = true;
		} else {
			squirrel.setResting(!squirrel.isActiveNow());
			if (--stays <= 0 && stays % 10 == 0 && squirrel.isActiveNow() && !isSomebodyWithin(SAFE_BEYOND)) {
				squirrel.setResting(false);
				goesDown = true;
				climbed = 0;
			}
		}
	}

	@Override
	public void stop() {
		squirrel.setResting(false);
		Gestures.set(squirrel, Gestures.HIGH, false);
		Gestures.set(squirrel, Gestures.LOW, false);
		squirrel.getNavigation().stop();
	}
}
