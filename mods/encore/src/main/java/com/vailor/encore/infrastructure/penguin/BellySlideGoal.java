package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import com.vailor.encore.infrastructure.animal.Places;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Drops on its belly and shoots across ice and snow, twice as fast as it can waddle. */
final class BellySlideGoal extends Goal {
	private static final TagKey<Block> SLIPPERY = TagKey.create(Registries.BLOCK, EncoreMod.id("penguins_slide_on"));
	private static final int LONGEST = 80;
	private static final double SPEED = 0.38;
	private static final int RUN_UP = 5;
	private final Penguin penguin;
	private final int oneIn;
	private Vec3 heading = Vec3.ZERO;
	private int ticks;
	private boolean asked;

	BellySlideGoal(Penguin penguin, int oneIn) {
		this.penguin = penguin;
		this.oneIn = oneIn;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private static boolean isSlippery(Level level, BlockPos pos) {
		return level.getBlockState(pos).is(SLIPPERY);
	}

	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		boolean scared = penguin.getLastHurtByMob() != null && penguin.hurtTime > 0;
		if (!asked && !scared && penguin.getRandom().nextInt(reducedTickDelay(oneIn)) != 0) {
			return false;
		}
		if (!penguin.onGround() || penguin.isInWater() || penguin.isBaby() || !isSlippery(penguin.level(), penguin.getOnPos())) {
			return false;
		}
		float start = penguin.getYRot();
		for (int turn = 0; turn < 360; turn += 45) {
			Vec3 way = Vec3.directionFromRotation(0, start + (turn / 45 % 2 == 0 ? turn / 2F : -turn / 2F - 22));
			if (isClear(way)) {
				heading = way;
				return true;
			}
		}
		return false;
	}

	/** Ice, snow or water for the first few blocks, with nothing in the way and no drop. */
	private boolean isClear(Vec3 way) {
		for (int i = 1; i <= RUN_UP; i++) {
			BlockPos at = BlockPos.containing(penguin.position().add(way.scale(i)).add(0, 0.2, 0));
			boolean smooth = isSlippery(penguin.level(), at.below()) || Places.isWater(penguin.level(), at.below());
			if (!smooth || !penguin.level().getBlockState(at).getCollisionShape(penguin.level(), at).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < LONGEST && !penguin.isInWater() && !penguin.horizontalCollision
				&& (!penguin.onGround() || isSlippery(penguin.level(), penguin.getOnPos()));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		asked = false;
		ticks = 0;
		penguin.getNavigation().stop();
		penguin.setStance(Stance.SLIDING);
		penguin.setYRot((float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90);
		penguin.yBodyRot = penguin.yHeadRot = penguin.getYRot();
	}

	@Override
	public void tick() {
		ticks++;
		// Pushes off, then lets it run out.
		double pace = SPEED * Math.min(1, ticks / 8.0) * Math.min(1, (LONGEST - ticks) / 25.0);
		penguin.setDeltaMovement(heading.x * pace, penguin.getDeltaMovement().y, heading.z * pace);
	}

	@Override
	public void stop() {
		penguin.setStance(Stance.NONE);
	}
}
