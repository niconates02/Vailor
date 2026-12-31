package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.domain.Order;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Chooses whom to fight: whoever is after somebody it guards, or has just hit them. Not every monster says whom it is after,
 * and such a one is only known by its first blow.
 */
public final class WatchGoal extends Goal {
	private static final int LOOKS_EVERY = 10;
	private static final double SEES = 20;
	private static final double UP_AND_DOWN = 8;
	private static final int REMEMBERS_FOR = 100;

	private final GuardGolem golem;
	private @Nullable Mob threat;
	private int nextLook;

	public WatchGoal(GuardGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	private boolean isOnGuard() {
		return golem.order() != Order.REST && golem.isFree();
	}

	/** On its rounds it keeps an eye on the other end of its ground as well. */
	private AABB around() {
		AABB here = golem.getBoundingBox();
		return (golem.order() == Order.HOME ? here.minmax(new AABB(golem.home())) : here).inflate(SEES, UP_AND_DOWN, SEES);
	}

	@Override
	public boolean canUse() {
		if (!isOnGuard() || golem.tickCount < nextLook) {
			return false;
		}
		nextLook = golem.tickCount + LOOKS_EVERY;
		AABB around = around();
		Set<LivingEntity> attackers = golem.level().getEntitiesOfClass(LivingEntity.class, around, one -> one.isAlive() && golem.isGuarded(one)).stream()
				.map(WatchGoal::hasJustHitThem).filter(Objects::nonNull).collect(Collectors.toSet());
		threat = golem.level().getEntitiesOfClass(Mob.class, around, one -> golem.goesAsFarAs(one) && isThreat(one, attackers)).stream()
				.min(Comparator.comparingDouble(golem::distanceToSqr)).orElse(null);
		return threat != null;
	}

	@Override
	public boolean canContinueToUse() {
		// One it has begun with it does not let go, except a creeper that has lost interest.
		return threat != null && threat == golem.getTarget() && threat.isAlive() && isOnGuard() && golem.goesAsFarAs(threat) && golem.canAttack(threat)
				&& (!shies(threat) || isThreat(threat, Set.of()));
	}

	@Override
	public void start() {
		golem.setTarget(threat);
	}

	@Override
	public void stop() {
		if (golem.getTarget() == threat) {
			golem.setTarget(null);
		}
		threat = null;
	}

	private boolean shies(Mob one) {
		return one instanceof Creeper && golem.fearsCreepers();
	}

	private boolean isThreat(Mob one, Set<LivingEntity> attackers) {
		if (!one.isAlive() || Peace.isFriend(one) || !golem.canAttack(one)) {
			return false;
		}
		LivingEntity after = one.getTarget();
		if (after != null && golem.isGuarded(after)) {
			return true;
		}
		if (shies(one)) {
			return false;
		}
		return attackers.contains(one) || golem.isOwnersEnemy(one);
	}

	/** Whether somebody hit a creature a moment ago. */
	public static boolean hasJustHit(LivingEntity who, Mob one) {
		return who.getLastHurtMob() == one && who.tickCount - who.getLastHurtMobTimestamp() < REMEMBERS_FOR;
	}

	/** Who hit somebody a moment ago. The game remembers it also if a shield took the blow. */
	private static @Nullable LivingEntity hasJustHitThem(LivingEntity who) {
		return who.tickCount - who.getLastHurtByMobTimestamp() < REMEMBERS_FOR ? who.getLastHurtByMob() : null;
	}
}
