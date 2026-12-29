package com.vailor.encore.infrastructure.crab;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import java.util.EnumSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;

/** When somebody runs up, it shuffles down into the ground until little of it shows, and stays there while they are about. */
final class DigInGoal extends Goal {
	private static final TagKey<Block> SOFT = TagKey.create(Registries.BLOCK, EncoreMod.id("crabs_dig_in"));
	private static final int SHORTEST = 100;
	private static final int LONGEST = 200;
	/** Ticks it stays out before it digs in again. */
	private static final int PAUSE = 40;
	private final Crab crab;
	private int left;
	private long notBefore;

	DigInGoal(Crab crab) {
		this.crab = crab;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return crab.level().getGameTime() >= notBefore && crab.onGround() && crab.getBlockStateOn().is(SOFT)
				&& crab.getTarget() == null && !crab.isInLove() && crab.isRushedAt();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && crab.hurtTime == 0 && crab.getBlockStateOn().is(SOFT);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		left = SHORTEST + crab.getRandom().nextInt(LONGEST - SHORTEST + 1);
		crab.getNavigation().stop();
		crab.setStance(Stance.BURIED);
		// The sound and dust of a block being broken, though none is.
		crab.level().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, crab.blockPosition(), Block.getId(crab.getBlockStateOn()));
	}

	@Override
	public void tick() {
		left--;
		if (left <= 1 && crab.isRushedAt()) {
			left = 20;
		}
		crab.setDeltaMovement(0, Math.min(0, crab.getDeltaMovement().y) - 0.02, 0);
		crab.setXRot(0);
	}

	@Override
	public void stop() {
		crab.setStance(Stance.NONE);
		notBefore = crab.level().getGameTime() + PAUSE;
	}
}
