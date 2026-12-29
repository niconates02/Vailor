package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shut in under the ice, gnaws a hole through it from below. The frost closes it again in time. */
final class OpenBreathingHoleGoal extends Goal {
	private static final int LOOK_EVERY = 80;
	private static final int GNAWS = 60;
	private static final int GIVES_UP = 300;
	private static final int OPEN_WATER_WITHIN = 7;
	private final WildAnimal animal;
	private final Refusals refusals = new Refusals();
	private @Nullable BlockPos ice;
	private int ticks;
	private int gnawed;

	OpenBreathingHoleGoal(WildAnimal animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (animal.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0 || !animal.isInWater() || animal.getTarget() != null
				|| !((ServerLevel) animal.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		BlockPos lid = new BlockPos(animal.getBlockX(), Waters.surface(animal.level(), animal.blockPosition()), animal.getBlockZ());
		if (!isIce(lid) || refusals.knows(animal, lid) || !animal.level().isEmptyBlock(lid.above())) {
			return false;
		}
		// One hole serves a whole stretch of ice.
		for (BlockPos pos : BlockPos.betweenClosed(lid.offset(-OPEN_WATER_WITHIN, 0, -OPEN_WATER_WITHIN),
				lid.offset(OPEN_WATER_WITHIN, 0, OPEN_WATER_WITHIN))) {
			if (Waters.isWater(animal.level(), pos)) {
				return false;
			}
		}
		ice = lid.immutable();
		return true;
	}

	private boolean isIce(BlockPos pos) {
		return animal.level().getBlockState(pos).is(Blocks.ICE);
	}

	@Override
	public boolean canContinueToUse() {
		return ice != null && ticks < GIVES_UP && isIce(ice) && !refusals.knows(animal, ice);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		gnawed = 0;
		animal.getNavigation().stop();
	}

	@Override
	public void tick() {
		ticks++;
		Vec3 under = Vec3.atBottomCenterOf(ice).subtract(0, animal.getBbHeight() + 0.05, 0);
		Vec3 left = under.subtract(animal.position());
		animal.setDeltaMovement(left.scale(0.15));
		animal.setXRot(-50);
		if (left.length() > 0.6) {
			return;
		}
		gnawed++;
		animal.level().destroyBlockProgress(animal.getId(), ice, gnawed * 10 / GNAWS);
		if (gnawed % 12 == 0) {
			animal.playSound(SoundEvents.FOX_BITE, 0.6F, 0.7F);
		}
		if (gnawed >= GNAWS && refusals.mayChange(animal, ice)) {
			animal.level().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, ice, Block.getId(animal.level().getBlockState(ice)));
			animal.level().setBlockAndUpdate(ice, Blocks.WATER.defaultBlockState());
		}
	}

	@Override
	public void stop() {
		if (ice != null) {
			animal.level().destroyBlockProgress(animal.getId(), ice, -1);
		}
		ice = null;
		animal.setXRot(0);
	}
}
