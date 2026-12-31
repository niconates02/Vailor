package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.phys.Vec3;

/**
 * The small fish that swim with a whale shark. It lends each of them a goal and takes it back when they part,
 * so a fish that never met one is untouched. A leader brings its own school along.
 */
final class Retinue {
	private static final TagKey<EntityType<?>> COMPANIONS = AnimalType.animalTag("swims_with_whale_sharks");
	private static final int LOOKS_EVERY = 60;
	private static final int MOST = 6;
	private static final double SIGHT = 12;
	private static final double LOST = 24;
	private final OpenSeaAnimal giant;
	private final List<SwimAlong> fish = new ArrayList<>();

	Retinue(OpenSeaAnimal giant) {
		this.giant = giant;
	}

	void tick() {
		if ((giant.tickCount + giant.getId()) % LOOKS_EVERY != 0) {
			return;
		}
		fish.removeIf(one -> {
			boolean gone = !one.stays();
			if (gone) {
				one.partWays();
			}
			return gone;
		});
		if (fish.size() >= MOST || !giant.isInWater()) {
			return;
		}
		for (AbstractFish other : giant.level().getEntitiesOfClass(AbstractFish.class, giant.getBoundingBox().inflate(SIGHT), this::maySwimAlong)) {
			if (fish.size() >= MOST) {
				return;
			}
			SwimAlong goal = new SwimAlong(other, giant, fish.size());
			other.getGoalSelector().addGoal(3, goal);
			fish.add(goal);
		}
	}

	private boolean maySwimAlong(AbstractFish other) {
		return other.isAlive() && other.isInWater() && other.is(COMPANIONS) && !other.fromBucket() && !other.isNoAi() && !follows(other)
				&& other.getGoalSelector().getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() instanceof SwimAlong);
	}

	private static boolean follows(AbstractFish other) {
		return other instanceof AbstractSchoolingFish school && school.isFollower();
	}

	int size() {
		return fish.size();
	}

	void disband() {
		fish.forEach(SwimAlong::partWays);
		fish.clear();
	}

	/** Keeps its own place beside the giant. */
	private static final class SwimAlong extends Goal {
		private static final double PACE = 1.8;
		/** The giant is nearly as fast as a small fish, so whoever lies behind has to hurry. */
		private static final double HURRY = 3.2;
		private static final double BEHIND = 4;
		private final AbstractFish self;
		private final OpenSeaAnimal giant;
		private final double bearing;
		private final double lift;
		private int untilLook;

		private SwimAlong(AbstractFish self, OpenSeaAnimal giant, int place) {
			this.self = self;
			this.giant = giant;
			bearing = place * 2.4;
			lift = giant.getBbHeight() * (0.2 + place % 3 * 0.4);
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private boolean stays() {
			return self.isAlive() && !self.isRemoved() && giant.isAlive() && !giant.isRemoved() && self.level() == giant.level() && !follows(self)
					&& self.distanceToSqr(giant) < LOST * LOST;
		}

		private void partWays() {
			self.getGoalSelector().removeGoal(this);
		}

		@Override
		public boolean canUse() {
			return stays() && self.isInWater() && giant.isInWater();
		}

		@Override
		public void start() {
			untilLook = 0;
		}

		@Override
		public void tick() {
			if (--untilLook > 0) {
				return;
			}
			untilLook = adjustedTickDelay(10);
			double reach = giant.getBbWidth() * 0.5 + 0.9;
			// A little ahead of its place, for the giant swims on meanwhile.
			Vec3 at = giant.position().add(giant.getDeltaMovement().multiply(20, 0, 20))
					.add(Mth.cos((float) bearing) * reach, lift, Mth.sin((float) bearing) * reach);
			self.getNavigation().moveTo(at.x, at.y, at.z, self.distanceToSqr(at) > BEHIND * BEHIND ? HURRY : PACE);
		}
	}
}
