package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * From a perch over the water: watch, hover, plunge, and back to the perch to eat. It takes a real fish if a small
 * one swims there, and otherwise a minnow nobody else would have noticed, so no river is ever fished empty.
 */
final class DiveForFish extends Goal {
	private enum Step { TO_PERCH, WATCH, TO_WATER, HOVER, PLUNGE, RISE, BACK, EAT }

	private static final int EVERY = 60;
	private static final int RANGE = 14;
	private static final int UP = 6;
	/** How far from the perch it looks for water, along the four sides. */
	private static final int LEANS_OUT = 5;
	private static final double HOVERS_AT = 3;
	private static final int HOVERS_FOR = 25;
	/** So long it shifts with the fish below. After that the fish may still get away. */
	private static final int FOLLOWS_FOR = 18;
	private static final int PATIENCE = 200;
	private static final double DROPS = 0.85;
	private static final double REACH = 1.8;
	private final Kingfisher bird;
	private @Nullable BlockPos perch;
	/** The water block at the surface it dives into. */
	private @Nullable BlockPos water;
	private Step step = Step.TO_PERCH;
	private int ticks;
	private int watches;
	private PerchFlight flight;
	private boolean over;

	DiveForFish(Kingfisher bird) {
		this.bird = bird;
		flight = new PerchFlight(bird);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		return !bird.isBaby() && !bird.isInLove() && !bird.isLeashed();
	}

	@Override
	public boolean canUse() {
		if (!isFree() || !bird.isHungry() || !bird.isActiveNow() || bird.isInWater()
				|| bird.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		BlockPos here = bird.blockPosition();
		perch = Nearby.closest(here, RANGE, UP, pos -> isPerch(pos, 2));
		if (perch == null) {
			perch = Nearby.closest(here, RANGE, UP, pos -> isPerch(pos, 0));
		}
		water = perch == null ? null : waterBelow(perch, 0);
		return water != null;
	}

	/** A branch, a post or the bank, with water below it. */
	private boolean isPerch(BlockPos pos, int height) {
		BlockState state = bird.level().getBlockState(pos);
		if (state.isAir() || !state.getFluidState().isEmpty() || !bird.level().isEmptyBlock(pos.above()) || !bird.isWithinHome(pos)) {
			return false;
		}
		boolean carries = state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.FENCES)
				|| height == 0 && state.isFaceSturdy(bird.level(), pos, Direction.UP) && Spawning.isBank(bird.level(), pos, LEANS_OUT);
		return carries && waterBelow(pos, height) != null;
	}

