package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.EnumSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;

/** Shuffles down into the sand until little of it shows, and stays there a while. */
class DigInGoal extends Goal {
	private final SeaAnimal animal;
	private final int shortest;
	private final int longest;
	private final int pause;
	private int left;
	private long notBefore;

	/** @param pause ticks it stays out before it digs in again */
	DigInGoal(SeaAnimal animal, int shortest, int longest, int pause) {
		this.animal = animal;
		this.shortest = shortest;
		this.longest = longest;
		this.pause = pause;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** Whether it feels like hiding. Asked every other tick while it does nothing better. */
	boolean wantsTo() {
		return true;
	}

	/** Whether it has reason to stay down for longer. */
	boolean mustStay() {
		return false;
	}

	private boolean isOnSand() {
		return animal.onGround() && animal.getBlockStateOn().is(BlockTags.SAND);
	}

	@Override
	public boolean canUse() {
		return animal.level().getGameTime() >= notBefore && isOnSand() && animal.getTarget() == null && !animal.isInLove() && wantsTo();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && animal.hurtTime == 0 && animal.getBlockStateOn().is(BlockTags.SAND);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		left = shortest + animal.getRandom().nextInt(longest - shortest + 1);
		animal.getNavigation().stop();
		animal.setStance(Stance.BURIED);
		// The sound and dust of a block being broken, though none is.
		animal.level().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, animal.blockPosition(), Block.getId(animal.getBlockStateOn()));
	}

	@Override
	public void tick() {
		left--;
		if (left <= 1 && mustStay()) {
			left = 20;
		}
		animal.setDeltaMovement(0, Math.min(0, animal.getDeltaMovement().y) - 0.02, 0);
		animal.setXRot(0);
	}

	/** Comes out at once. */
	void comeOut() {
		left = 0;
	}

	@Override
	public void stop() {
		animal.setStance(Stance.NONE);
		notBefore = animal.level().getGameTime() + pause;
	}
}
