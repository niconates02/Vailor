package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Somebody runs past: it runs ahead of them for the fun of it, and looks back when they stop. */
final class RaceGoal extends Goal {
	private static final double JOINS_WITHIN = 12;
	private static final double AHEAD = 9;
	private static final double SPEED = 1.7;
	private static final int LONGEST = 300;
	private static final int LOOKS_BACK_FOR = 40;
	private static final int PAUSE = 400;
	private final Roadrunner bird;
	private @Nullable Player runner;
	private int ran;
	private int looksBack;
	private long notBefore;

	RaceGoal(Roadrunner bird) {
		this.bird = bird;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private static boolean runs(Player player) {
		return player.isSprinting() && player.onGround() && !player.isPassenger();
	}

	@Override
	public boolean canUse() {
		if (bird.level().getGameTime() < notBefore || bird.isBaby() || bird.getTarget() != null || bird.isLeashed()
				|| bird.isOrderedToSit()) {
			return false;
		}
		runner = bird.level().getNearestPlayer(bird.getX(), bird.getY(), bird.getZ(), JOINS_WITHIN,
				e -> EntitySelector.NO_SPECTATORS.test(e) && e instanceof Player player && runs(player)
						&& bird.mayGoTo(player.blockPosition()));
		return runner != null;
	}

	@Override
	public boolean canContinueToUse() {
		return runner != null && runner.isAlive() && ran < LONGEST && looksBack < LOOKS_BACK_FOR
				&& bird.distanceTo(runner) < 2.5 * JOINS_WITHIN && bird.mayGoTo(runner.blockPosition());
	}

	@Override
	public void start() {
		ran = 0;
		looksBack = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (runner == null) {
			return;
		}
		if (!runs(runner)) {
			if (looksBack++ == 5) {
				bird.getNavigation().stop();
				bird.makeSound(Roadrunner.COO);
				Gestures.set(bird, Gestures.HIGH, true);
			}
			bird.getLookControl().setLookAt(runner, 30, 30);
			return;
		}
		looksBack = 0;
		if (ran++ % 5 == 0) {
			Vec3 goal = runner.position().add(Vec3.directionFromRotation(0, runner.getYRot()).scale(AHEAD));
			if (bird.mayGoTo(BlockPos.containing(goal))) {
				bird.getNavigation().moveTo(goal.x, goal.y, goal.z, SPEED);
			} else {
				bird.getNavigation().stop();
			}
		}
	}

	@Override
	public void stop() {
		Gestures.set(bird, Gestures.HIGH, false);
		bird.getNavigation().stop();
		notBefore = bird.level().getGameTime() + PAUSE;
		runner = null;
	}
}
