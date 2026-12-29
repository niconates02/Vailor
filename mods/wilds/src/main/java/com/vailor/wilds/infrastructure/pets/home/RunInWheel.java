package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.pets.PetGoods;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** By night it runs in a free wheel for a while. That does nothing but please it. */
final class RunInWheel extends Goal {
	private static final int LOOKS_EVERY = 100;
	private static final int SEES = 10;
	private static final int PATIENCE = 200;
	private static final int PLEASED_FOR = 2400;
	private static final double FLOOR = 0.13;
	private final Hamster hamster;
	private @Nullable BlockPos wheel;
	private boolean runs;
	private int ticks;
	private int lasts;
	private int notBefore;

	RunInWheel(Hamster hamster) {
		this.hamster = hamster;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFree() {
		return hamster.isTame() && hamster.isActiveNow() && !hamster.isOrderedToSit() && !hamster.isLeashed() && !hamster.isPassenger()
				&& !hamster.isInLove() && !hamster.isStuffed();
	}

	private boolean isWheel(BlockPos pos) {
		return hamster.level().getBlockState(pos).is(PetGoods.HAMSTER_WHEEL);
	}

	@Override
	public boolean canUse() {
		if (!isFree() || hamster.tickCount < notBefore || hamster.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		wheel = Nearby.closest(hamster.blockPosition(), SEES, 2, pos -> isWheel(pos) && hamster.isWithinHome(pos)
				&& !hamster.level().getBlockState(pos).getValue(HamsterWheelBlock.TURNING));
		notBefore = wheel == null ? hamster.tickCount + PATIENCE : 0;
		return wheel != null;
	}

	@Override
	public boolean canContinueToUse() {
		return wheel != null && isFree() && isWheel(wheel) && ticks < (runs ? lasts : PATIENCE);
	}

	@Override
	public void start() {
		runs = false;
		ticks = 0;
		lasts = 200 + hamster.getRandom().nextInt(300);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (wheel == null) {
			return;
		}
		Vec3 middle = Vec3.atBottomCenterOf(wheel).add(0, FLOOR, 0);
		if (!runs) {
			hamster.walkRightTo(middle, 1.2);
			if (hamster.position().closerThan(middle, 0.45)) {
				if (hamster.level().getBlockState(wheel).getValue(HamsterWheelBlock.TURNING)) {
					// Somebody was quicker.
					wheel = null;
					return;
				}
				runs = true;
				ticks = 0;
				hamster.getNavigation().stop();
				hamster.pose(true);
				HamsterWheelBlock.turn(hamster.level(), wheel);
			}
			return;
		}
		Direction front = hamster.level().getBlockState(wheel).getValue(HamsterWheelBlock.FACING);
		hamster.setPos(middle);
		hamster.setDeltaMovement(Vec3.ZERO);
		hamster.setYRot(front.getClockWise().toYRot());
		hamster.yBodyRot = hamster.yHeadRot = hamster.getYRot();
	}

	@Override
	public void stop() {
		if (runs) {
			hamster.pose(false);
			hamster.keeping().pleased(PLEASED_FOR);
			notBefore = hamster.tickCount + 600;
			if (wheel != null && isWheel(wheel)) {
				HamsterWheelBlock.rest(hamster.level(), wheel);
			}
		}
		wheel = null;
	}
}
