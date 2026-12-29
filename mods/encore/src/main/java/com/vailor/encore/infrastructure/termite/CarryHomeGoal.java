package com.vailor.encore.infrastructure.termite;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** With a chip between its jaws: up the mound with it, and a rest on top. */
final class CarryHomeGoal extends Goal {
	private static final double THERE = 1.3;
	/** Something is in the way of the top: then the foot of the mound will do. */
	private static final int SETTLES_FOR_LESS_AFTER = 240;
	private static final double NEARLY_THERE = 5;
	private static final int LOOKS_FOR_A_WAY_EVERY = 20;
	private static final int RESTS_FOR = 60;

	private final Termite termite;
	private @Nullable BlockPos mound;
	private int ticks;
	private int rest;

	CarryHomeGoal(Termite termite) {
		this.termite = termite;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		mound = termite.carries() ? termite.mound() : null;
		return mound != null;
	}

	@Override
	public boolean canContinueToUse() {
		return mound != null && (termite.carries() || rest > 0) && termite.mound() != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		rest = 0;
	}

	@Override
	public void stop() {
		mound = null;
		termite.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (mound == null || !(termite.level() instanceof ServerLevel level)) {
			return;
		}
		if (rest > 0) {
			rest--;
			return;
		}
		// Whether to go on is asked only every other tick: without this it would bring home a chip it no longer has.
		if (!termite.carries()) {
			return;
		}
		ticks++;
		Vec3 top = Vec3.atBottomCenterOf(mound.above());
		double left = termite.position().distanceTo(top);
		if (left < THERE || ticks > SETTLES_FOR_LESS_AFTER && left < NEARLY_THERE) {
			termite.getNavigation().stop();
			termite.bringHome(level, mound);
			rest = RESTS_FOR;
		} else if (ticks % LOOKS_FOR_A_WAY_EVERY == 1 && !termite.onClimbable()) {
			// On a wall it goes straight on up: looking for ways again would take it off.
			termite.getNavigation().moveTo(top.x, top.y, top.z, 1);
		}
	}
}
