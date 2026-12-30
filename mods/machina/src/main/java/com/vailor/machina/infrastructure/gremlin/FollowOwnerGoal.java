package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.Footing;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Trots behind its owner, and is suddenly there again if it falls too far back, as pets are. */
final class FollowOwnerGoal extends Goal {
	private static final double SETS_OUT_AT = 6;
	private static final double STOPS_AT = 3;
	private static final double LOST_FROM = 14;
	private static final int TRIES = 10;
	private static final int PATH_EVERY = 10;

	private final Gremlin gremlin;
	private @Nullable LivingEntity owner;
	private int nextPathIn;

	FollowOwnerGoal(Gremlin gremlin) {
		this.gremlin = gremlin;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		owner = ownerToFollow();
		return owner != null && gremlin.distanceTo(owner) > SETS_OUT_AT;
	}

	@Override
	public boolean canContinueToUse() {
		return owner != null && ownerToFollow() == owner && gremlin.distanceTo(owner) > STOPS_AT;
	}

	private @Nullable LivingEntity ownerToFollow() {
		LivingEntity somebody = gremlin.isFollowing() && gremlin.isFree() ? gremlin.getOwner() : null;
		return somebody != null && somebody.level() == gremlin.level() && somebody.isAlive() && !somebody.isSpectator() ? somebody : null;
	}

	@Override
	public void start() {
		nextPathIn = 0;
	}

	@Override
	public void stop() {
		owner = null;
		gremlin.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (owner == null) {
			return;
		}
		gremlin.getLookControl().setLookAt(owner, 10, gremlin.getMaxHeadXRot());
		if (--nextPathIn > 0) {
			return;
		}
		nextPathIn = adjustedTickDelay(PATH_EVERY);
		if (gremlin.distanceTo(owner) < LOST_FROM || !catchUp((ServerLevel) gremlin.level(), owner)) {
			gremlin.getNavigation().moveTo(owner, 1.2);
		}
	}

	private boolean catchUp(ServerLevel level, LivingEntity owner) {
		var dice = gremlin.getRandom();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = owner.blockPosition().offset(dice.nextInt(7) - 3, dice.nextInt(3) - 1, dice.nextInt(7) - 3);
			Vec3 feet = Footing.feet(level, pos);
			if (feet != null && !pos.closerToCenterThan(owner.position(), 1.5) && level.getFluidState(pos).isEmpty() && Footing.isSafe(level, pos)
					&& level.noCollision(gremlin, gremlin.getBoundingBox().move(feet.subtract(gremlin.position())))) {
				return GremlinsComeAlong.GREMLINS.take(gremlin, level, feet) != null;
			}
		}
		return false;
	}
}
