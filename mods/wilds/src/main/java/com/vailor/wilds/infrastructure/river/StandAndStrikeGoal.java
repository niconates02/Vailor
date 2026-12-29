package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.LevelReader;

/**
 * Wades out, freezes, and waits. A fish that swims within reach is speared. If they keep their distance
 * it takes a few slow steps after them, and while fish are about it goes on waiting for a real one. Where
 * there are none it ends up with something too small for anyone else to have seen, so it never starves in
 * an empty river.
 */
final class StandAndStrikeGoal extends MoveToBlockGoal {
	private static final int SHORTEST_WAIT = 400;
	private static final int LONGEST_WAIT = 900;
	private static final double REACH = 2.8;
	/** Ticks it stands like a statue before it strikes. */
	private static final int FREEZES_FOR = 25;
	/** Ticks out of reach before it wades after a fish. */
	private static final int PATIENCE = 100;
	/** Head thrown back, it swallows the thing whole. */
	private static final int SWALLOWS_FOR = 30;
	private final Heron heron;
	private int waits;
	private int swallows;
	private int still;

	StandAndStrikeGoal(Heron heron) {
		super(heron, 0.8, 16, 4);
		this.heron = heron;
	}

	private boolean isFree() {
		return !heron.isBaby() && (heron.isHungry() || swallows > 0) && heron.isActiveNow() && !heron.isInLove();
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(60 + mob.getRandom().nextInt(100));
	}

	@Override
	public boolean canUse() {
		swallows = 0;
		return isFree() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && tryTicks <= 500 && (swallows > 0 || waits > 0) && isValidTarget(mob.level(), blockPos);
	}

	@Override
	public double acceptedDistance() {
		return 1.4;
	}

	@Override
	public void start() {
		super.start();
		waits = heron.getRandom().nextIntBetweenInclusive(SHORTEST_WAIT, LONGEST_WAIT);
		still = 0;
	}

	@Override
	public void tick() {
		if (swallows > 0) {
			swallows--;
			return;
		}
		super.tick();
		if (!isReachedTarget()) {
			still = 0;
			return;
		}
		still++;
		waits--;
		heron.getNavigation().stop();
		Gestures.set(heron, Gestures.LOW, true);
		LivingEntity fish = heron.getTarget();
		if (fish != null) {
			heron.getLookControl().setLookAt(fish, 30, 60);
			if (still >= FREEZES_FOR && heron.distanceTo(fish) < REACH) {
				strike(fish.getX(), fish.getY(), fish.getZ());
				heron.doHurtTarget((ServerLevel) heron.level(), fish);
			} else if (still >= PATIENCE) {
				wadeAfter(fish);
			}
		} else if (waits <= 0 && hasFishAbout()) {
			waits = SHORTEST_WAIT;
			tryTicks = 0;
		} else if (waits <= 0) {
			heron.setAppetite(new Appetite(heron.level().getGameTime() + Heron.MEAL));
			strike(heron.getX() + heron.getForward().x, blockPos.getY() + 1, heron.getZ() + heron.getForward().z);
		}
	}

	/** Whether there is a fish worth waiting for, seen or not. It never takes the last few. */
	private boolean hasFishAbout() {
		double range = heron.getAttributeValue(Attributes.FOLLOW_RANGE);
		return heron.level().getEntitiesOfClass(LivingEntity.class, heron.getBoundingBox().inflate(range, range / 2, range),
				fish -> fish.isAlive() && fish.is(Heron.PREY)).size() > Heron.LEAVES;
	}

	private void wadeAfter(LivingEntity fish) {
		still = 0;
		BlockPos floor = fish.blockPosition().below();
		if (isValidTarget(heron.level(), floor)) {
			blockPos = floor;
			tryTicks = 0;
			Gestures.set(heron, Gestures.LOW, false);
		}
	}

	private void strike(double x, double y, double z) {
		heron.swingForAttack(InteractionHand.MAIN_HAND);
		heron.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.5F, 1.2F);
		((ServerLevel) heron.level()).sendParticles(ParticleTypes.SPLASH, x, y + 0.5, z, 15, 0.2, 0.1, 0.2, 0.15);
		Gestures.set(heron, Gestures.LOW, false);
		Gestures.set(heron, Gestures.HIGH, true);
		swallows = SWALLOWS_FOR;
	}

	@Override
	public void stop() {
		super.stop();
		swallows = 0;
		Gestures.set(heron, Gestures.LOW, false);
		Gestures.set(heron, Gestures.HIGH, false);
	}

	/** Water it can stand in, or the very edge. */
	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		if (!level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
			return false;
		}
		BlockPos feet = pos.above();
		return level.getFluidState(feet).is(FluidTags.WATER) ? level.isEmptyBlock(feet.above()) && level.isEmptyBlock(feet.above(2))
				: level.isEmptyBlock(feet) && Spawning.isBank(level, pos, 1);
	}
}
