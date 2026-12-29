package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Swallowing;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** An old catfish vacuums up what has been lying in the water for a long time. See {@link Swallowing}. */
final class SwallowLostGoal extends Goal {
	private static final int LOOKS_EVERY = 60;
	private static final double SIGHT = 14;
	private static final double RUSH = 0.15;
	private static final int GIVES_UP_AFTER = 300;
	private final Catfish catfish;
	private final Refusals refusals = new Refusals();
	private @Nullable ItemEntity lost;
	private int ticks;

	SwallowLostGoal(Catfish catfish) {
		this.catfish = catfish;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean wants(ItemEntity item) {
		return item.isAlive() && item.isInWater() && Swallowing.takes(item.tickCount, catfish.swallowed().size());
	}

	@Override
	public boolean canUse() {
		if (!catfish.isOld() || !catfish.isInWater() || catfish.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0
				|| !((ServerLevel) catfish.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		lost = catfish.level().getEntitiesOfClass(ItemEntity.class, catfish.getBoundingBox().inflate(SIGHT),
						item -> wants(item) && !refusals.knows(catfish, item.blockPosition()))
				.stream().min(Comparator.comparingDouble(catfish::distanceToSqr)).orElse(null);
		return lost != null;
	}

	@Override
	public boolean canContinueToUse() {
		return lost != null && wants(lost) && ticks < GIVES_UP_AFTER;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (lost == null) {
			return;
		}
		catfish.getLookControl().setLookAt(lost, 30, 30);
		if (catfish.distanceTo(lost) < 4) {
			StraightAhead.rush(catfish, lost.getBoundingBox().getCenter(), RUSH);
		} else if (ticks % 15 == 0) {
			catfish.getNavigation().moveTo(lost, 1);
		}
		ticks++;
		if (catfish.getBoundingBox().inflate(0.5).intersects(lost.getBoundingBox())) {
			if (!refusals.mayChange(catfish, lost.blockPosition())) {
				lost = null;
				return;
			}
			catfish.swingForAttack(InteractionHand.MAIN_HAND);
			catfish.swallow(lost.getItem().copy());
			lost.discard();
			lost = null;
		}
	}

	@Override
	public void stop() {
		lost = null;
		catfish.getNavigation().stop();
	}
}
