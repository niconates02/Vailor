package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Now and then drives itself up out of the water, turns over in the air and comes down with a splash. */
final class LeapGoal extends Goal {
	private static final int LONGEST = 200;
	private static final double FALL = 0.05;
	private final SeaAnimal animal;
	private final int oneIn;
	private final double up;
	private final double along;
	private final double splash;
	private boolean asked;
	private Vec3 heading = Vec3.ZERO;
	private int surface;
	private int ticks;
	private boolean out;
	private boolean landed;

	/**
	 * @param oneIn  about how many ticks between two leaps
	 * @param up     blocks per tick upwards while it gathers speed; decides how far out it comes
	 * @param along  blocks per tick forwards
	 * @param splash blocks from its side at which others still feel the splash
	 */
	LeapGoal(SeaAnimal animal, int oneIn, double up, double along, double splash) {
		this.animal = animal;
		this.oneIn = oneIn;
		this.up = up;
		this.along = along;
		this.splash = splash;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** Leaps at the next chance instead of waiting for the mood. */
	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		if (!asked && animal.getRandom().nextInt(reducedTickDelay(oneIn)) != 0) {
			return false;
		}
		return animal.isInWater() && !animal.isVehicle() && !animal.isResting() && animal.getTarget() == null && hasRoom();
	}

	/** Deep water here and where it will land, and nothing overhead. */
	private boolean hasRoom() {
		heading = Vec3.directionFromRotation(0, animal.getYRot());
		BlockPos here = animal.blockPosition();
		surface = Waters.surface(animal.level(), here);
		int deep = Mth.ceil(animal.getBbHeight());
		if (surface - animal.getY() < deep) {
			return false;
		}
		for (int step = 0; step <= 2; step++) {
			BlockPos at = BlockPos.containing(animal.getX() + heading.x * along * 12 * step, surface,
					animal.getZ() + heading.z * along * 12 * step);
			if (!animal.level().hasChunkAt(at) || !Waters.isWater(animal.level(), at.below())
					|| !Waters.isWater(animal.level(), at.below(deep))) {
				return false;
			}
			for (int above = 0; above <= deep + 1; above++) {
				if (!animal.level().getBlockState(at.above(above)).isAir()) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < LONGEST && !(landed && animal.getY() < surface - animal.getBbHeight());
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
		animal.getNavigation().stop();
		animal.setStance(Stance.LEAPING);
	}

	@Override
	public void tick() {
		ticks++;
		Vec3 now = animal.getDeltaMovement();
		if (!out && animal.getY() + animal.getBbHeight() * 0.6 < surface) {
			animal.setDeltaMovement(now.lerp(new Vec3(heading.x * along, up, heading.z * along), 0.3));
		} else {
			out = true;
			if (animal.isInWater()) {
				animal.setDeltaMovement(now.add(0, -FALL, 0));
			}
			if (!landed && now.y < -0.1 && animal.getY() < surface - 0.2) {
				landed = true;
				animal.setStance(Stance.NONE);
				Waters.splash((ServerLevel) animal.level(), animal, splash, splash * 0.12);
			}
		}
		Vec3 going = animal.getDeltaMovement();
		animal.setXRot((float) Math.clamp(-Mth.atan2(going.y, Math.max(0.12, going.horizontalDistance())) * Mth.RAD_TO_DEG, -70, 70));
	}

	@Override
	public void stop() {
		animal.setStance(Stance.NONE);
		animal.setXRot(0);
	}
}
