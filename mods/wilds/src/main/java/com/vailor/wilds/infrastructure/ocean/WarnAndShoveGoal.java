package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.ocean.Warning;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Rears up and bellows at someone who comes too close. If they stay, it throws its whole weight at them. */
final class WarnAndShoveGoal extends Goal {
	private static final int LETS_BE_FOR = 120;
	private static final double SHOVE = 1.5;
	private static final double REACH = 1.2;
	private final Walrus walrus;
	private final Warning warning;
	private @Nullable Player intruder;
	private int ticks;
	private long quietUntil;
	private boolean done;

	WarnAndShoveGoal(Walrus walrus, Warning warning) {
		this.walrus = walrus;
		this.warning = warning;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (walrus.level().getGameTime() < quietUntil || walrus.isBaby() || walrus.isInWater() || walrus.isFriendly()
				|| walrus.isCalm() || walrus.getTarget() != null) {
			return false;
		}
		intruder = walrus.level().getNearestPlayer(walrus.getX(), walrus.getY(), walrus.getZ(), warning.within(),
				e -> e instanceof Player player && isIntruder(player)
						&& warning.minds(walrus.distanceTo(player), player.isShiftKeyDown())
						&& Noticing.notices(walrus, player, warning.within()));
		return intruder != null && walrus.hasLineOfSight(intruder);
	}

	private boolean isIntruder(Player player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator() && !player.isHolding(walrus::isFood);
	}

	@Override
	public boolean canContinueToUse() {
		return !done && intruder != null && isIntruder(intruder) && !walrus.isFriendly()
				&& warning.after(ticks, walrus.distanceTo(intruder)) != Warning.Step.LET_BE;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		done = false;
		walrus.getNavigation().stop();
		walrus.setStance(Stance.WARNING);
		walrus.bellow();
	}

	@Override
	public void tick() {
		ticks++;
		walrus.getLookControl().setLookAt(intruder, 30, 30);
		if (warning.after(ticks, walrus.distanceTo(intruder)) != Warning.Step.STRIKE) {
			return;
		}
		walrus.setStance(Stance.NONE);
		if (walrus.getBoundingBox().inflate(REACH, 0.3, REACH).intersects(intruder.getBoundingBox())) {
			walrus.swingForAttack(InteractionHand.MAIN_HAND);
			if (walrus.doHurtTarget((ServerLevel) walrus.level(), intruder)) {
				Waters.shove(walrus, intruder, 4, SHOVE);
			}
			done = true;
		} else if (ticks % 5 == 0) {
			walrus.getNavigation().moveTo(intruder, 2);
		}
	}

	@Override
	public void stop() {
		walrus.setStance(Stance.NONE);
		walrus.getNavigation().stop();
		quietUntil = walrus.level().getGameTime() + LETS_BE_FOR;
		intruder = null;
	}
}
