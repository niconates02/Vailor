package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Creeps up on prey, each hunter from its own side, and sprints the last stretch. A player is warned
 * first: it stops, shows its teeth and growls, and whoever backs away in time is let go.
 */
public final class StalkGoal extends Goal {
	private static final int WARNS_FOR = 35;
	private static final double LETS_GO_BEYOND = 9;
	private static final int BITES_EVERY = 25;
	/** Radians between the paths of two hunters. */
	private static final double SPREAD = 0.7;
	private final WildAnimal animal;
	private final double creeping;
	private final double sprinting;
	private final double pounceWithin;
	private final SoundEvent warning;
	private int ticks;
	private int untilBite;
	private int untilPath;
	private boolean sprints;
	private boolean warned;
	private double side;

	public StalkGoal(WildAnimal animal, double creeping, double sprinting, double pounceWithin, SoundEvent warning) {
		this.animal = animal;
		this.creeping = creeping;
		this.sprinting = sprinting;
		this.pounceWithin = pounceWithin;
		this.warning = warning;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = animal.getTarget();
		return target != null && target.isAlive() && !animal.isBaby();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		LivingEntity target = animal.getTarget();
		ticks = 0;
		untilBite = 0;
		untilPath = 0;
		side = (Math.floorMod(animal.getId(), 3) - 1) * SPREAD;
		// Whoever struck first needs no warning.
		warned = !(target instanceof Player) || animal.getLastHurtByMob() == target;
		sprints = target instanceof Player;
		animal.setResting(false);
		if (!warned) {
			animal.getNavigation().stop();
			animal.makeSound(warning);
			Gestures.set(animal, Gestures.THREAT, true);
		}
	}

	@Override
	public void tick() {
		LivingEntity target = animal.getTarget();
		if (target == null) {
			return;
		}
		animal.getLookControl().setLookAt(target, 30, 30);
		double distance = animal.distanceTo(target);
		if (!warned) {
			if (distance > LETS_GO_BEYOND) {
				animal.giveUp();
			} else if (++ticks >= WARNS_FOR) {
				warned = true;
				Gestures.set(animal, Gestures.THREAT, false);
			}
			return;
		}
		// Sprints once close, or once the prey has noticed and runs.
		sprints |= distance < pounceWithin || animal.getLastHurtByMob() == target
				|| distance < pounceWithin * 2 && target.getDeltaMovement().horizontalDistance() > 0.15;
		Gestures.set(animal, Gestures.LOW, !sprints);
		if (--untilPath <= 0) {
			untilPath = 5 + animal.getRandom().nextInt(5);
			Vec3 to = sprints ? target.position() : around(target);
			if (!animal.getNavigation().moveTo(to.x, to.y, to.z, sprints ? sprinting : creeping)) {
				animal.getNavigation().moveTo(target, sprints ? sprinting : creeping);
			}
		}
		untilBite--;
		if (untilBite <= 0 && animal.isWithinMeleeAttackRange(target) && animal.getSensing().hasLineOfSight(target)) {
			untilBite = BITES_EVERY;
			animal.swingForAttack(InteractionHand.MAIN_HAND);
			animal.doHurtTarget((ServerLevel) animal.level(), target);
		}
	}

	/** A point near the prey on this hunter's side, closing in as it comes nearer. */
	private Vec3 around(LivingEntity target) {
		Vec3 back = animal.position().subtract(target.position());
		return target.position().add(back.yRot((float) side).scale(0.6));
	}

	@Override
	public void stop() {
		Gestures.set(animal, Gestures.THREAT, false);
		Gestures.set(animal, Gestures.LOW, false);
		animal.getNavigation().stop();
	}
}
