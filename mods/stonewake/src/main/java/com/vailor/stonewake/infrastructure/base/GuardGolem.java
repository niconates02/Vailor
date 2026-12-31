package com.vailor.stonewake.infrastructure.base;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A golem that protects others. {@link WatchGoal} finds it an enemy, {@link StrikeGoal} goes there and hits. */
public abstract class GuardGolem extends Golem {
	private static final byte ATTACKS = 4;
	private static final int SWING_TICKS = 10;
	private static final double PUSHES_CREEPERS = 1.6;
	protected static final double WARDS_WITHIN = 12;

	private int swingTicks;
	private int nextBlow;

	protected GuardGolem(EntityType<? extends GuardGolem> type, Level level) {
		super(type, level);
	}

	@Override
	protected void addWork() {
		goalSelector.addGoal(LAST_WORK, new StandAsideGoal(this));
	}

	// ---- Its rounds

	/** It walks about all of the ground it guards. */
	@Override
	public int staysWithin() {
		return (int) WARDS_WITHIN;
	}

	@Override
	public int strollsAsFarAs() {
		return 9;
	}

	@Override
	public int strollsEvery() {
		return 80;
	}

	// ---- Whom it protects, and from whom

	/** Whether an attack on this one is its business. */
	protected abstract boolean isGuarded(LivingEntity one);

	/** How far from the middle of what it guards it goes for an enemy. */
	protected abstract double goes();

	protected abstract SoundEvent swingSound();

	/** Ticks from one blow to the next. Asked while it is still being made. */
	protected int blowEvery() {
		return 20;
	}

	/** Whether it keeps its distance from creepers, and lets them be unless they are after somebody. */
	protected boolean fearsCreepers() {
		return true;
	}

	/** Around its owner, its home, or itself. */
	private Vec3 middle() {
		LivingEntity owner = order() == Order.FOLLOW ? ownerHere() : null;
		return owner != null ? owner.position() : order() == Order.HOME ? Vec3.atBottomCenterOf(home()) : position();
	}

	protected boolean goesAsFarAs(Mob one) {
		return one.position().closerThan(middle(), goes());
	}

	/** Whether its owner is fighting with that one. Only enemies count here: its owner may have reasons to hit a cow. */
	protected boolean isOwnersEnemy(Mob one) {
		LivingEntity owner = order() == Order.FOLLOW && one instanceof Enemy ? ownerHere() : null;
		return owner != null && WatchGoal.hasJustHit(owner, one);
	}

	/** Whoever it should keep a creeper away from. */
	public @Nullable LivingEntity wardNear(Creeper creeper) {
		return order() == Order.FOLLOW ? ownerHere() : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WARDS_WITHIN), one -> one != this && one.isAlive() && isGuarded(one))
				.stream().min((a, b) -> Double.compare(a.distanceToSqr(creeper), b.distanceToSqr(creeper))).orElse(null);
	}

	// ---- Blows

	/** Whether its arm is on its way down. */
	public final boolean isSwinging() {
		return swingTicks > 0;
	}

	/** From 10, as it begins, down to 0. */
	public final int swingTicks() {
		return swingTicks;
	}

	/** Whether enough time has passed since its last blow. */
	public final boolean canStrike() {
		return tickCount >= nextBlow;
	}

	@Override
	public void handleEntityEvent(@EntityEvent.Value byte id) {
		if (id == ATTACKS) {
			swingTicks = SWING_TICKS;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (swingTicks > 0) {
			swingTicks--;
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		swingTicks = SWING_TICKS;
		nextBlow = tickCount + blowEvery();
		level.broadcastEntityEvent(this, ATTACKS);
		playSound(swingSound(), 1, getVoicePitch());
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof Creeper creeper && creeper.isAlive()) {
			pushAway(creeper);
		}
		return hit;
	}

	/** Away from whoever it guards, and far enough that the fuse goes out. */
	private void pushAway(Creeper creeper) {
		LivingEntity ward = wardNear(creeper);
		Vec3 away = creeper.position().subtract((ward == null || ward.distanceTo(creeper) > WARDS_WITHIN ? this : ward).position()).multiply(1, 0, 1).normalize();
		creeper.setDeltaMovement(away.scale(PUSHES_CREEPERS).add(0, 0.4, 0));
		creeper.syncVelocity = true;
	}
}
