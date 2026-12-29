package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.jungle.Bluff;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Carries out a {@link Bluff} against whoever stands too close or hurt the family. */
final class BluffCharge extends Goal {
	private static final double TOO_CLOSE = 5;
	private static final int LOOKS_EVERY = 10;
	private static final int BEAT_EVERY = 20;
	private final Gorilla gorilla;
	private @Nullable LivingEntity intruder;
	private Bluff bluff = new Bluff(false);
	private int ticks;

	BluffCharge(Gorilla gorilla) {
		this.gorilla = gorilla;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean minds(Player player) {
		return !player.isCreative() && !player.isSpectator() && !player.isCrouching() && !player.isHolding(gorilla::isFood);
	}

	@Override
	public boolean canUse() {
		if (!gorilla.isSilverback() || gorilla.isLeashed()) {
			return false;
		}
		LivingEntity attacker = gorilla.getTarget();
		if (attacker != null && attacker.isAlive()) {
			intruder = attacker;
			return true;
		}
		if (gorilla.isCalm() || gorilla.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		intruder = gorilla.level().getNearestPlayer(gorilla.getX(), gorilla.getY(), gorilla.getZ(), TOO_CLOSE,
				player -> EntitySelector.NO_SPECTATORS.test(player) && Noticing.notices(gorilla, player, TOO_CLOSE));
		return intruder instanceof Player player && minds(player) && gorilla.getSensing().hasLineOfSight(player);
	}

	@Override
	public boolean canContinueToUse() {
		return intruder != null && intruder.isAlive() && bluff.phase() != Bluff.Phase.OVER
				&& !(intruder instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	@Override
	public void start() {
		bluff = new Bluff(gorilla.getTarget() == intruder);
		ticks = 0;
		gorilla.setResting(false);
		gorilla.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (intruder == null) {
			return;
		}
		Bluff.Phase before = bluff.phase();
		Bluff.Phase phase = bluff.tick(gorilla.distanceTo(intruder), intruder.isCrouching());
		gorilla.setBeating(phase == Bluff.Phase.CHEST_BEATING);
		gorilla.getLookControl().setLookAt(intruder, 30, 30);
		switch (phase) {
			case CHEST_BEATING -> {
				if (ticks++ % BEAT_EVERY == 0) {
					gorilla.playSound(Gorilla.CHEST_BEAT, 1.5F, 1);
				}
			}
			case CHARGING -> {
				if (before != phase) {
					gorilla.playSound(Gorilla.ROAR, 1.5F, 1);
				}
				run(1.9);
			}
			case LAST_CHANCE -> gorilla.getNavigation().stop();
			case STRIKING -> {
				run(1.6);
				if (gorilla.isWithinMeleeAttackRange(intruder) && gorilla.getSensing().hasLineOfSight(intruder)) {
					gorilla.swingForAttack(InteractionHand.MAIN_HAND);
					gorilla.doHurtTarget((ServerLevel) gorilla.level(), intruder);
					bluff.struck();
				}
			}
			case OVER -> gorilla.getNavigation().stop();
		}
	}

	private void run(double speed) {
		if (gorilla.tickCount % 5 == 0 || gorilla.getNavigation().isDone()) {
			gorilla.getNavigation().moveTo(intruder, speed);
		}
	}

	/** Having made its point, it leaves everyone alone for a while. */
	@Override
	public void stop() {
		gorilla.setBeating(false);
		gorilla.giveUp();
		intruder = null;
	}
}
