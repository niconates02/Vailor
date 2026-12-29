package com.vailor.wilds.infrastructure;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Threat;
import java.util.EnumSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How a thrumhorn's body carries out its herd's mood. Defending uses the vanilla melee goal. */
final class HerdGoals {
	private HerdGoals() {
	}

	/** Runs from the threat. While the adults defend, the young run. */
	static final class Flee extends Goal {
		private static final double SPEED = 1.7;
		private final Thrumhorn animal;

		Flee(Thrumhorn animal) {
			this.animal = animal;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private boolean shouldRun() {
			return animal.mood() == HerdMood.FLEEING || animal.mood() == HerdMood.DEFENDING && animal.isBaby();
		}

		private boolean run() {
			Threat threat = animal.threat();
			Vec3 away = threat == null
					? DefaultRandomPos.getPos(animal, 12, 6)
					: DefaultRandomPos.getPosAway(animal, 16, 7, new Vec3(threat.at().x(), threat.at().y(), threat.at().z()));
			return away != null && animal.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
		}

		@Override
		public boolean canUse() {
			return shouldRun() && run();
		}

		@Override
		public void start() {
			// One or two voices, not a chorus.
			if (animal.getRandom().nextInt(3) == 0) {
				animal.makeSound(WildsSounds.THRUMHORN_ALARM);
			}
		}

		@Override
		public boolean canContinueToUse() {
			return shouldRun() && (!animal.getNavigation().isDone() || run());
		}

		@Override
		public void stop() {
			animal.getNavigation().stop();
		}
	}

	/** Stands still, silent, head up, facing the threat. */
	static final class Watch extends Goal {
		private final Thrumhorn animal;

		Watch(Thrumhorn animal) {
			this.animal = animal;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return animal.mood() == HerdMood.WATCHING;
		}

		@Override
		public void start() {
			animal.getNavigation().stop();
		}

		@Override
		public void tick() {
			Threat threat = animal.threat();
			if (threat != null) {
				animal.getLookControl().setLookAt(threat.at().x(), threat.at().y() + 1, threat.at().z());
			}
		}
	}

	/** Drifts back when the others have moved on. */
	static final class KeepTogether extends Goal {
		private static final double TOO_FAR = 10;
		private static final double CLOSE_ENOUGH = 5;
		private final Thrumhorn animal;

		KeepTogether(Thrumhorn animal) {
			this.animal = animal;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private @Nullable Spot centre() {
			Herd herd = animal.herd();
			return herd == null || herd.size() < 2 ? null : herd.centre().orElse(null);
		}

		private boolean within(double distance, Spot centre) {
			return new Spot(animal.getX(), animal.getY(), animal.getZ()).within(distance, centre);
		}

		@Override
		public boolean canUse() {
			if (animal.mood() != HerdMood.GRAZING || animal.getRandom().nextInt(reducedTickDelay(20)) != 0) {
				return false;
			}
			Spot centre = centre();
			return centre != null && !within(TOO_FAR, centre)
					&& animal.getNavigation().moveTo(centre.x(), centre.y(), centre.z(), 1.0);
		}

		@Override
		public boolean canContinueToUse() {
			if (animal.mood() != HerdMood.GRAZING || animal.getNavigation().isDone()) {
				return false;
			}
			Spot centre = centre();
			return centre != null && !within(CLOSE_ENOUGH, centre);
		}

		@Override
		public void stop() {
			animal.getNavigation().stop();
		}
	}

	/** Crops the grass without destroying it. */
	static final class Graze extends Goal {
		private final Thrumhorn animal;
		private int ticksLeft;

		Graze(Thrumhorn animal) {
			this.animal = animal;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return animal.mood() == HerdMood.GRAZING
					&& animal.getRandom().nextInt(reducedTickDelay(80)) == 0
					&& animal.level().getBlockState(animal.blockPosition().below()).is(BlockTags.ANIMALS_SPAWNABLE_ON);
		}

		@Override
		public void start() {
			ticksLeft = reducedTickDelay(80 + animal.getRandom().nextInt(120));
			animal.getNavigation().stop();
			animal.setHeadDown(true);
		}

		@Override
		public boolean canContinueToUse() {
			return ticksLeft > 0 && animal.mood() == HerdMood.GRAZING;
		}

		@Override
		public void tick() {
			ticksLeft--;
		}

		@Override
		public void stop() {
			animal.setHeadDown(false);
		}
	}
}
