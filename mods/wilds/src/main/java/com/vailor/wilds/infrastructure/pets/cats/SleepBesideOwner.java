package com.vailor.wilds.infrastructure.pets.cats;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** When its owner goes to bed it curls up at the foot of it. In the morning it may have brought something, by the game's own rules. */
final class SleepBesideOwner extends Goal {
	private static final double WITHIN = 10;
	private static final double HEIGHT_OF_BED = 9 / 16.0;
	private static final double LIES_WITHIN = 0.7;
	/** From then on the game lets the night pass. */
	private static final int SLEPT_WELL = 100;
	private final HouseCat cat;
	private @Nullable Player owner;
	private @Nullable BlockPos foot;
	private int slept;

	SleepBesideOwner(HouseCat cat) {
		this.cat = cat;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (!cat.isTame() || cat.isOrderedToSit() || cat.isLeashed() || cat.isPassenger() || !(cat.getOwner() instanceof Player player)
				|| !player.isSleeping() || cat.distanceToSqr(player) > WITHIN * WITHIN) {
			return false;
		}
		owner = player;
		BlockPos head = player.getSleepingPos().orElse(player.blockPosition());
		BlockState bed = cat.level().getBlockState(head);
		foot = bed.getOptionalValue(HorizontalDirectionalBlock.FACING).map(way -> head.relative(way.getOpposite())).orElse(head);
		return !isTaken();
	}

	private boolean isTaken() {
		return foot != null && !cat.level().getEntitiesOfClass(HouseCat.class, new AABB(foot), other -> other != cat && other.isResting()).isEmpty();
	}

	@Override
	public boolean canContinueToUse() {
		return owner != null && owner.isSleeping() && !cat.isOrderedToSit() && !cat.isLeashed();
	}

	@Override
	public void start() {
		slept = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (owner == null || foot == null) {
			return;
		}
		slept = Math.max(slept, owner.getSleepTimer());
		Vec3 place = Vec3.atBottomCenterOf(foot).add(0, HEIGHT_OF_BED, 0);
		if (cat.position().distanceTo(place) > LIES_WITHIN) {
			cat.setResting(false);
			cat.walkRightTo(place, 1.1);
		} else {
			cat.getNavigation().stop();
			cat.setResting(true);
		}
	}

	@Override
	public void stop() {
		boolean beside = cat.isResting();
		cat.setResting(false);
		cat.getNavigation().stop();
		if (beside && slept >= SLEPT_WELL && cat.level() instanceof ServerLevel level) {
			cat.keeping().pleased(SLEPT_WELL * 24);
			cat.bringMorningGift(level);
		}
		owner = null;
	}
}
