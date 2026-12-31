package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.kit.FairGame;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.turtle.Turtle;
import org.jspecify.annotations.Nullable;

/** Turtles eat jellyfish now and then, and leave the rest of the swarm. */
final class EatJellyfishGoal extends Goal {
	private static final int LOOKS_EVERY = 400;
	private static final int FULL_FOR = 12000;
	private static final int LONGEST = 400;
	private static final double SIGHT = 10;
	private static final double REACH = 1.6;
	private static final int LEAVES = 2;
	private final Turtle turtle;
	private @Nullable Jellyfish meal;
	private int left;
	private long notBefore;

	private EatJellyfishGoal(Turtle turtle) {
		this.turtle = turtle;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Every turtle that comes into the world gets this wish too, after all of its own. */
	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Turtle turtle) {
				turtle.getGoalSelector().addGoal(6, new EatJellyfishGoal(turtle));
			}
		});
	}

	@Override
	public boolean canUse() {
		if (turtle.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || !turtle.isInWater() || turtle.isBaby() || turtle.hasEgg()
				|| turtle.level().getGameTime() < notBefore) {
			return false;
		}
		List<Jellyfish> swarm = turtle.level().getEntitiesOfClass(Jellyfish.class, turtle.getBoundingBox().inflate(SIGHT), jelly -> jelly.isAlive() && jelly.isInWater());
		meal = swarm.size() <= LEAVES ? null : swarm.stream().filter(jelly -> !FairGame.isKept(jelly) && !jelly.isBaby())
				.min(Comparator.comparingDouble(turtle::distanceToSqr)).orElse(null);
		return meal != null;
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && meal != null && meal.isAlive() && turtle.isInWater() && turtle.distanceToSqr(meal) < 4 * SIGHT * SIGHT;
	}

	@Override
	public void start() {
		left = adjustedTickDelay(LONGEST);
	}

	@Override
	public void tick() {
		left--;
		if (meal == null || !(turtle.level() instanceof ServerLevel level)) {
			return;
		}
		turtle.getLookControl().setLookAt(meal);
		if (turtle.distanceTo(meal) > REACH + turtle.getBbWidth() / 2) {
			if (left % 5 == 0 || turtle.getNavigation().isDone()) {
				turtle.getNavigation().moveTo(meal, 1.2);
			}
			return;
		}
		turtle.playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1);
		meal.hurtServer(level, turtle.damageSources().mobAttack(turtle), 100);
		notBefore = level.getGameTime() + FULL_FOR;
		left = 0;
	}

	@Override
	public void stop() {
		meal = null;
		turtle.getNavigation().stop();
	}
}
