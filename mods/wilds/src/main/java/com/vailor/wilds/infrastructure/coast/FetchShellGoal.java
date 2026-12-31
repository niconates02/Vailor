package com.vailor.wilds.infrastructure.coast;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Goes down to the bottom, feels about there, and has a shell in its paws. The bottom stays as it was. */
final class FetchShellGoal extends Goal {
	private static final int EVERY = 700;
	/** A meal does it good, so a hurt one dives sooner. */
	private static final int EVERY_WHEN_HURT = 200;
	private static final int TRIES = 6;
	private static final int DEEPEST = 28;
	private static final double DIVES = 0.22;
	private static final int FEELS_ABOUT_FOR = 36;
	private static final int GIVES_UP_AFTER = 300;
	private final SeaOtter otter;
	private @Nullable Vec3 bed;
	private int feeling;
	private int ticks;

	FetchShellGoal(SeaOtter otter) {
		this.otter = otter;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFree() {
		return otter.isInWater() && !otter.isBaby() && !otter.hasShell() && !otter.isInLove() && !otter.isLeashed() && !otter.isPassenger();
	}

	@Override
	public boolean canUse() {
		if (!isFree() || !otter.isActiveNow() || otter.getRandom().nextInt(reducedTickDelay(otter.getHealth() < otter.getMaxHealth() ? EVERY_WHEN_HURT : EVERY)) != 0) {
			return false;
		}
		bed = findBed();
		return bed != null;
	}

	private @Nullable Vec3 findBed() {
		RandomSource random = otter.getRandom();
		for (int i = 0; i < TRIES; i++) {
			BlockPos.MutableBlockPos pos = otter.blockPosition().offset(random.nextIntBetweenInclusive(-3, 3), 0, random.nextIntBetweenInclusive(-3, 3)).mutable();
			if (!otter.level().hasChunkAt(pos) || !Shore.isWater(otter.level(), pos)) {
				continue;
			}
			int down = 0;
			while (down < DEEPEST && Shore.isWater(otter.level(), pos.below())) {
				pos.move(0, -1, 0);
				down++;
			}
			if (down > 1 && down < DEEPEST) {
				return Vec3.atBottomCenterOf(pos).add(0, 0.1, 0);
			}
		}
		return null;
	}

	@Override
	public void start() {
		ticks = 0;
		feeling = 0;
		otter.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return bed != null && ticks < GIVES_UP_AFTER && isFree();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (bed == null) {
			return;
		}
		if (feeling == 0 && otter.position().distanceTo(bed) > 1) {
			Swimming.towards(otter, bed, DIVES);
			return;
		}
		otter.setDeltaMovement(otter.getDeltaMovement().scale(0.7));
		otter.setXRot(40);
		if (++feeling % 9 == 0) {
			ServerLevel level = (ServerLevel) otter.level();
			level.sendParticles(ParticleTypes.BUBBLE, bed.x, bed.y + 0.3, bed.z, 6, 0.3, 0.1, 0.3, 0.02);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(bed).below())),
					bed.x, bed.y + 0.1, bed.z, 6, 0.2, 0.05, 0.2, 0.05);
		}
		if (feeling >= FEELS_ABOUT_FOR) {
			otter.setShell(true);
			bed = null;
		}
	}

	@Override
	public void stop() {
		bed = null;
	}
}
