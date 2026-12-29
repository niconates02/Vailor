package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;

/** Lies flat in the sun where it happens to be, until somebody comes near or the sun goes. */
final class BaskGoal extends Goal {
	private static final int CHANCE = 100;
	private static final int SHORTEST = 200;
	private static final int LONGEST = 800;
	private static final double SHY_WITHIN = 4;
	private final Lizard lizard;
	private int left;

	BaskGoal(Lizard lizard) {
		this.lizard = lizard;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isInTheSun() {
		return lizard.level().isBrightOutside() && lizard.level().canSeeSky(lizard.blockPosition())
				&& !lizard.level().isRainingAt(lizard.blockPosition());
	}

	private boolean isDisturbed() {
		return lizard.getTarget() != null || lizard.hurtTime > 0 || lizard.level().getNearestPlayer(lizard.getX(), lizard.getY(),
				lizard.getZ(), SHY_WITHIN, player -> !player.isCrouching() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
						&& Noticing.notices(lizard, player, SHY_WITHIN)) != null;
	}

	@Override
	public boolean canUse() {
		return lizard.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0 && lizard.onGround() && isInTheSun() && !isDisturbed();
	}

	@Override
	public boolean canContinueToUse() {
		return --left > 0 && isInTheSun() && !isDisturbed();
	}

	@Override
	public void start() {
		left = reducedTickDelay(SHORTEST + lizard.getRandom().nextInt(LONGEST - SHORTEST));
		lizard.getNavigation().stop();
		lizard.setResting(true);
	}

	@Override
	public void stop() {
		lizard.setResting(false);
	}
}
