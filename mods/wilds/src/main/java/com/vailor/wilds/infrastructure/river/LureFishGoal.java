package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.EnumSet;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Lies on the bottom with its mouth open and wiggles the pink worm on its tongue. The fish it has
 * chosen comes to look. It only gets up for one that is too far away to see it.
 */
final class LureFishGoal extends Goal {
	private static final double LURES_FROM = 10;
	private static final double SNAPS_WITHIN = 1.1;
	private static final int CALLS_EVERY = 10;
	/** From here the fish cannot take its eyes off the worm. */
	private static final double DRAWS_FROM = 3;
	private static final double DRAW = 0.015;
	private final SnappingTurtle turtle;
	private int ticks;
	/** Where the fish was going when it was last called. */
	private @Nullable BlockPos headsFor;

	LureFishGoal(SnappingTurtle turtle) {
		this.turtle = turtle;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		LivingEntity fish = turtle.getTarget();
		return fish != null && fish.isAlive() && fish.isInWater();
	}

	@Override
	public void start() {
		ticks = 0;
		turtle.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity fish = turtle.getTarget();
		if (fish == null) {
			return;
		}
		if (!turtle.isInWater() || turtle.distanceTo(fish) > LURES_FROM) {
			Gestures.set(turtle, Gestures.THREAT, false);
			if (ticks++ % CALLS_EVERY == 0) {
				turtle.getNavigation().moveTo(fish, 1.2);
			}
			return;
		}
		turtle.getNavigation().stop();
		if (!turtle.onGround()) {
			Vec3 drift = turtle.getDeltaMovement();
			turtle.setDeltaMovement(drift.x * 0.5, -0.06, drift.z * 0.5);
			turtle.setXRot(turtle.getXRot() * 0.8F);
		}
		Gestures.set(turtle, Gestures.THREAT, true);
		turtle.getLookControl().setLookAt(fish, 10, 20);
		Vec3 mouth = turtle.position().add(turtle.getForward().multiply(1, 0, 1).normalize().scale(0.8)).add(0, 0.3, 0);
		// Its school calls it back just as often. Whoever calls last wins, so that has to be the worm.
		if (fish instanceof Mob curious && (ticks++ % CALLS_EVERY == 0 || !Objects.equals(curious.getNavigation().getTargetPos(), headsFor))) {
			curious.getNavigation().moveTo(mouth.x, mouth.y, mouth.z, 1);
			curious.getMoveControl().setWantedPosition(mouth.x, mouth.y, mouth.z, 1);
			headsFor = curious.getNavigation().getTargetPos();
		}
		Vec3 way = mouth.subtract(fish.position());
		if (way.length() < DRAWS_FROM) {
			fish.addDeltaMovement(way.normalize().scale(DRAW));
		}
		if (way.length() < SNAPS_WITHIN) {
			turtle.swingForAttack(InteractionHand.MAIN_HAND);
			turtle.doHurtTarget((ServerLevel) turtle.level(), fish);
		}
	}

	@Override
	public void stop() {
		Gestures.set(turtle, Gestures.THREAT, false);
	}
}
