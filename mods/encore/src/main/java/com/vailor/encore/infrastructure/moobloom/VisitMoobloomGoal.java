package com.vailor.encore.infrastructure.moobloom;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A bee follows a moobloom about, circles its flowers for a while and leaves with nectar. The moobloom is pollinated then. */
public final class VisitMoobloomGoal extends Goal {
	private static final double SEES = 12;
	private static final int CHANCE = 100;
	private static final int TICKS_TO_FILL = 160;
	private static final int GIVES_UP_AFTER = 600;

	private final Bee bee;
	private final Runnable fill;
	private @Nullable Moobloom flower;
	private int ticks;
	private int gathered;

	public VisitMoobloomGoal(Bee bee, Runnable fill) {
		this.bee = bee;
		this.fill = fill;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (bee.hasNectar() || bee.isAngry() || bee.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || bee.level().isRaining()) {
			return false;
		}
		flower = bee.level().getEntitiesOfClass(Moobloom.class, bee.getBoundingBox().inflate(SEES), Moobloom::isInBloom).stream()
				.min(Comparator.comparingDouble(bee::distanceToSqr)).orElse(null);
		return flower != null;
	}

	@Override
	public boolean canContinueToUse() {
		return flower != null && flower.isAlive() && !bee.isAngry() && !bee.hasNectar() && ticks < GIVES_UP_AFTER;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		gathered = 0;
	}

	@Override
	public void stop() {
		flower = null;
		bee.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (flower == null) {
			return;
		}
		ticks++;
		Vec3 back = flower.position().add(0, flower.getBbHeight() + 0.35, 0);
		bee.getLookControl().setLookAt(flower);
		if (!bee.position().closerThan(back, 2)) {
			if (ticks % 10 == 1) {
				bee.getNavigation().moveTo(back.x, back.y, back.z, 1.2);
			}
			return;
		}
		bee.getNavigation().stop();
		double angle = ticks * 0.08;
		bee.getMoveControl().setWantedPosition(back.x + Math.cos(angle) * 0.6, back.y, back.z + Math.sin(angle) * 0.6, 0.6);
		if (++gathered >= TICKS_TO_FILL) {
			fill.run();
			flower.pollinate();
		}
	}
}
