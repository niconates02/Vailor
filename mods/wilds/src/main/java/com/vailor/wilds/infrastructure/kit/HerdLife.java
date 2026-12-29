package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.Threat;
import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How an animal's body carries out its herd's mood. */
public final class HerdLife {
	private HerdLife() {
	}

	/** Runs from the threat. While the adults defend, the young run. */
	public static final class Flee extends Goal {
		private final WildAnimal animal;
		private final HerdBond bond;
		private final double speed;
		private final SoundEvent alarm;

		public Flee(WildAnimal animal, HerdBond bond, double speed, SoundEvent alarm) {
			this.animal = animal;
			this.bond = bond;
			this.speed = speed;
			this.alarm = alarm;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private boolean shouldRun() {
			return !animal.isTame()
					&& (bond.mood() == HerdMood.FLEEING || bond.mood() == HerdMood.DEFENDING && animal.isBaby());
		}

		private boolean run() {
			Threat threat = bond.threat();
			Vec3 away = threat == null ? DefaultRandomPos.getPos(animal, 14, 6)
					: DefaultRandomPos.getPosAway(animal, 18, 7, new Vec3(threat.at().x(), threat.at().y(), threat.at().z()));
			return away != null && animal.getNavigation().moveTo(away.x, away.y, away.z, speed);
		}

		@Override
		public boolean canUse() {
			return shouldRun() && run();
		}

		@Override
		public void start() {
			animal.setResting(false);
			// One or two voices, not a chorus.
			if (animal.getRandom().nextInt(3) == 0) {
				animal.makeSound(alarm);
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

	/** Stands still with its head up, facing what worries the herd. */
	public static final class Watch extends Goal {
		private final WildAnimal animal;
		private final HerdBond bond;

		public Watch(WildAnimal animal, HerdBond bond) {
			this.animal = animal;
			this.bond = bond;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return bond.mood() == HerdMood.WATCHING;
		}

		@Override
		public void start() {
			animal.getNavigation().stop();
		}

		@Override
		public void tick() {
			Threat threat = bond.threat();
			if (threat != null) {
				animal.getLookControl().setLookAt(threat.at().x(), threat.at().y() + 1, threat.at().z());
			}
		}
	}

	/** Drifts back when the others have moved on. */
	public static final class KeepTogether extends Goal {
		private static final double CLOSE_ENOUGH = 5;
		private final WildAnimal animal;
		private final HerdBond bond;
		private final double looseness;
		private final Supplier<@Nullable WildAnimal> leader;

		/** @param leader whom to follow, or null for the middle of the herd */
		public KeepTogether(WildAnimal animal, HerdBond bond, double looseness, Supplier<@Nullable WildAnimal> leader) {
			this.animal = animal;
			this.bond = bond;
			this.looseness = looseness;
			this.leader = leader;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		private @Nullable Vec3 where() {
			WildAnimal first = leader.get();
			if (first != null) {
				return first == animal ? null : first.position();
			}
			Herd herd = bond.herd();
			Spot centre = herd == null || herd.size() < 2 ? null : herd.centre().orElse(null);
			return centre == null ? null : new Vec3(centre.x(), centre.y(), centre.z());
		}

		@Override
		public boolean canUse() {
			if (bond.mood() != HerdMood.GRAZING || animal.isTame()
					|| animal.getRandom().nextInt(reducedTickDelay(30)) != 0) {
				return false;
			}
			Vec3 where = where();
			return where != null && animal.distanceToSqr(where) > looseness * looseness
					&& animal.getNavigation().moveTo(where.x, where.y, where.z, 1);
		}

		@Override
		public boolean canContinueToUse() {
			Vec3 where = bond.mood() == HerdMood.GRAZING && !animal.getNavigation().isDone() ? where() : null;
			return where != null && animal.distanceToSqr(where) > CLOSE_ENOUGH * CLOSE_ENOUGH;
		}

		@Override
		public void stop() {
			animal.getNavigation().stop();
		}
	}
}
