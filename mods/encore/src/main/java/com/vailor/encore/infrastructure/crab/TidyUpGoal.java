package com.vailor.encore.infrastructure.crab;

import com.vailor.core.game.LandRights;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Cleans up food that has been lying about for a little while, one piece at a time. */
final class TidyUpGoal extends Goal {
	private static final int LEFT_LYING_FOR = 60;
	private static final int FULL_FOR = 1200;
	private static final double SMELLS = 10;
	private static final double REACH = 1.6;
	private static final int ASKS_PER_LOOK = 3;
	private final Crab crab;
	private final LandRights rights = new LandRights();
	private @Nullable ItemEntity scrap;
	private long fullUntil;

	TidyUpGoal(Crab crab) {
		this.crab = crab;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (crab.level().getGameTime() < fullUntil || crab.getRandom().nextInt(reducedTickDelay(20)) != 0
				|| !(crab.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		scrap = level.getEntitiesOfClass(ItemEntity.class, crab.getBoundingBox().inflate(SMELLS, 3, SMELLS),
						item -> item.getAge() > LEFT_LYING_FOR && crab.isFood(item.getItem())
								&& !rights.wasRefused(level, item.blockPosition(), 0)).stream()
				.sorted(Comparator.comparingDouble(crab::distanceToSqr)).limit(ASKS_PER_LOOK)
				.filter(item -> rights.allow(level, item.blockPosition(), crab)).findFirst().orElse(null);
		return scrap != null && crab.getNavigation().moveTo(scrap, 1.2);
	}

	@Override
	public boolean canContinueToUse() {
		return scrap != null && scrap.isAlive() && !crab.getNavigation().isDone();
	}

	@Override
	public void tick() {
		if (scrap != null && crab.distanceTo(scrap) < REACH && crab.level() instanceof ServerLevel level) {
			if (!rights.allow(level, scrap.blockPosition(), crab)) {
				scrap = null;
				return;
			}
			ItemStack rest = scrap.getItem().copy();
			rest.shrink(1);
			if (rest.isEmpty()) {
				scrap.discard();
			} else {
				scrap.setItem(rest);
			}
			crab.heal(2);
			crab.playSound(SoundEvents.GENERIC_EAT.value(), 0.4F, 1.6F);
			fullUntil = crab.level().getGameTime() + FULL_FOR;
			scrap = null;
		}
	}

	@Override
	public void stop() {
		scrap = null;
		crab.getNavigation().stop();
	}
}
