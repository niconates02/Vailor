package com.vailor.encore.infrastructure.crab;

import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Lifts its big claw to a player and waves. Nobody knows what it means by it. */
final class WaveGoal extends Goal {
	private static final int LASTS = 50;
	private final Crab crab;
	private final int every;
	private boolean asked;
	private @Nullable Player player;
	private int left;

	/** @param every ticks between two waves, on average, with a player near */
	WaveGoal(Crab crab, int every) {
		this.crab = crab;
		this.every = every;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		if (!asked && crab.getRandom().nextInt(reducedTickDelay(every)) != 0) {
			return false;
		}
		player = crab.level().getNearestPlayer(crab, 9);
		return crab.hasBigClaw() && !crab.isBaby() && crab.getTarget() == null && crab.stance() == Stance.NONE
				&& (asked || player != null && !player.isSpectator());
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && crab.hasBigClaw();
	}

	@Override
	public void start() {
		asked = false;
		left = reducedTickDelay(LASTS);
		crab.getNavigation().stop();
		crab.setStance(Stance.WAVING);
	}

	@Override
	public void tick() {
		left--;
		if (player != null) {
			crab.getLookControl().setLookAt(player);
		}
	}

	@Override
	public void stop() {
		if (crab.stance() == Stance.WAVING) {
			crab.setStance(Stance.NONE);
		}
	}
}
