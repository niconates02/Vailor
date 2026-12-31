package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.pets.PickFruit;
import com.vailor.wilds.infrastructure.pets.Trees;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Two flights: one to a ripe pod to eat, a later one to a bare trunk to plant. A wild toucan keeps to
 * grown trees, so farms are safe from it. A tame one also visits farms, and lets the beans fall.
 */
final class SpreadCocoa extends Goal {
	private static final int EATS_AFTER = 600;
	private static final int PLANTS_AFTER = 200;
	/** Once hungry it stays so, and looks about this often wherever it goes. */
	private static final int LOOK_EVERY = 100;
	private static final int PATIENCE = 200;
	private static final int ENOUGH = 4;
	private static final double REACH = 2;
	private final Toucan toucan;
	private final Refusals refusals = new Refusals();
	private @Nullable BlockPos pod;
	private int ticks;
	private int notBefore;

	SpreadCocoa(Toucan toucan) {
		this.toucan = toucan;
		this.notBefore = toucan.getRandom().nextInt(EATS_AFTER);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private BlockState at(BlockPos pos) {
		return toucan.level().getBlockState(pos);
	}

	private boolean isMeal(BlockPos pos) {
		BlockState state = at(pos);
		return state.is(Blocks.COCOA) && PickFruit.isRipe(state)
				&& (toucan.isTame() || Trees.isWild(toucan.level(), pos.relative(state.getValue(CocoaBlock.FACING))))
				&& !refusals.knows(toucan, pos);
	}

	/** The pod as it would grow here, or null if this is no place for one. */
	private @Nullable BlockState sprout(BlockPos pos) {
		if (!at(pos).isAir() || refusals.knows(toucan, pos)) {
			return null;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState state = Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, side);
			if (state.canSurvive(toucan.level(), pos) && Trees.isWild(toucan.level(), pos.relative(side))) {
				return state;
			}
		}
		return null;
	}

	private boolean isCrowded() {
		int pods = 0;
		for (BlockPos near : BlockPos.withinBoxByManhattanDistance(toucan.blockPosition(), 5, 4, 5)) {
			pods += at(near).is(Blocks.COCOA) ? 1 : 0;
		}
		return pods >= ENOUGH;
	}

	@Override
	public boolean canUse() {
		boolean planting = toucan.carriesSeed();
		if (toucan.isBaby() || toucan.isOrderedToSit() || toucan.isLeashed()
				|| toucan.tickCount < notBefore || toucan.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0
				|| !((ServerLevel) toucan.level()).getGameRules().get(GameRules.MOB_GRIEFING)
				|| planting && isCrowded()) {
			return false;
		}
		pod = Nearby.closest(toucan.blockPosition(), 8, 6, pos -> planting ? sprout(pos) != null : isMeal(pos));
		return pod != null;
	}

	@Override
	public boolean canContinueToUse() {
		return pod != null && ticks < PATIENCE;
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
		ticks++;
		if (pod == null) {
			// Done. The game may still tick a goal once before it stops it.
			return;
		}
		Vec3 middle = Vec3.atCenterOf(pod);
		toucan.getLookControl().setLookAt(middle);
		if (toucan.getEyePosition().distanceToSqr(middle) < REACH * REACH) {
			if (toucan.carriesSeed()) {
				plant();
			} else if (isMeal(pod) && refusals.mayChange(toucan, pod)) {
				eat();
			}
			pod = null;
		} else if (ticks % 20 == 1) {
			BlockPos beside = pod;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (at(pod.relative(side)).isAir()) {
					beside = pod.relative(side);
				}
			}
			toucan.getNavigation().moveTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 0, 1);
		}
	}

	private void eat() {
		List<ItemStack> beans = PickFruit.pick((ServerLevel) toucan.level(), pod,
				() -> toucan.swingForAttack(InteractionHand.MAIN_HAND));
		if (toucan.isTame()) {
			beans.forEach(stack -> Block.popResource(toucan.level(), pod, stack));
		}
		toucan.playSound(SoundEvents.PARROT_EAT, 0.7F, 0.8F);
		toucan.setCarriesSeed(true);
		notBefore = toucan.tickCount + PLANTS_AFTER;
	}

	private void plant() {
		BlockState state = sprout(pod);
		if (state == null) {
			return;
		}
		if (!refusals.mayChange(toucan, pod)) {
			// One refusal is for the whole tree. Spot by spot it would have forgotten the first before the last.
			for (BlockPos near : BlockPos.betweenClosed(pod.offset(-2, -5, -2), pod.offset(2, 5, 2))) {
				if (sprout(near) != null) {
					refusals.remember(toucan, near);
				}
			}
		} else {
			toucan.level().setBlockAndUpdate(pod, state);
			toucan.playSound(SoundEvents.CROP_PLANTED, 0.7F, 1);
			toucan.setCarriesSeed(false);
			notBefore = toucan.tickCount + EATS_AFTER;
		}
	}

	@Override
	public void stop() {
		pod = null;
		toucan.getNavigation().stop();
	}
}
