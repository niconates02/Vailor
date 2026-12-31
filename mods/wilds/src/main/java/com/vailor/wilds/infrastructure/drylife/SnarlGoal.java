package com.vailor.wilds.infrastructure.drylife;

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

/** All of them together snarl at whoever comes near the pups. A rival that stays is bitten once, people never. */
final class SnarlGoal extends Goal {
	private static final int LOOKS_EVERY = 10;
	private static final double SEES_PUPS = 12;
	private static final double TOO_CLOSE = 6;
	private static final double LETS_GO_BEYOND = 11;
	private static final double JOINS_WITHIN = 14;
	private static final int WARNS_FOR = 40;
	private static final int LASTS = 100;
	private static final int RESTS_FOR = 200;
	private final WildDog dog;
	private int ticks;
	private int restsUntil;
	private boolean overPups;

	SnarlGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean minds(LivingEntity someone) {
		return someone.isAlive() && (someone instanceof Player player
				? EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isHolding(dog::isFood) : someone.is(WildDog.SNARLED_AT));
	}

	private @Nullable LivingEntity near(LivingEntity one, boolean alsoPeople) {
		return one.level().getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(TOO_CLOSE, 3, TOO_CLOSE),
						someone -> minds(someone) && (alsoPeople || !(someone instanceof Player)))
				.stream().min(Comparator.comparingDouble(one::distanceToSqr)).orElse(null);
	}

	private @Nullable LivingEntity intruder() {
		for (WildDog pup : dog.level().getEntitiesOfClass(dog.getClass(), dog.getBoundingBox().inflate(SEES_PUPS, 4, SEES_PUPS), WildDog::isBaby)) {
			LivingEntity near = near(pup, true);
			if (near != null) {
				return near;
			}
		}
		return dog.disputesGround() && dog.isActiveNow() ? near(dog, false) : null;
	}

	@Override
	public boolean canUse() {
		if (dog.isBaby() || dog.tickCount < restsUntil) {
			return false;
		}
		if (dog.snarlsAt() == null) {
			if (dog.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
				return false;
			}
			LivingEntity someone = intruder();
			if (someone == null || !dog.hasLineOfSight(someone)) {
				return false;
			}
			dog.setSnarlsAt(someone);
			dog.company(JOINS_WITHIN).stream().filter(other -> !other.isBaby()).forEach(other -> other.setSnarlsAt(someone));
		}
		return canContinueToUse();
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity someone = dog.snarlsAt();
		if (someone != null && minds(someone) && dog.distanceTo(someone) < LETS_GO_BEYOND && ticks < LASTS) {
			return true;
		}
		dog.setSnarlsAt(null);
		return false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		overPups = dog.hasPupsNear();
		dog.setResting(false);
		dog.getNavigation().stop();
		dog.makeSound(dog.snarl());
		Gestures.set(dog, Gestures.THREAT, true);
	}

	@Override
	public void tick() {
		LivingEntity someone = dog.snarlsAt();
		if (someone == null) {
			return;
		}
		dog.getLookControl().setLookAt(someone, 30, 30);
		if (++ticks % 45 == 0) {
			dog.makeSound(dog.snarl());
		}
		if (ticks < WARNS_FOR || !overPups || someone instanceof Player || dog.distanceTo(someone) > TOO_CLOSE + 2) {
			return;
		}
		if (ticks % 8 == 0) {
			dog.getNavigation().moveTo(someone, 1.4);
		}
		if (dog.isWithinMeleeAttackRange(someone) && dog.canAttack(someone)) {
			dog.swingForAttack(InteractionHand.MAIN_HAND);
			dog.doHurtTarget((ServerLevel) dog.level(), someone);
			ticks = LASTS;
		}
	}

	@Override
	public void stop() {
		dog.setSnarlsAt(null);
		restsUntil = dog.tickCount + RESTS_FOR;
		// Else it could never begin again.
		ticks = 0;
		dog.getNavigation().stop();
		Gestures.set(dog, Gestures.THREAT, false);
	}
}
