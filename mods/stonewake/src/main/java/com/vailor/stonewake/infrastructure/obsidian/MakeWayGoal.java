package com.vailor.stonewake.infrastructure.obsidian;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.Footwork;
import com.vailor.stonewake.domain.Footwork.Spot;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** Its owner turns around in a tunnel and comes back: it goes past them and is behind them again. */
final class MakeWayGoal extends Goal {
	private static final int TAKES_AT_MOST = 40;
	private static final double HURRIES = 1.5;

	private final ObsidianGolem golem;
	private @Nullable Spot behind;
	private int until;

	MakeWayGoal(ObsidianGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		LivingEntity owner = golem.order() == Order.FOLLOW && golem.isFree() && golem.getTarget() == null ? golem.ownerHere() : null;
		if (owner == null || !Footwork.isInTheWay(ObsidianGolem.spot(owner), golem.ownersStep(), ObsidianGolem.spot(golem))) {
			return false;
		}
		behind = Footwork.behind(ObsidianGolem.spot(owner), golem.ownersStep());
		return golem.getNavigation().moveTo(behind.x(), owner.getY(), behind.z(), HURRIES);
	}

	@Override
	public void start() {
		until = golem.tickCount + TAKES_AT_MOST;
	}

	@Override
	public boolean canContinueToUse() {
		return golem.tickCount < until && !golem.getNavigation().isDone() && golem.order() == Order.FOLLOW && golem.isFree() && golem.getTarget() == null;
	}
}
