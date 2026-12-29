package com.vailor.dread.infrastructure;

import com.vailor.dread.domain.StalkIntent;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turns the stalk's intent into movement. Makes no decisions of its own. */
final class StalkGoal extends Goal {
	private static final double CREEP = 0.7;
	private static final double RETREAT = 1.15;
	private static final double CHARGE = 1.25;
	private static final int TICKS_BETWEEN_PATHS = 10;

	private final Tarrier mob;
	private int nextPathIn;
	private @Nullable Vec3 frozenGaze;

	StalkGoal(Tarrier mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return mob.quarry() != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
		frozenGaze = null;
	}

	@Override
	public void tick() {
		ServerPlayer quarry = mob.quarry();
		if (quarry == null) {
			return;
		}
		nextPathIn--;
		StalkIntent intent = mob.intent();
		if (intent != StalkIntent.FREEZE) {
			frozenGaze = null;
		}
		switch (intent) {
			case FREEZE -> freeze(quarry);
			case WATCH -> {
				mob.getNavigation().stop();
				mob.getLookControl().setLookAt(quarry);
			}
			case WITHDRAW -> withdrawFrom(quarry);
			case APPROACH -> follow(quarry, CREEP);
			case ATTACK -> {
				follow(quarry, CHARGE);
				strikeIfInReach(quarry);
			}
		}
	}

	/** Holds the look it had when it was caught, so not even the head follows the player. */
	private void freeze(ServerPlayer quarry) {
		mob.getNavigation().stop();
		if (frozenGaze == null) {
			frozenGaze = quarry.getEyePosition();
		}
		mob.getLookControl().setLookAt(frozenGaze);
	}

	private void follow(ServerPlayer quarry, double speed) {
		mob.getLookControl().setLookAt(quarry);
		if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(quarry, speed);
		}
	}

	private void withdrawFrom(ServerPlayer quarry) {
		if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			if (mob.getNavigation().isDone() || headingTowards(quarry)) {
				Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, quarry.position());
				if (away != null) {
					mob.getNavigation().moveTo(away.x, away.y, away.z, RETREAT);
				}
			}
		}
	}

	/** True when the path in progress was made for an approach. */
	private boolean headingTowards(ServerPlayer quarry) {
		var target = mob.getNavigation().getTargetPos();
		return target != null && target.distToCenterSqr(quarry.position()) < mob.distanceToSqr(quarry);
	}

	private void strikeIfInReach(ServerPlayer quarry) {
		if (mob.isWithinMeleeAttackRange(quarry) && mob.getSensing().hasLineOfSight(quarry)) {
			mob.swingForAttack(InteractionHand.MAIN_HAND);
			mob.doHurtTarget((ServerLevel) mob.level(), quarry);
			mob.struckQuarry();
			mob.getNavigation().stop();
		}
	}
}
