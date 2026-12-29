package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.jungle.Stalk;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Carries out a {@link Stalk}. Its growl and the crouch are the warnings. */
final class StalkPlayer extends Goal {
	/** A growl carries this far, so only ticks within it count as a warning. */
	private static final double EARSHOT = 12;
	/** Half of the view in front of someone, as a cosine: about 55 degrees to each side. */
	private static final double FACING = 0.57;
	private final Tiger tiger;
	private Stalk stalk = new Stalk();
	private boolean growled;

	StalkPlayer(Tiger tiger) {
		this.tiger = tiger;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return tiger.getTarget() instanceof Player target && target.isAlive() && !tiger.isOpenFight();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && stalk.phase() != Stalk.Phase.OVER;
	}

	@Override
	public void start() {
		stalk = new Stalk();
		growled = false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	static boolean isFacing(LivingEntity target, Tiger tiger) {
		Vec3 way = tiger.getEyePosition().subtract(target.getEyePosition()).normalize();
		return target.getViewVector(1).dot(way) > FACING && target.hasLineOfSight(tiger);
	}

	@Override
	public void tick() {
		LivingEntity target = tiger.getTarget();
		if (target == null) {
			return;
		}
		double distance = tiger.distanceTo(target);
		if (!growled && distance < EARSHOT) {
			growled = true;
			tiger.playSound(Tiger.GROWL, 1, 1);
		}
		Stalk.Phase before = stalk.phase();
		Stalk.Phase phase = stalk.tick(distance, isFacing(target, tiger), growled && distance < EARSHOT);
		boolean fresh = phase != before;
		tiger.getLookControl().setLookAt(target, 30, 30);
		tiger.setCreeping(phase == Stalk.Phase.CREEPING || phase == Stalk.Phase.FROZEN);
		switch (phase) {
			case CREEPING -> {
				if (fresh || tiger.tickCount % 10 == 0) {
					tiger.getNavigation().moveTo(target, 0.75);
				}
			}
			case FROZEN -> tiger.getNavigation().stop();
			case BACKING_OFF -> {
				if (fresh || tiger.getNavigation().isDone()) {
					Vec3 away = DefaultRandomPos.getPosAway(tiger, 12, 5, target.position());
					if (away != null) {
						tiger.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
					}
				}
			}
			case POUNCING -> pounce(target, fresh);
			case OVER -> tiger.giveUp();
		}
	}

	private void pounce(LivingEntity target, boolean first) {
		if (first) {
			tiger.playSound(Tiger.ROAR, 1.2F, 1);
			Vec3 way = target.position().subtract(tiger.position()).multiply(1, 0, 1);
			tiger.setDeltaMovement(way.normalize().scale(Math.min(0.9, way.length() * 0.22)).add(0, 0.32, 0));
		} else if (tiger.onGround() && tiger.tickCount % 5 == 0) {
			tiger.getNavigation().moveTo(target, 1.6);
		}
		if (tiger.isWithinMeleeAttackRange(target) && tiger.getSensing().hasLineOfSight(target)) {
			tiger.swingForAttack(InteractionHand.MAIN_HAND);
			tiger.doHurtTarget((ServerLevel) tiger.level(), target);
			stalk.struck();
		}
	}

	@Override
	public void stop() {
		tiger.setCreeping(false);
		tiger.getNavigation().stop();
	}
}
