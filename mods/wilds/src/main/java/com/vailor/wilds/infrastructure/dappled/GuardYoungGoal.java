package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Neck out, wings wide and hissing at whoever comes near the goslings. Who stays gets bitten. */
final class GuardYoungGoal extends Goal {
	private static final int LOOKS_EVERY = 10;
	private static final double SEES_YOUNG = 10;
	private static final double TOO_CLOSE = 5;
	private static final double LETS_GO_BEYOND = 8;
	private static final int HISSES_FOR = 40;
	private static final int BITES_EVERY = 25;
	private final Goose goose;
	private @Nullable LivingEntity threat;
	private int ticks;
	private int untilBite;

	GuardYoungGoal(Goose goose) {
		this.goose = goose;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean minds(LivingEntity someone) {
		return someone instanceof Player player ? EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isHolding(goose::isFood)
				: someone.is(Goose.THREATS);
	}

	@Override
	public boolean canUse() {
		if (goose.isBaby() || goose.isFlying() || goose.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		threat = goose.level().getEntitiesOfClass(Goose.class, goose.getBoundingBox().inflate(SEES_YOUNG, 4, SEES_YOUNG), Goose::isBaby).stream()
				.flatMap(young -> goose.level().getEntitiesOfClass(LivingEntity.class, young.getBoundingBox().inflate(TOO_CLOSE, 3, TOO_CLOSE),
						one -> one.isAlive() && minds(one)).stream())
				.min(Comparator.comparingDouble(goose::distanceToSqr)).orElse(null);
		return threat != null;
	}

	@Override
	public boolean canContinueToUse() {
		return threat != null && threat.isAlive() && minds(threat) && goose.distanceTo(threat) < LETS_GO_BEYOND;
	}

	@Override
	public void start() {
		ticks = 0;
		untilBite = 0;
		goose.setResting(false);
		goose.getNavigation().stop();
		goose.makeSound(Goose.HISS);
		Gestures.set(goose, Gestures.THREAT, true);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (threat == null) {
			return;
		}
		goose.getLookControl().setLookAt(threat, 30, 30);
		if (++ticks < HISSES_FOR) {
			return;
		}
		if (ticks % 50 == 0) {
			goose.makeSound(Goose.HISS);
		}
		if (ticks % 8 == 0) {
			goose.getNavigation().moveTo(threat, 1.4);
		}
		if (--untilBite <= 0 && goose.isWithinMeleeAttackRange(threat)) {
			untilBite = BITES_EVERY;
			goose.swingForAttack(InteractionHand.MAIN_HAND);
			goose.doHurtTarget((ServerLevel) goose.level(), threat);
		}
	}

	@Override
	public void stop() {
		threat = null;
		goose.getNavigation().stop();
		Gestures.set(goose, Gestures.THREAT, false);
	}
}
