package com.vailor.stonewake.infrastructure.base;

import com.vailor.core.game.Footing;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Walks behind its owner. Heavy as it is it falls back, and then it is suddenly there again, as pets are. */
public final class FollowOwnerGoal extends Goal {
	private static final double LOST_FROM = 16;
	private static final int TRIES = 10;
	private static final int PATH_EVERY = 10;

	/**
	 * @param setsOutAt how far its owner gets before it moves
	 * @param stopsAt how close it comes
	 * @param walks times its own speed
	 * @param hurries the same once it is {@code hurriesFrom} away
	 */
	public record Pace(double setsOutAt, double stopsAt, double hurriesFrom, double walks, double hurries) {
		public static final Pace HEAVY = new Pace(6, 3, 9, 1.2, 1.6);
	}

	private final Golem golem;
	private @Nullable LivingEntity owner;
	private int nextPathIn;

	public FollowOwnerGoal(Golem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		owner = golem.order() == Order.FOLLOW && golem.isFree() ? golem.ownerHere() : null;
		return owner != null && golem.distanceTo(owner) > golem.pace().setsOutAt();
	}

	@Override
	public boolean canContinueToUse() {
		return owner != null && golem.order() == Order.FOLLOW && golem.isFree() && golem.ownerHere() == owner && golem.distanceTo(owner) > golem.pace().stopsAt();
	}

	@Override
	public void start() {
		nextPathIn = 0;
	}

	@Override
	public void stop() {
		owner = null;
		golem.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (owner == null) {
			return;
		}
		golem.getLookControl().setLookAt(owner, 10, golem.getMaxHeadXRot());
		if (--nextPathIn > 0) {
			return;
		}
		nextPathIn = adjustedTickDelay(PATH_EVERY);
		double away = golem.distanceTo(owner);
		if (away < LOST_FROM || !catchUp((ServerLevel) golem.level(), owner)) {
			golem.getNavigation().moveTo(owner, away > golem.pace().hurriesFrom() ? golem.pace().hurries() : golem.pace().walks());
		}
	}

	private boolean catchUp(ServerLevel level, LivingEntity owner) {
		var dice = golem.getRandom();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = owner.blockPosition().offset(dice.nextInt(7) - 3, dice.nextInt(3) - 1, dice.nextInt(7) - 3);
			Vec3 feet = Footing.feet(level, pos);
			if (feet == null || pos.closerToCenterThan(owner.position(), 1.5) || !level.getFluidState(pos).isEmpty() || level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock
					|| !Footing.isSafe(level, pos) || !level.noCollision(golem, golem.getBoundingBox().move(feet.subtract(golem.position())))) {
				continue;
			}
			return GolemsComeAlong.GOLEMS.take(golem, level, feet) != null;
		}
		return false;
	}
}
