package com.vailor.dread.infrastructure;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** Turns the visitor's intent into movement. Makes no decisions of its own. */
final class VisitGoal extends Goal {
	private static final double WALK = 1;
	private static final double SLIP_ASIDE = 1.5;
	private static final double STRIDE = 1.1;
	private static final int TICKS_BETWEEN_PATHS = 10;
	private static final int TICKS_BETWEEN_BLOWS = 30;
	private static final double THERE = 0.6;

	private final Latchwight mob;
	private int nextPathIn;
	private int nextBlowIn;

	VisitGoal(Latchwight mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return true;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		nextPathIn--;
		nextBlowIn--;
		switch (mob.intent()) {
			case COME -> goToPlace(WALK);
			case STAND, STEP_ASIDE, KNOCK -> goToPlace(SLIP_ASIDE);
			case LOOM -> loom();
			case ENTER -> pursue();
			case GO, VANISH -> withdraw();
		}
	}

	private void goToPlace(double speed) {
		Vec3 place = mob.place();
		if (place == null || mob.position().closerThan(place, THERE)) {
			mob.getNavigation().stop();
		} else if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(place.x, place.y, place.z, 0, speed);
		}
		if (mob.door() != null) {
			mob.getLookControl().setLookAt(mob.door().middle());
		}
	}

	private void loom() {
		mob.getNavigation().stop();
		if (mob.prey() != null) {
			mob.getLookControl().setLookAt(mob.prey());
		}
	}

	private void pursue() {
		ServerPlayer prey = mob.prey();
		if (prey == null) {
			return;
		}
		mob.getLookControl().setLookAt(prey);
		if (mob.isWithinMeleeAttackRange(prey) && mob.getSensing().hasLineOfSight(prey)) {
			mob.getNavigation().stop();
			if (nextBlowIn <= 0) {
				nextBlowIn = TICKS_BETWEEN_BLOWS;
				mob.swingForAttack(InteractionHand.MAIN_HAND);
				mob.doHurtTarget((ServerLevel) mob.level(), prey);
			}
		} else if (nextPathIn <= 0 && mob.way() != null) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(mob.way(), STRIDE);
		}
	}

	private void withdraw() {
		if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			ServerPlayer prey = mob.prey();
			Vec3 from = prey != null ? prey.position() : mob.position();
			Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, from);
			if (away != null) {
				mob.getNavigation().moveTo(away.x, away.y, away.z, STRIDE);
			}
		}
	}
}
