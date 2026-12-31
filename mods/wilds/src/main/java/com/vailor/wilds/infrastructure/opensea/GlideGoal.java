package com.vailor.wilds.infrastructure.opensea;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/** The ordinary life of a large fish: on and on through the upper water, near its own kind if there are any. */
final class GlideGoal extends Goal {
	private static final int THINKS_EVERY = 20;
	private static final double SIGHT = 32;
	private final OpenSeaAnimal fish;
	private final Helm helm;
	private final double below;
	private final double near;

	/**
	 * @param below blocks between its back and the surface
	 * @param near  blocks from another of its kind that are close enough
	 */
	GlideGoal(OpenSeaAnimal fish, Helm helm, double below, double near) {
		this.fish = fish;
		this.helm = helm;
		this.below = below;
		this.near = near;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return fish.isInWater();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		helm.take(below);
	}

	@Override
	public void tick() {
		if ((fish.tickCount + fish.getId()) % THINKS_EVERY == 0) {
			boolean feeding = fish.act() == OpenSeaAnimal.Act.FEEDING;
			helm.keepBelow(feeding ? 0.8 : below);
			OpenSeaAnimal friend = company();
			if (friend != null && fish.distanceTo(friend) > near) {
				helm.headFor(friend.getX(), friend.getZ());
				helm.levelWith(friend);
			} else if (fish.getRandom().nextInt(3) == 0) {
				helm.bend(fish.getRandom().nextInt(61) - 30);
			}
		}
		helm.steer(1);
	}

	/** The young keep to a grown one. Of two grown ones the younger number follows, or they would chase each other. */
	private @Nullable OpenSeaAnimal company() {
		OpenSeaAnimal nearest = null;
		for (OpenSeaAnimal other : fish.level().getEntitiesOfClass(fish.getClass(), fish.getBoundingBox().inflate(SIGHT), e -> e != fish && !e.isBaby())) {
			if ((fish.isBaby() || other.getId() < fish.getId()) && (nearest == null || fish.distanceToSqr(other) < fish.distanceToSqr(nearest))) {
				nearest = other;
			}
		}
		return nearest;
	}
}
