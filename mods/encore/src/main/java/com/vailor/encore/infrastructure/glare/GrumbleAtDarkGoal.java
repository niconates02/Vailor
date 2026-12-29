package com.vailor.encore.infrastructure.glare;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Finds a spot near its friend, or near itself, where a monster could appear, hovers over it and sulks. If it
 * may, it puts a torch there and is content again.
 */
final class GrumbleAtDarkGoal extends Goal {
	private static final int LOOKS_WITHIN = 8;
	private static final int LOOKS_UP_AND_DOWN = 3;
	/** Looking everywhere would cost too much, and a dark cave is found by chance soon enough. */
	private static final int COLUMNS_PER_LOOK = 12;
	private static final int PATHS_PER_LOOK = 2;
	private static final int TICKS_BETWEEN_LOOKS = 20;
	private static final int TICKS_TO_SULK = 80;
	private static final int TICKS_BEFORE_LIGHTING = 25;
	private static final int REST_AFTER_SULKING = 200;
	private static final int REST_AFTER_LIGHTING = 40;
	private static final int GIVES_UP_AFTER = 200;
	private static final double OVER_THE_SPOT = 1.6;

	private final Glare glare;
	private @Nullable BlockPos spot;
	private long restsUntil;
	private int ticks;
	private int sulked;
	private boolean done;

	GrumbleAtDarkGoal(Glare glare) {
		this.glare = glare;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (glare.level().getGameTime() < restsUntil || glare.isLeashed() || glare.isPassenger()) {
			return false;
		}
		restsUntil = glare.level().getGameTime() + TICKS_BETWEEN_LOOKS;
		LivingEntity friend = glare.getOwner();
		if (friend != null && !isNear(friend)) {
			return false;
		}
		spot = findDark(friend == null ? glare.blockPosition() : friend.blockPosition());
		return spot != null;
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity friend = glare.getOwner();
		return !done && spot != null && ticks < GIVES_UP_AFTER && (friend == null || isNear(friend)) && Glare.gloomAt(glare.level(), spot).breedsMonsters();
	}

	private boolean isNear(LivingEntity friend) {
		return friend.level() == glare.level() && glare.closerThan(friend, Glare.OWNER_WITHIN - 2);
	}

	private @Nullable BlockPos findDark(BlockPos around) {
		int paths = 0;
		for (int i = 0; i < COLUMNS_PER_LOOK && paths < PATHS_PER_LOOK; i++) {
			BlockPos dark = darkIn(around.offset(between(LOOKS_WITHIN), LOOKS_UP_AND_DOWN, between(LOOKS_WITHIN)));
			if (dark != null) {
				paths++;
				Path path = glare.getNavigation().createPath(dark, 1);
				if (path != null && path.canReach()) {
					return dark;
				}
			}
		}
		return null;
	}

	/** The topmost dark floor of a column. Single spots would mostly be rock or thin air. */
	private @Nullable BlockPos darkIn(BlockPos top) {
		if (!glare.level().isLoaded(top)) {
			return null;
		}
		for (int down = 0; down <= 2 * LOOKS_UP_AND_DOWN; down++) {
			BlockPos pos = top.below(down);
			if (Glare.gloomAt(glare.level(), pos).breedsMonsters()) {
				return pos;
			}
		}
		return null;
	}

	private int between(int most) {
		return glare.getRandom().nextIntBetweenInclusive(-most, most);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		sulked = 0;
		done = false;
	}

	@Override
	public void stop() {
		glare.setGrumpy(false);
		glare.getNavigation().stop();
		spot = null;
		restsUntil = glare.level().getGameTime() + (sulked >= TICKS_TO_SULK ? REST_AFTER_SULKING : REST_AFTER_LIGHTING);
	}

	@Override
	public void tick() {
		if (spot == null || !(glare.level() instanceof ServerLevel level)) {
			return;
		}
		ticks++;
		if (sulked == 0 && !glare.position().closerThan(Vec3.atBottomCenterOf(spot), OVER_THE_SPOT)) {
			if (ticks % 10 == 1) {
				glare.getNavigation().moveTo(spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 1.4);
			}
			return;
		}
		glare.getNavigation().stop();
		glare.setGrumpy(true);
		LivingEntity friend = glare.getOwner();
		if (friend != null) {
			glare.getLookControl().setLookAt(friend);
		}
		if (++sulked % 20 == 5) {
			level.sendParticles(ParticleTypes.ANGRY_VILLAGER, glare.getX(), glare.getY() + 1, glare.getZ(), 1, 0.2, 0.1, 0.2, 0);
		}
		done = sulked == TICKS_BEFORE_LIGHTING && glare.light(level, spot) || sulked >= TICKS_TO_SULK;
	}
}