	/** The surface nearest to a perch that lies at least so far below it, with room to hover over. */
	private @Nullable BlockPos waterBelow(BlockPos from, int height) {
		for (int out = 1; out <= LEANS_OUT; out++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos.MutableBlockPos pos = from.above().relative(side, out).mutable();
				for (int down = 0; down <= 7 && bird.level().isEmptyBlock(pos); down++) {
					pos.move(Direction.DOWN);
				}
				if (isWater(pos) && from.getY() - pos.getY() >= height && hasRoomAbove(pos)) {
					return pos.immutable();
				}
			}
		}
		return null;
	}

	private boolean isWater(BlockPos pos) {
		return bird.level().getFluidState(pos).is(FluidTags.WATER);
	}

	private boolean hasRoomAbove(BlockPos pos) {
		for (int up = 1; up <= HOVERS_AT + 1; up++) {
			if (!bird.level().isEmptyBlock(pos.above(up))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void start() {
		over = false;
		flight = new PerchFlight(bird);
		watches = 40 + bird.getRandom().nextInt(120);
		go(Step.TO_PERCH);
	}

	private void go(Step next) {
		step = next;
		ticks = 0;
		bird.getNavigation().stop();
		Gestures.set(bird, Gestures.HIGH, next == Step.HOVER);
		Gestures.set(bird, Gestures.THREAT, next == Step.PLUNGE);
		Gestures.set(bird, Gestures.LOW, next == Step.RISE || next == Step.BACK || next == Step.EAT);
	}

	@Override
	public boolean canContinueToUse() {
		return !over && isFree() && perch != null && water != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (perch == null || water == null || over) {
			return;
		}
		if (++ticks > PATIENCE) {
			over = true;
			return;
		}
		Vec3 surface = Vec3.atBottomCenterOf(water).add(0, 0.9, 0);
		switch (step) {
			case TO_PERCH -> {
				if (flight.flyTo(perch)) {
					go(Step.WATCH);
				}
			}
			case WATCH -> {
				bird.getLookControl().setLookAt(surface.x, surface.y, surface.z, 20, 60);
				if (ticks >= watches) {
					aim();
					go(Step.TO_WATER);
				}
			}
			case TO_WATER -> {
				if (ticks % 10 == 0) {
					aim();
				}
				Vec3 high = surface.add(0, HOVERS_AT, 0);
				bird.getMoveControl().setWantedPosition(high.x, high.y, high.z, 1);
				if (bird.position().distanceTo(high) < 0.9) {
					go(Step.HOVER);
				}
			}
			case HOVER -> {
				if (ticks < FOLLOWS_FOR) {
					aim();
				}
				hold(surface.add(0, HOVERS_AT, 0));
				if (ticks >= HOVERS_FOR) {
					go(Step.PLUNGE);
				}
			}
			case PLUNGE -> plunge(surface);
			case RISE -> {
				bird.setDeltaMovement(bird.getDeltaMovement().multiply(0.5, 0, 0.5).add(0, 0.35, 0));
				if (!bird.isInWater() && bird.getY() > surface.y + 0.6) {
					go(Step.BACK);
				}
			}
			case BACK -> {
				if (flight.flyTo(perch)) {
					go(Step.EAT);
				}
			}
			case EAT -> {
				if (ticks % 8 == 0) {
					bird.playSound(SoundEvents.PARROT_EAT, 0.4F, 1.3F);
				}
				over = ticks >= 32;
			}
		}
	}

	/** At the fish it has seen, if that is anywhere near. */
	private void aim() {
		LivingEntity fish = bird.getTarget();
		if (fish == null || perch == null || !fish.isInWater() || fish.position().distanceTo(Vec3.atCenterOf(perch)) > RANGE) {
			return;
		}
		BlockPos.MutableBlockPos top = fish.blockPosition().mutable();
		while (isWater(top.above()) && top.getY() < fish.getY() + 3) {
			top.move(Direction.UP);
		}
		if (isWater(top) && hasRoomAbove(top)) {
			water = top.immutable();
		}
	}

	/** Stands still in the air, looking down. */
	private void hold(Vec3 at) {
		Vec3 way = at.subtract(bird.position());
		bird.setDeltaMovement(way.scale(0.3).add(0, 0.05 * Mth.sin(ticks * 0.6F), 0));
		bird.setNoGravity(true);
		bird.setXRot(60);
	}

	private void plunge(Vec3 surface) {
		LivingEntity fish = bird.getTarget();
		Vec3 aim = fish != null && fish.isInWater() && fish.position().subtract(surface).horizontalDistance() < 2 ? fish.position() : surface;
		Vec3 way = aim.subtract(bird.position());
		bird.setNoGravity(false);
		bird.setDeltaMovement(Math.clamp(way.x * 0.3, -0.3, 0.3), -DROPS, Math.clamp(way.z * 0.3, -0.3, 0.3));
		if (bird.isInWater() || ticks > 30) {
			strike((ServerLevel) bird.level(), fish);
		}
	}

	private void strike(ServerLevel level, @Nullable LivingEntity fish) {
		bird.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.4F, 1.5F);
		level.sendParticles(ParticleTypes.SPLASH, bird.getX(), bird.getY(1) + 0.2, bird.getZ(), 18, 0.15, 0.1, 0.15, 0.2);
		if (fish != null && bird.distanceTo(fish) < REACH) {
			bird.doHurtTarget(level, fish);
		}
		bird.setTarget(null);
		bird.setAppetite(new Appetite(level.getGameTime() + Kingfisher.MEAL));
		bird.heal(2);
		go(Step.RISE);
	}

	@Override
	public void stop() {
		Gestures.set(bird, Gestures.HIGH, false);
		Gestures.set(bird, Gestures.THREAT, false);
		Gestures.set(bird, Gestures.LOW, false);
		bird.setNoGravity(false);
		bird.getNavigation().stop();
		perch = null;
		water = null;
	}
}
