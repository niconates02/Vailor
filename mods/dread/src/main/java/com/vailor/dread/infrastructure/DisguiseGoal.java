package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.DisguiseIntent;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turns the disguise's intent into movement. Makes no decisions of its own. */
final class DisguiseGoal extends Goal {
	private static final double AMBLE = 1;
	private static final double RETREAT = 1.15;
	private static final double CHARGE = 1.25;
	private static final int TICKS_BETWEEN_PATHS = 10;
	private static final int TICKS_BETWEEN_BLOWS = 20;
	private static final int TRIES_FOR_OPEN_GROUND = 8;

	private final Semblant mob;
	private int nextPathIn;
	private int nextBlowIn;

	DisguiseGoal(Semblant mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return mob.intent() != DisguiseIntent.ACT_NATURAL;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		nextPathIn = 0;
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
	}

	@Override
	public void tick() {
		nextPathIn--;
		nextBlowIn--;
		ServerPlayer quarry = mob.quarry();
		if (quarry != null && mob.disguise().isStaring()) {
			mob.getLookControl().setLookAt(quarry);
		}
		switch (mob.intent()) {
			case ACT_NATURAL -> {
			}
			case STARE, SHED, HIDE, CHANGE_SHAPE -> mob.getNavigation().stop();
			case DRIFT -> follow(quarry, AMBLE);
			case LEAVE -> getAway(quarry, AMBLE);
			case FLEE -> getAway(quarry, RETREAT);
			case ATTACK -> {
				follow(quarry, CHARGE);
				strikeIfInReach(quarry);
			}
		}
	}

	private void follow(@Nullable ServerPlayer quarry, double speed) {
		if (quarry == null) {
			return;
		}
		mob.getLookControl().setLookAt(quarry);
		if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			mob.getNavigation().moveTo(quarry, speed);
		}
	}

	private void getAway(@Nullable ServerPlayer quarry, double speed) {
		if (nextPathIn > 0) {
			return;
		}
		nextPathIn = TICKS_BETWEEN_PATHS;
		if (mob.getNavigation().isDone() || headingTowards(quarry)) {
			Vec3 away = placeToGo(quarry);
			if (away != null) {
				mob.getNavigation().moveTo(away.x, away.y, away.z, speed);
			}
		}
	}

	/** Somewhere away from the player, and off protected ground if any such place turns up. */
	private @Nullable Vec3 placeToGo(@Nullable ServerPlayer quarry) {
		Vec3 best = null;
		for (int i = 0; i < TRIES_FOR_OPEN_GROUND; i++) {
			// Half of the tries are for the far side of a room, for when it is shut in with the player.
			Vec3 place = i < TRIES_FOR_OPEN_GROUND / 2 ? placeWithin(quarry, 8, 16, 7) : placeWithin(quarry, 3, 8, 1);
			if (place != null) {
				if (!CoreMod.sanctuaries().protects(Positions.of(mob.level(), place))) {
					return place;
				}
				best = place;
			}
		}
		return best;
	}

	private @Nullable Vec3 placeWithin(@Nullable ServerPlayer quarry, int nearest, int farthest, int height) {
		return quarry == null ? LandRandomPos.getPos(mob, farthest, height)
				: LandRandomPos.getPosAway(mob, nearest, farthest, height, quarry.position());
	}

	/** True when the path in progress was made for an approach. */
	private boolean headingTowards(@Nullable ServerPlayer quarry) {
		var target = mob.getNavigation().getTargetPos();
		return quarry != null && target != null && target.distToCenterSqr(quarry.position()) < mob.distanceToSqr(quarry);
	}

	private void strikeIfInReach(@Nullable ServerPlayer quarry) {
		if (quarry != null && nextBlowIn <= 0 && mob.isWithinMeleeAttackRange(quarry) && mob.getSensing().hasLineOfSight(quarry)) {
			nextBlowIn = TICKS_BETWEEN_BLOWS;
			mob.swingForAttack(InteractionHand.MAIN_HAND);
			mob.doHurtTarget((ServerLevel) mob.level(), quarry);
		}
	}
}
