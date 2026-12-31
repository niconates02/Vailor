package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Now and then it drives itself up out of the water and falls back flat. */
final class BreachGoal extends Goal {
	private static final int LONGEST = 160;
	private static final double UP = 0.7;
	private static final double ALONG = 0.3;
	private static final double FALL = 0.05;
	private static final int DEEP = 3;
	private static final int HIGH = 4;
	private final OpenSeaAnimal fish;
	private final int oneIn;
	private final SoundEvent splash;
	private boolean asked;
	private Vec3 heading = Vec3.ZERO;
	private int surface;
	private int ticks;
	private boolean out;
	private boolean landed;

	/** @param oneIn about how many ticks between two leaps */
	BreachGoal(OpenSeaAnimal fish, int oneIn, SoundEvent splash) {
		this.fish = fish;
		this.oneIn = oneIn;
		this.splash = splash;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** Leaps at the next chance instead of waiting for the mood. */
	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		return (asked || fish.getRandom().nextInt(reducedTickDelay(oneIn)) == 0) && fish.isInWater() && !fish.isVehicle() && hasRoom();
	}

	/** Deep water here and where it will land, and nothing overhead. */
	private boolean hasRoom() {
		heading = Vec3.directionFromRotation(0, fish.getYRot());
		surface = OpenWater.surface(fish.level(), fish.blockPosition());
		if (surface - fish.getY() < 1.5) {
			return false;
		}
		for (int step = 0; step <= 2; step++) {
			BlockPos at = BlockPos.containing(fish.getX() + heading.x * 4 * step, surface, fish.getZ() + heading.z * 4 * step);
			if (!fish.level().hasChunkAt(at) || !OpenWater.isWater(fish.level(), at.below()) || !OpenWater.isWater(fish.level(), at.below(DEEP))) {
				return false;
			}
			for (int above = 0; above < HIGH; above++) {
				if (!fish.level().getBlockState(at.above(above)).isAir()) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < LONGEST && !(landed && fish.getY() < surface - 1.2);
	}

	@Override
	public boolean isInterruptable() {
		return false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		asked = false;
		ticks = 0;
		out = false;
		landed = false;
		fish.setAct(Act.LEAPING);
	}

	@Override
	public void tick() {
		ticks++;
		Vec3 now = fish.getDeltaMovement();
		if (!out && fish.getY() + fish.getBbHeight() * 0.6 < surface) {
			fish.setDeltaMovement(now.lerp(new Vec3(heading.x * ALONG, UP, heading.z * ALONG), 0.3));
		} else {
			if (!out) {
				out = true;
				burst();
			}
			if (fish.isInWater()) {
				fish.setDeltaMovement(now.add(0, -FALL, 0));
			}
			if (!landed && now.y < -0.1 && fish.getY() < surface - 0.2) {
				landed = true;
				fish.setAct(Act.NONE);
				burst();
			}
		}
		Vec3 going = fish.getDeltaMovement();
		// It comes down on its belly, not on its nose.
		double nose = Mth.atan2(going.y, Math.max(0.15, going.horizontalDistance())) * Mth.RAD_TO_DEG;
		fish.setXRot(Mth.approachDegrees(fish.getXRot(), (float) -Math.clamp(nose, -20, 65), 9));
	}

	private void burst() {
		OpenWater.splash((ServerLevel) fish.level(), fish);
		fish.playSound(splash, 1.5F, 0.9F + fish.getRandom().nextFloat() * 0.2F);
	}

	@Override
	public void stop() {
		fish.setAct(Act.NONE);
	}
}
