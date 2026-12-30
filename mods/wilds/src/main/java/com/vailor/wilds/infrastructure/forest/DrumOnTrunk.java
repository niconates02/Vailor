package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Flight;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.pets.Trees;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Flies to a trunk, drums there for a while, and goes to another. Spends the night on one, silent. */
final class DrumOnTrunk extends Goal {
	private static final int EVERY = 200;
	private static final int ROOSTS_EVERY = 80;
	private static final int RANGE = 10;
	private static final int UP = 5;
	private static final int PATIENCE = 160;
	/** Ticks the head goes to and fro: as long as the sound. */
	private static final int ROLL = 16;
	private static final double LANDS_FROM = 1.4;
	private static final double SPEED = 0.16;
	private final Woodpecker bird;
	private @Nullable BlockPos log;
	private @Nullable BlockPos last;
	private Direction out = Direction.NORTH;
	private int flown;
	private int stays;
	private int nextRoll;
	private int rolling;

	DrumOnTrunk(Woodpecker bird) {
		this.bird = bird;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isLog(BlockPos pos) {
		return bird.level().getBlockState(pos).is(BlockTags.LOGS);
	}

	/** The free side of a trunk, well off the ground, or null. */
	private @Nullable Direction freeSide(BlockPos pos) {
		if (!isLog(pos) || !isLog(pos.below()) || !isLog(pos.above()) || !bird.isWithinHome(pos)) {
			return null;
		}
		for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(bird.getRandom())) {
			BlockPos beside = pos.relative(side);
			if (bird.level().isEmptyBlock(beside) && bird.level().isEmptyBlock(beside.below()) && bird.level().isEmptyBlock(beside.above())
					&& bird.level().getEntitiesOfClass(Woodpecker.class, new AABB(beside), other -> other != bird).isEmpty()) {
				return Trees.isWild(bird.level(), pos) ? side : null;
			}
		}
		return null;
	}

	@Override
	public boolean canUse() {
		int every = bird.isActiveNow() ? EVERY : ROOSTS_EVERY;
		if (Flight.isAloft(bird) || bird.isBaby() || bird.isInLove() || bird.isLeashed()
				|| bird.getRandom().nextInt(reducedTickDelay(every)) != 0) {
			return false;
		}
		log = Nearby.closest(bird.blockPosition().above(3), RANGE, UP, pos -> (last == null || !last.closerThan(pos, 3)) && freeSide(pos) != null);
		// One tree is better than none.
		last = null;
		if (log == null) {
			return false;
		}
		out = freeSide(log);
		if (out == null) {
			return false;
		}
		BlockPos beside = log.relative(out);
		return bird.getNavigation().moveTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 0, 1);
	}

	@Override
	public void start() {
		flown = 0;
		stays = 300 + bird.getRandom().nextInt(300);
		nextRoll = 20;
		rolling = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return log != null && flown < PATIENCE && (stays > 0 || !bird.isActiveNow()) && isLog(log);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (log == null) {
			return;
		}
		double away = 0.5 + bird.getBbWidth() / 2 + 0.01;
		Vec3 hold = Vec3.atBottomCenterOf(log).add(out.getStepX() * away, 0.2, out.getStepZ() * away);
		Vec3 way = hold.subtract(bird.position());
		if (!bird.isClinging() && way.length() > LANDS_FROM) {
			flown++;
			if (bird.getNavigation().isDone() && flown % 10 == 0) {
				BlockPos beside = log.relative(out);
				bird.getNavigation().moveTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 0, 1);
			}
			return;
		}
		bird.getNavigation().stop();
		bird.setDeltaMovement(way.length() > SPEED ? way.normalize().scale(SPEED) : way);
		bird.resetFallDistance();
		bird.faceTrunk(out.getOpposite());
		if (way.length() > 0.1) {
			flown++;
			return;
		}
		flown = 0;
		stays--;
		if (!bird.isClinging()) {
			Gestures.set(bird, Gestures.HIGH, true);
		}
		bird.setResting(!bird.isActiveNow());
		if (rolling > 0) {
			chip();
			if (--rolling == 0) {
				Gestures.set(bird, Gestures.THREAT, false);
				Gestures.set(bird, Gestures.HIGH, true);
				nextRoll = 50 + bird.getRandom().nextInt(80);
			}
		} else if (bird.isActiveNow() && --nextRoll <= 0) {
			rolling = ROLL;
			bird.drum();
		}
	}

	private void chip() {
		if (rolling % 4 == 0) {
			Vec3 bark = Vec3.atCenterOf(log).add(out.getStepX() * 0.55, 0.1, out.getStepZ() * 0.55);
			((ServerLevel) bird.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bird.level().getBlockState(log)),
					bark.x, bark.y, bark.z, 2, 0.05, 0.05, 0.05, 0.02);
		}
	}

	@Override
	public void stop() {
		last = log;
		log = null;
		bird.setResting(false);
		Gestures.set(bird, Gestures.THREAT, false);
		Gestures.set(bird, Gestures.HIGH, false);
		bird.getNavigation().stop();
	}
}
