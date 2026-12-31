package com.vailor.wilds.infrastructure.dappled;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Out of the water and back in farther up: against the stream where there is one, up a step where the water has one.
 * It only leaps where it will come down in water. When one goes, the others soon follow.
 */
final class LeapUpstreamGoal extends Goal {
	private static final int EVERY = 400;
	private static final int FOLLOWS_ONE_IN = 12;
	private static final int FOLLOWS_WITHIN = 40;
	private static final double MATES = 6;
	private static final int SHORTEST = 2;
	private static final int LONGEST = 4;
	private static final int HIGHEST = 2;
	private static final int DEEPEST = 3;
	/** Ticks from the surface to the water beyond. */
	private static final double IN_THE_AIR = 13;
	private static final int PATIENCE = 60;
	private final RedSalmon fish;
	private @Nullable BlockPos landing;
	private boolean out;
	private int ticks;

	LeapUpstreamGoal(RedSalmon fish) {
		this.fish = fish;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private static boolean isWater(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	@Override
	public boolean canUse() {
		if (!fish.isInWater() || fish.hasJustLeapt(100)) {
			return false;
		}
		boolean own = fish.getRandom().nextInt(reducedTickDelay(EVERY)) == 0;
		if (!own && (fish.getRandom().nextInt(FOLLOWS_ONE_IN) != 0 || fish.level().getEntitiesOfClass(RedSalmon.class,
				fish.getBoundingBox().inflate(MATES), mate -> mate != fish && mate.hasJustLeapt(FOLLOWS_WITHIN)).isEmpty())) {
			return false;
		}
		landing = findLanding();
		return landing != null;
	}

	private @Nullable BlockPos findLanding() {
		Level level = fish.level();
		BlockPos.MutableBlockPos surface = fish.blockPosition().mutable();
		for (int i = 0; i < DEEPEST && isWater(level, surface.above()); i++) {
			surface.move(0, 1, 0);
		}
		if (!level.isEmptyBlock(surface.above())) {
			return null;
		}
		Vec3 stream = level.getFluidState(surface).getFlow(level, surface).multiply(1, 0, 1);
		Vec3 ahead = stream.lengthSqr() > 1e-3 ? stream.normalize().scale(-1) : Vec3.directionFromRotation(0, fish.getYRot());
		for (int far = LONGEST; far >= SHORTEST; far--) {
			for (int up = HIGHEST; up >= 0; up--) {
				BlockPos pos = BlockPos.containing(surface.getX() + 0.5 + ahead.x * far, surface.getY() + up, surface.getZ() + 0.5 + ahead.z * far);
				if (level.hasChunkAt(pos) && isWater(level, pos) && level.isEmptyBlock(pos.above()) && level.isEmptyBlock(pos.above(2))) {
					return pos;
				}
			}
		}
		return null;
	}

	@Override
	public void start() {
		out = false;
		ticks = 0;
		fish.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return landing != null && ++ticks < PATIENCE && (!out || !fish.isInWater() && !fish.onGround());
	}

	@Override
	public void tick() {
		if (landing == null) {
			return;
		}
		Vec3 way = Vec3.atCenterOf(landing).subtract(fish.position());
		double far = way.horizontalDistance();
		fish.setYRot((float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90);
		fish.yBodyRot = fish.yHeadRot = fish.getYRot();
		if (out) {
			fish.setXRot((float) -Math.toDegrees(Mth.atan2(fish.getDeltaMovement().y, fish.getDeltaMovement().horizontalDistance())));
			return;
		}
		BlockPos head = BlockPos.containing(fish.getX(), fish.getY() + 0.45, fish.getZ());
		if (isWater(fish.level(), head)) {
			fish.setDeltaMovement(way.x / Math.max(far, 1) * 0.05, 0.3, way.z / Math.max(far, 1) * 0.05);
			fish.setXRot(-60);
			return;
		}
		out = true;
		fish.leaps();
		double up = 0.52 + 0.11 * Math.max(0, landing.getY() - fish.getY());
		fish.setDeltaMovement(way.x / IN_THE_AIR * 1.1, up, way.z / IN_THE_AIR * 1.1);
		((ServerLevel) fish.level()).sendParticles(ParticleTypes.SPLASH, fish.getX(), fish.getY() + 0.4, fish.getZ(), 12, 0.25, 0.1, 0.25, 0.2);
	}

	@Override
	public void stop() {
		landing = null;
		fish.setXRot(0);
	}
}
