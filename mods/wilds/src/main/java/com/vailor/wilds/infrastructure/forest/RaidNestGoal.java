package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.ScavengeGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Refusals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Rears up to a full bee nest and licks it empty. The nest and its bees are never harmed, built hives
 * are left alone, and so is any nest with a campfire under it: somebody is looking after that one.
 */
final class RaidNestGoal extends MoveToBlockGoal {
	private static final TagKey<Block> RAIDS = AnimalType.blockTag("bears_raid");
	private static final int TAKES = 70;
	/** Blocks above the ground its tongue can reach. */
	private static final int REACH = 4;
	private final Bear bear;
	private final Refusals refusals = new Refusals();
	private int licking;
	private BlockPos foot = BlockPos.ZERO;

	RaidNestGoal(Bear bear) {
		super(bear, 1.1, 14, 6);
		this.bear = bear;
	}

	private boolean isFree() {
		return !bear.isBaby() && !bear.isTame() && bear.isHungry() && bear.isActiveNow() && bear.getTarget() == null
				&& ((ServerLevel) bear.level()).getGameRules().get(GameRules.MOB_GRIEFING);
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(200 + mob.getRandom().nextInt(200));
	}

	@Override
	public boolean canUse() {
		return isFree() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && tryTicks < 400 && super.canContinueToUse();
	}

	@Override
	protected BlockPos getMoveToTarget() {
		return foot;
	}

	@Override
	protected void moveMobToBlock() {
		foot = footOf(bear.level(), blockPos);
		bear.getNavigation().moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 1.1);
	}

	@Override
	public double acceptedDistance() {
		return 1.5 + bear.getBbWidth() / 2;
	}

	@Override
	public void start() {
		super.start();
		licking = 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (!isReachedTarget()) {
			return;
		}
		bear.getNavigation().stop();
		bear.getLookControl().setLookAt(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5, 30, 60);
		Gestures.set(bear, Gestures.HIGH, true);
		if (++licking % 12 == 0) {
			ScavengeGoal.eat(bear, new ItemStack(Items.HONEYCOMB));
		}
		if (licking == TAKES) {
			empty((ServerLevel) bear.level(), blockPos.immutable());
		}
	}

	private void empty(ServerLevel level, BlockPos nest) {
		BlockState state = level.getBlockState(nest);
		if (!(state.getBlock() instanceof BeehiveBlock hive) || !refusals.mayChange(bear, nest)) {
			return;
		}
		bear.swingForAttack(InteractionHand.MAIN_HAND);
		hive.resetHoneyLevel(level, state, nest);
		if (level.getBlockEntity(nest) instanceof BeehiveBlockEntity bees) {
			// Out they come, but no bee stings a fur like that, so none dies of it.
			bees.emptyAllLivingFromHive(null, level.getBlockState(nest), BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
		}
		level.playSound(null, nest, SoundEvents.BEEHIVE_SHEAR, bear.getSoundSource(), 1, 0.8F);
		level.sendParticles(ParticleTypes.FALLING_HONEY, nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0);
		// A messy eater.
		bear.spawnAtLocation(level, new ItemStack(Items.HONEYCOMB));
		bear.setAppetite(new Appetite(level.getGameTime() + 2L * bear.mealLasts()));
		bear.heal(6);
	}

	@Override
	public void stop() {
		super.stop();
		Gestures.set(bear, Gestures.HIGH, false);
	}

	private static BlockPos footOf(LevelReader level, BlockPos nest) {
		for (int down = 1; down <= REACH; down++) {
			BlockPos ground = nest.below(down);
			if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
				return ground.above();
			}
		}
		return BlockPos.ZERO;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(RAIDS) && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
				&& state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS
				&& !footOf(level, pos).equals(BlockPos.ZERO) && !CampfireBlock.isSmokeyPos((Level) level, pos)
				&& !refusals.knows(bear, pos);
	}
}
