package com.vailor.stonewake.infrastructure.mossy;

import com.vailor.stonewake.domain.mossy.Vigor;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Goes to whoever is hurt and lays its hands on them. */
final class HealGoal extends Goal {
	private static final int LOOKS_EVERY = 20;
	private static final int PATH_EVERY = 10;
	/** An arm's length of air between the two bodies, whatever their sizes, and a little more before it lets go again. */
	private static final double TOUCHES_WITHIN = 1.2;
	private static final double LETS_GO_BEYOND = 1.7;
	private static final double UP_OR_DOWN = 1;
	/** To look for a way costs much, so it asks for few at a time. */
	private static final int WAYS_AT_ONCE = 3;
	private static final int TRIES_AGAIN_AFTER = 200;
	private static final int GIVES_UP_AFTER = 200;
	private static final int HEARD_EVERY = 3;

	private final MossyGolem golem;
	/** Those it could not get to, and until when it does not try again. */
	private final Map<UUID, Integer> outOfReach = new HashMap<>();
	private @Nullable LivingEntity patient;
	private int nextLook;
	private int nextPath;
	private int walks;
	private int touched;
	private boolean touches;

	HealGoal(MossyGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Nullable LivingEntity patient() {
		return patient;
	}

	/** Whether it has its hands on somebody. */
	boolean touches() {
		return touches;
	}

	@Override
	public boolean canUse() {
		// In the air it finds no way to anybody, though there is one.
		if (golem.tickCount < nextLook || !mayWork() || !golem.onGround() && !golem.isInLiquid()) {
			return false;
		}
		nextLook = golem.tickCount + LOOKS_EVERY;
		outOfReach.values().removeIf(until -> until <= golem.tickCount);
		int ways = 0;
		for (LivingEntity one : Patients.of(golem)) {
			if (outOfReach.containsKey(one.getUUID())) {
				continue;
			}
			if (isNear(one, TOUCHES_WITHIN) || golem.getNavigation().createPath(one, 1) instanceof Path path && path.canReach()) {
				patient = one;
				return true;
			}
			outOfReach.put(one.getUUID(), golem.tickCount + TRIES_AGAIN_AFTER);
			if (++ways == WAYS_AT_ONCE) {
				break;
			}
		}
		return false;
	}

	private boolean mayWork() {
		return golem.isFree() && !golem.isResting() && !golem.vigor().isTired();
	}

	@Override
	public boolean canContinueToUse() {
		if (patient == null || !mayWork() || !Patients.stillNeeds(golem, patient)) {
			return false;
		}
		if (golem.tickCount >= nextLook && !golem.isOwnedBy(patient)) {
			nextLook = golem.tickCount + LOOKS_EVERY;
			List<LivingEntity> all = Patients.of(golem);
			if (!all.isEmpty() && golem.isOwnedBy(all.getFirst()) && !outOfReach.containsKey(all.getFirst().getUUID())) {
				nextLook = 0;
				return false;
			}
		}
		if (walks > GIVES_UP_AFTER) {
			outOfReach.put(patient.getUUID(), golem.tickCount + TRIES_AGAIN_AFTER);
			return false;
		}
		return true;
	}

	@Override
	public void start() {
		walks = 0;
		nextPath = 0;
		touched = 0;
		touches = false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (patient == null) {
			return;
		}
		golem.getLookControl().setLookAt(patient);
		touches = isNear(patient, touches ? LETS_GO_BEYOND : TOUCHES_WITHIN);
		if (touches) {
			walks = 0;
			golem.getNavigation().stop();
			if (++touched % Vigor.TICKS_A_TOUCH == 0) {
				heal((ServerLevel) golem.level(), patient);
			}
			return;
		}
		walks++;
		if (--nextPath <= 0) {
			nextPath = PATH_EVERY;
			golem.getNavigation().moveTo(patient, 1.4);
		}
	}

	private boolean isNear(LivingEntity one, double reach) {
		AABB own = golem.getBoundingBox(), other = one.getBoundingBox();
		double x = Math.max(0, Math.max(own.minX - other.maxX, other.minX - own.maxX)), z = Math.max(0, Math.max(own.minZ - other.maxZ, other.minZ - own.maxZ));
		return x * x + z * z <= reach * reach && own.inflate(reach, UP_OR_DOWN, reach).intersects(other) && golem.getSensing().hasLineOfSight(one);
	}

	private void heal(ServerLevel level, LivingEntity one) {
		if (!golem.vigor().give()) {
			return;
		}
		one.heal(1);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, one.getX(), one.getY(0.6), one.getZ(), 5, one.getBbWidth() * 0.5, one.getBbHeight() * 0.3, one.getBbWidth() * 0.5, 0);
		if (touched / Vigor.TICKS_A_TOUCH % HEARD_EVERY == 1) {
			golem.playSound(StonewakeSounds.MOSSY_GOLEM_HEAL, 0.6F, golem.getVoicePitch());
		}
	}

	@Override
	public void stop() {
		patient = null;
		touches = false;
		golem.getNavigation().stop();
	}
}
