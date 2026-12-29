package com.vailor.encore.infrastructure.golem;

import com.vailor.encore.domain.golem.StatueStage;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The walk: a stroll round its spot, with stops to show its treasure to people and to other golems. */
final class WalkAboutGoal extends Goal {
	private static final int STROLLS_WITHIN = 8;
	private static final double SHOWS_FROM = 2;
	private static final int TICKS_TO_SHOW = 60;
	private static final int TICKS_BETWEEN_PATHS = 15;

	private final TuffGolem golem;
	private @Nullable LivingEntity audience;
	private int pause;
	private int nextPathIn;

	WalkAboutGoal(TuffGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return golem.life().isAwake();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		pause = 0;
		nextPathIn = 0;
		audience = null;
	}

	@Override
	public void stop() {
		golem.getNavigation().stop();
		audience = null;
	}

	@Override
	public void tick() {
		StatueStage stage = golem.life().stage();
		nextPathIn--;
		if (stage == StatueStage.SETTLING) {
			golem.getNavigation().stop();
			golem.setYRot(Mth.approachDegrees(golem.getYRot(), golem.homeYaw(), 12));
			golem.yHeadRot = golem.getYRot();
		} else if (!golem.isAbout()) {
			golem.getNavigation().stop();
			lookAtSomebody();
		} else if (stage == StatueStage.RETURNING) {
			goHome();
		} else {
			stroll();
		}
	}

	/** It may not walk, but it can still follow you with its eyes. */
	private void lookAtSomebody() {
		LivingEntity near = golem.level().getNearestPlayer(golem, 8);
		if (near != null) {
			golem.getLookControl().setLookAt(near);
		}
	}

	private void stroll() {
		if (pause > 0) {
			pause--;
			if (audience != null) {
				golem.getLookControl().setLookAt(audience);
			}
			return;
		}
		if (audience != null) {
			boolean gone = !audience.isAlive() || audience.distanceTo(golem) > STROLLS_WITHIN * 1.5;
			if (gone || golem.distanceTo(audience) <= SHOWS_FROM) {
				golem.getNavigation().stop();
				pause = gone ? 0 : TICKS_TO_SHOW;
				if (gone) {
					audience = null;
				}
				return;
			}
			if (nextPathIn <= 0) {
				nextPathIn = TICKS_BETWEEN_PATHS;
				if (!golem.getNavigation().moveTo(audience, 1)) {
					audience = null;
				}
			}
			return;
		}
		if (golem.getNavigation().isDone()) {
			chooseWhereTo();
		}
	}

	private void chooseWhereTo() {
		if (golem.getRandom().nextInt(3) == 0) {
			audience = findAudience();
		} else {
			Vec3 home = golem.home() == null ? golem.position() : golem.home();
			Vec3 spot = LandRandomPos.getPosTowards(golem, 5, 3, near(home));
			if (spot != null && spot.closerThan(home, STROLLS_WITHIN)) {
				golem.getNavigation().moveTo(spot.x, spot.y, spot.z, 1);
			}
			pause = golem.getRandom().nextInt(30);
		}
	}

	private Vec3 near(Vec3 home) {
		double angle = golem.getRandom().nextDouble() * 2 * Math.PI;
		double away = golem.getRandom().nextDouble() * STROLLS_WITHIN;
		return home.add(Math.cos(angle) * away, 0, Math.sin(angle) * away);
	}

	private @Nullable LivingEntity findAudience() {
		List<LivingEntity> near = golem.level().getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(STROLLS_WITHIN, 2, STROLLS_WITHIN),
				other -> other != golem && !other.isSpectator() && (other instanceof TuffGolem || other instanceof Player));
		return near.isEmpty() || golem.getMainHandItem().isEmpty() ? null : near.get(golem.getRandom().nextInt(near.size()));
	}

	/** Paths end a little short of a spot, so the last step is taken by hand. */
	private void goHome() {
		Vec3 home = golem.home();
		if (home == null) {
			return;
		}
		audience = null;
		if (golem.position().closerThan(home, 1.2)) {
			golem.getNavigation().stop();
			golem.getMoveControl().setWantedPosition(home.x, home.y, home.z, 0.6);
		} else if (nextPathIn <= 0) {
			nextPathIn = TICKS_BETWEEN_PATHS;
			golem.getNavigation().moveTo(home.x, home.y, home.z, 1);
		}
	}
}
