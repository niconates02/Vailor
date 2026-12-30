package com.vailor.stonewake.infrastructure.base;

import com.vailor.core.game.Footing;
import com.vailor.stonewake.domain.Footwork;
import com.vailor.stonewake.domain.Footwork.Spot;
import com.vailor.stonewake.domain.Order;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Its owner stands still and has it right before their eyes: it steps aside, beside or behind them. It does so once. After
 * that it stays, also if they turn to look at it, until they have gone some way.
 */
final class StandAsideGoal extends Goal {
	private static final int AFTER = 25;
	private static final int TAKES_AT_MOST = 80;
	private static final int STEPS_AT_MOST = 14;
	private static final double STANDS_STILL = 0.02;
	/** So far its owner goes before it thinks about its place again. */
	private static final double GOES_ON = 3;
	private static final double FAR_ENOUGH = 3;
	private static final double PAST = 1.2;
	private static final double WALKS = 1.1;

	private final GuardGolem golem;
	private @Nullable Vec3 ownerWas;
	/** Where its owner was when it had found its place. */
	private @Nullable Vec3 settled;
	private int since;
	private int until;

	StandAsideGoal(GuardGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	private @Nullable LivingEntity owner() {
		return golem.order() == Order.FOLLOW && golem.isFree() && golem.getTarget() == null ? golem.ownerHere() : null;
	}

	@Override
	public boolean canUse() {
		LivingEntity owner = owner();
		if (owner == null) {
			settled = null;
			ownerWas = null;
			return false;
		}
		Vec3 is = owner.position();
		if (settled != null && settled.closerThan(is, GOES_ON)) {
			return false;
		}
		settled = null;
		if (ownerWas == null || !ownerWas.closerThan(is, STANDS_STILL) || !golem.getNavigation().isDone()) {
			since = golem.tickCount;
		}
		ownerWas = is;
		double away = golem.distanceTo(owner);
		if (golem.tickCount - since < AFTER || away > golem.pace().setsOutAt()) {
			return false;
		}
		settled = is;
		Vec3 view = Vec3.directionFromRotation(0, owner.getYHeadRot());
		Spot eyes = new Spot(is.x, is.z), look = new Spot(view.x, view.z), stands = new Spot(golem.getX(), golem.getZ());
		if (!Footwork.isInView(eyes, look, stands)) {
			return false;
		}
		Path way = way(owner, Footwork.besideOrBehind(eyes, look, stands));
		if (way == null && away < FAR_ENOUGH) {
			way = way(owner, List.of(Footwork.back(eyes, stands)));
		}
		return way != null && golem.getNavigation().moveTo(way, WALKS);
	}

	/** To the first of these places it can get to, and not past its owner's toes. */
	private @Nullable Path way(LivingEntity owner, List<Spot> places) {
		ServerLevel level = (ServerLevel) golem.level();
		for (Spot place : places) {
			BlockPos column = BlockPos.containing(place.x(), owner.getY() + 0.1, place.z());
			for (BlockPos pos : List.of(column, column.below(), column.above())) {
				Vec3 feet = Footing.feet(level, pos);
				if (feet == null || !level.getFluidState(pos).isEmpty() || !Footing.isSafe(level, pos) || !level.noCollision(golem, golem.getBoundingBox().move(feet.subtract(golem.position())))) {
					continue;
				}
				Path path = golem.getNavigation().createPath(pos, 0);
				if (path != null && path.canReach() && path.getNodeCount() <= STEPS_AT_MOST && !comesClose(path, owner)) {
					return path;
				}
			}
		}
		return null;
	}

	private static boolean comesClose(Path path, LivingEntity owner) {
		for (int i = 1; i < path.getNodeCount(); i++) {
			if (Vec3.atBottomCenterOf(path.getNodePos(i)).subtract(owner.position()).horizontalDistance() < PAST) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void start() {
		until = golem.tickCount + TAKES_AT_MOST;
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity owner = owner();
		return owner != null && settled != null && settled.closerThan(owner.position(), GOES_ON) && golem.tickCount < until && !golem.getNavigation().isDone();
	}

	@Override
	public void stop() {
		golem.getNavigation().stop();
	}
}
