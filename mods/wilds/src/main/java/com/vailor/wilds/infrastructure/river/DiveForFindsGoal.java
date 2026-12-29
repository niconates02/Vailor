package com.vailor.wilds.infrastructure.river;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * A tame otter near its owner dives, feels about on the river bed, and comes up with something. One told
 * to stay home dives only there, and only while its owner is there to be given the find.
 */
final class DiveForFindsGoal extends Goal {
	private static final int TRIES = 12;
	private static final int RANGE = 8;
	private static final int DEEPEST = 12;
	private static final double OWNER_WITHIN = 12;
	private static final double REACH = 1.6;
	private static final int FEELS_ABOUT_FOR = 50;
	private static final int GIVES_UP_AFTER = 300;
	private final Otter otter;
	private @Nullable BlockPos bed;
	private int feeling;
	private int ticks;

	DiveForFindsGoal(Otter otter) {
		this.otter = otter;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		LivingEntity owner = otter.getOwner();
		return otter.isTame() && !otter.isBaby() && !otter.isOrderedToSit() && !otter.isCarrying() && !otter.isLeashed()
				&& owner != null && otter.distanceTo(owner) < OWNER_WITHIN * 1.5 && otter.isWithinHome(owner.blockPosition());
	}

	@Override
	public boolean canUse() {
		if (!otter.isInWater() || !otter.isReadyToDive() || otter.getRandom().nextInt(reducedTickDelay(40)) != 0 || !isFree()
				|| otter.distanceTo(otter.getOwner()) > OWNER_WITHIN) {
			return false;
		}
		bed = findBed();
		return bed != null;
	}

	/** Water with ground under it. */
	private @Nullable BlockPos findBed() {
		RandomSource random = otter.getRandom();
		for (int i = 0; i < TRIES; i++) {
			BlockPos.MutableBlockPos pos = otter.blockPosition().offset(random.nextIntBetweenInclusive(-RANGE, RANGE), 0,
					random.nextIntBetweenInclusive(-RANGE, RANGE)).mutable();
			if (!otter.level().hasChunkAt(pos) || !otter.isWithinHome(pos)) {
				continue;
			}
			for (int down = 0; down < DEEPEST && isWater(pos); down++) {
				if (!isWater(pos.below()) && otter.isWithinHome(pos)) {
					return pos.immutable();
				}
				pos.move(0, -1, 0);
			}
		}
		return null;
	}

	private boolean isWater(BlockPos pos) {
		return otter.level().getFluidState(pos).is(FluidTags.WATER);
	}

	@Override
	public boolean canContinueToUse() {
		return bed != null && ticks < GIVES_UP_AFTER && isFree();
	}

	@Override
	public void start() {
		ticks = 0;
		feeling = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (bed == null) {
			return;
		}
		double x = bed.getX() + 0.5;
		double z = bed.getZ() + 0.5;
		otter.getLookControl().setLookAt(x, bed.getY(), z);
		if (otter.distanceToSqr(x, bed.getY(), z) > REACH * REACH) {
			if (ticks % 20 == 0) {
				otter.getNavigation().moveTo(x, bed.getY(), z, 1.2);
			}
			ticks++;
			return;
		}
		otter.getNavigation().stop();
		ServerLevel level = (ServerLevel) otter.level();
		if (++feeling % 10 == 0) {
			level.sendParticles(ParticleTypes.BUBBLE, x, bed.getY() + 0.3, z, 8, 0.3, 0.1, 0.3, 0.02);
			SoundEvents.GRAVEL.hitSound().ifPresent(sound -> otter.playSound(sound, 0.4F, 1.2F));
		}
		if (feeling >= FEELS_ABOUT_FOR) {
			otter.bringUpFind(level);
			bed = null;
		}
	}

	@Override
	public void stop() {
		bed = null;
		otter.getNavigation().stop();
	}
}
