package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * Takes one piece of food that lies on dry ground with somebody close by, and makes off with it. What lies in water, by a
 * hopper or on a chest is on its way somewhere, and what lies where nobody is was not left for it.
 */
public final class StealFoodGoal extends Goal {
	private static final int LOOKS_EVERY = 40;
	private static final double SIGHT = 14;
	private static final double SOMEBODY_WITHIN = 12;
	private static final int GIVES_UP_AFTER = 160;
	private static final int RESTS_FOR = 400;
	/** One theft is enough for the whole flock for a while. */
	private static final int MERCY = 1200;
	private static final double FLOCK = 32;
	private final Seagull gull;
	private final Refusals refusals = new Refusals();
	private @Nullable ItemEntity food;
	private int ticks;

	StealFoodGoal(Seagull gull) {
		this.gull = gull;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isLeftLying(ItemEntity item) {
		return item.isAlive() && item.onGround() && !item.hasPickUpDelay() && !item.isInWater() && !item.isPassenger()
				&& item.getDeltaMovement().horizontalDistanceSqr() < 1e-4 && Seagull.wouldTake(item.getItem())
				&& gull.isWithinHome(item.blockPosition());
	}

	/** Whether something here gathers what falls. Asked for few items, for it reads some blocks. */
	public static boolean isCollected(Level level, ItemEntity item) {
		for (BlockPos pos : BlockPos.betweenClosed(item.blockPosition().offset(-1, -2, -1), item.blockPosition().offset(1, 0, 1))) {
			if (level.getBlockEntity(pos) instanceof Container || Shore.isWater(level, pos) && pos.getY() >= item.getBlockY()) {
				return true;
			}
		}
		return !level.getEntities(item, item.getBoundingBox().inflate(1.5), near -> near instanceof ContainerEntity).isEmpty();
	}

	private boolean isSomebodyNear(ItemEntity item) {
		return gull.level().getNearestPlayer(item.getX(), item.getY(), item.getZ(), SOMEBODY_WITHIN, EntitySelector.NO_SPECTATORS) != null;
	}

	@Override
	public boolean canUse() {
		if (!gull.wantsToSteal() || gull.isLeashed() || gull.isPassenger() || gull.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0
				|| !((ServerLevel) gull.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		food = gull.level().getEntitiesOfClass(ItemEntity.class, gull.getBoundingBox().inflate(SIGHT, 12, SIGHT),
						item -> isLeftLying(item) && !refusals.knows(gull, item.blockPosition()))
				.stream().sorted(Comparator.comparingDouble(gull::distanceToSqr)).limit(4)
				.filter(item -> isSomebodyNear(item) && !isCollected(gull.level(), item) && gull.hasLineOfSight(item)).findFirst().orElse(null);
		return food != null;
	}

	@Override
	public void start() {
		ticks = 0;
		gull.setResting(false);
		gull.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return food != null && ticks < GIVES_UP_AFTER && gull.wantsToSteal() && isLeftLying(food);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (food == null || !food.isAlive()) {
			return;
		}
		if (++ticks >= GIVES_UP_AFTER) {
			gull.contentFor(RESTS_FOR);
			return;
		}
		gull.getLookControl().setLookAt(food, 30, 30);
		double far = Math.hypot(food.getX() - gull.getX(), food.getZ() - gull.getZ());
		double height = gull.horizontalCollision ? gull.getY() + 2 : food.getY() + (far > 2 ? Math.min(3, far * 0.4) : -0.1);
		gull.getMoveControl().setWantedPosition(food.getX(), height, food.getZ(), 1);
		if (gull.getBoundingBox().inflate(0.4, 0.3, 0.4).intersects(food.getBoundingBox())) {
			take(food);
			food = null;
		}
	}

	private void take(ItemEntity item) {
		if (!isLeftLying(item) || isCollected(gull.level(), item) || !refusals.mayChange(gull, item.blockPosition())) {
			return;
		}
		gull.steal(item);
		gull.level().getEntitiesOfClass(Seagull.class, gull.getBoundingBox().inflate(FLOCK)).forEach(other -> other.contentFor(MERCY));
		var robbed = gull.level().getNearestPlayer(gull, SOMEBODY_WITHIN);
		gull.frighten(robbed == null ? gull.position() : robbed.position());
	}

	@Override
	public void stop() {
		food = null;
	}
}
