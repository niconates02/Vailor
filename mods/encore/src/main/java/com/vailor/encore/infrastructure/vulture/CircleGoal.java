package com.vailor.encore.infrastructure.vulture;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Flies wide, slow rings: over trouble for as long as that lasts, or now and then just to look around. */
final class CircleGoal extends Goal {
	private static final double RADIUS = 7;
	private static final double HEIGHT = 11;
	private static final int LOOKS_EVERY = 60;
	private static final int PATROLS_FOR = 500;
	/** One look in this many ends in a flight for no reason. */
	private static final int IDLE_CHANCE = 12;
	private final Vulture vulture;
	private Vec3 centre = Vec3.ZERO;
	private @Nullable Vec3 attracted;
	private double angle;
	private int left;

	CircleGoal(Vulture vulture) {
		this.vulture = vulture;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!vulture.isAwake() || vulture.isInWater() || vulture.isLeashed() || vulture.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		look();
		return attracted != null || vulture.getRandom().nextInt(IDLE_CHANCE) == 0;
	}

	private void look() {
		attracted = vulture.findTrouble();
		if (attracted != null) {
			centre = attracted;
		}
	}

	@Override
	public void start() {
		left = PATROLS_FOR;
		if (attracted == null) {
			centre = vulture.position();
		}
		angle = Mth.atan2(vulture.getZ() - centre.z, vulture.getX() - centre.x);
		vulture.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && vulture.isAwake() && !vulture.isLeashed();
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
		double x = centre.x + Math.cos(angle) * RADIUS;
		double z = centre.z + Math.sin(angle) * RADIUS;
		if (Mth.square(x - vulture.getX()) + Mth.square(z - vulture.getZ()) < 9 || vulture.horizontalCollision) {
			angle += 0.25;
		}
		// Above the ground here as well as there, so hills and trees are flown over.
		double floor = Math.max(centre.y, vulture.level().getHeight(Heightmap.Types.MOTION_BLOCKING, vulture.getBlockX(), vulture.getBlockZ()) - 4);
		vulture.getMoveControl().setWantedPosition(x, floor + HEIGHT, z, 1);
		vulture.getLookControl().setLookAt(x, floor + HEIGHT, z);
	}
}
