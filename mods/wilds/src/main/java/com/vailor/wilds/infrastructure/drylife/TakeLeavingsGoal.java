package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Hungry, it goes right up to a piece of meat that somebody left behind, and eats one. */
final class TakeLeavingsGoal extends Goal {
	private static final int LOOKS_EVERY = 20;
	private static final double SIGHT = 20;
	private static final int GIVES_UP_AFTER = 300;
	private final WildDog dog;
	private final Refusals refusals = new Refusals();
	private @Nullable ItemEntity food;
	private int ticks;

	TakeLeavingsGoal(WildDog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (dog.isBaby() || dog.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || dog.isLeashed() || dog.getTarget() != null
				|| !dog.isHungry() || !((ServerLevel) dog.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		food = dog.level().getEntitiesOfClass(ItemEntity.class, dog.getBoundingBox().inflate(SIGHT, SIGHT / 2, SIGHT),
						item -> !refusals.knows(dog, item.blockPosition()) && dog.isLeftForIt(item))
				.stream().min(Comparator.comparingDouble(dog::distanceToSqr)).orElse(null);
		return food != null;
	}

	@Override
	public boolean canContinueToUse() {
		return food != null && dog.getTarget() == null && dog.isLeftForIt(food);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public void tick() {
		if (food == null) {
			return;
		}
		dog.getLookControl().setLookAt(food, 30, 30);
		dog.walkRightTo(food.position(), 1);
		if (dog.getBoundingBox().inflate(0.4, 0.4, 0.4).intersects(food.getBoundingBox())) {
			if (dog.isLeftForIt(food) && refusals.mayChange(dog, food.blockPosition())) {
				ItemStack rest = food.getItem().copy();
				ItemStack piece = rest.split(1);
				if (rest.isEmpty()) {
					food.discard();
				} else {
					food.setItem(rest);
				}
				dog.eatTogether(piece);
			}
			food = null;
		} else if (++ticks >= GIVES_UP_AFTER) {
			// Out of reach. It does not stand below it all night.
			refusals.remember(dog, food.blockPosition());
			food = null;
		}
	}

	@Override
	public void stop() {
		food = null;
		dog.getNavigation().stop();
	}
}
