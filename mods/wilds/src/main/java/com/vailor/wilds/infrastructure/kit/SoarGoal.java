package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Flies wide, slow rings by day: over whatever attracts it for as long as that lasts, or now and then
 * just to look around. The animal needs a flying move control and a FLYING_SPEED.
 */
public final class SoarGoal extends Goal {
	private static final int LOOKS_EVERY = 60;
	private static final int PATROLS_FOR = 500;
	private final WildAnimal bird;
	private final double radius;
	private final double height;
	private final int idleChance;
	private final Supplier<@Nullable Vec3> attraction;
	private Vec3 centre = Vec3.ZERO;
	private @Nullable Vec3 attracted;
	private double angle;
	private int left;

	/**
	 * @param idleChance one look in this many ends in a flight for no reason
	 * @param attraction where to circle, or null. Asked every few seconds
	 */
	public SoarGoal(WildAnimal bird, double radius, double height, int idleChance, Supplier<@Nullable Vec3> attraction) {
		this.bird = bird;
		this.radius = radius;
		this.height = height;
		this.idleChance = idleChance;
		this.attraction = attraction;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!bird.isActiveNow() || bird.isInWater() || bird.isLeashed()
				|| bird.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		look();
		return attracted != null || bird.getRandom().nextInt(idleChance) == 0;
	}

	private void look() {
		attracted = attraction.get();
		if (attracted != null) {
			centre = attracted;
		}
	}

	@Override
	public void start() {
		left = PATROLS_FOR;
		if (attracted == null) {
			centre = bird.position();
		}
		angle = Mth.atan2(bird.getZ() - centre.z, bird.getX() - centre.x);
		bird.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && bird.isActiveNow() && !bird.isLeashed();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (left % LOOKS_EVERY == 0) {
			look();
			if (attracted != null) {
				left = Math.max(left, 2 * LOOKS_EVERY);
			}
		}
		double x = centre.x + Math.cos(angle) * radius;
		double z = centre.z + Math.sin(angle) * radius;
		if (Mth.square(x - bird.getX()) + Mth.square(z - bird.getZ()) < 9 || bird.horizontalCollision) {
			angle += 0.25;
		}
		// Above the ground here as well as there, so hills and trees are flown over.
		double floor = Math.max(centre.y,
				bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING, bird.getBlockX(), bird.getBlockZ()) - 4);
		bird.getMoveControl().setWantedPosition(x, floor + height, z, 1);
		bird.getLookControl().setLookAt(x, floor + height, z);
	}
}
