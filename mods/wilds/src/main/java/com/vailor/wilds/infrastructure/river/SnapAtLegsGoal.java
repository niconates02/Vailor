package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Snap;
import com.vailor.wilds.domain.river.Snap.Phase;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Carries out a {@link Snap} against whoever nearly steps on it. */
final class SnapAtLegsGoal extends Goal {
	private final SnappingTurtle turtle;
	private @Nullable Player leg;
	private Snap snap = new Snap();

	SnapAtLegsGoal(SnappingTurtle turtle) {
		this.turtle = turtle;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean minds(Player player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator() && !player.isHolding(turtle::isFood);
	}

	@Override
	public boolean canUse() {
		if (turtle.isBaby() || turtle.isCalm() || turtle.isLeashed()) {
			return false;
		}
		leg = turtle.level().getNearestPlayer(turtle.getX(), turtle.getY(), turtle.getZ(), Snap.TOO_CLOSE,
				player -> EntitySelector.NO_SPECTATORS.test(player) && Noticing.notices(turtle, player, Snap.TOO_CLOSE));
		return leg != null && minds(leg);
	}

	@Override
	public boolean canContinueToUse() {
		return leg != null && minds(leg) && snap.phase() != Phase.OVER && !turtle.isCalm();
	}

	@Override
	public void start() {
		snap = new Snap();
		turtle.setResting(false);
		turtle.getNavigation().stop();
		turtle.makeSound(SnappingTurtle.HISS);
		Gestures.set(turtle, Gestures.THREAT, true);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (leg == null) {
			return;
		}
		turtle.getLookControl().setLookAt(leg.getX(), leg.getY() + 0.3, leg.getZ(), 30, 30);
		if (snap.tick(turtle.distanceTo(leg)) == Phase.SNAPPING) {
			turtle.swingForAttack(InteractionHand.MAIN_HAND);
			turtle.doHurtTarget((ServerLevel) turtle.level(), leg);
			snap.bitten();
			turtle.giveUp();
		}
	}

	@Override
	public void stop() {
		Gestures.set(turtle, Gestures.THREAT, false);
		leg = null;
	}
}
