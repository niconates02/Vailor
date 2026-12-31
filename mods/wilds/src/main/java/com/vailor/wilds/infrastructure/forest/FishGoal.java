package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.dappled.RedSalmon;
import com.vailor.wilds.infrastructure.behaviour.ScavengeGoal;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Stands at the water with its head down, dead still, and then strikes. The fish is one nobody saw, so
 * a stream never runs dry. A wild bear eats it; a tame one lays it down on the bank. When red salmon come
 * up the river it goes where they are and takes one of those.
 */
final class FishGoal extends MoveToBlockGoal {
	private static final int SHORTEST_WAIT = 80;
	private static final int LONGEST_WAIT = 200;
	private static final double HEARS_SALMON = 24;
	private static final int FROM_THE_WATER = 5;
	private static final double REACH = 3.5;
	private final Bear bear;
	private int waits;

	FishGoal(Bear bear) {
		super(bear, 1, 16, 3);
		this.bear = bear;
	}

	private boolean isFree() {
		return !bear.isBaby() && bear.isHungry() && bear.getTarget() == null && !bear.isVehicle() && !bear.isOrderedToSit()
				&& (bear.isActiveNow() || bear.isTame());
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(nearestSalmon(mob.position(), HEARS_SALMON) == null ? 100 + mob.getRandom().nextInt(200) : 40);
	}

	@Override
	public boolean canUse() {
		return isFree() && super.canUse();
	}

	private @Nullable RedSalmon nearestSalmon(Vec3 from, double within) {
		return bear.level().getEntitiesOfClass(RedSalmon.class, AABB.ofSize(from, 2 * within, within, 2 * within), RedSalmon::isAlive).stream()
				.min(Comparator.comparingDouble(fish -> fish.distanceToSqr(from))).orElse(null);
	}

	/** The bank by the salmon, if there are any. */
	@Override
	protected boolean findNearestBlock() {
		RedSalmon salmon = nearestSalmon(bear.position(), HEARS_SALMON);
		BlockPos bank = salmon == null ? null
				: Nearby.closest(salmon.blockPosition(), FROM_THE_WATER, 2, pos -> bear.isWithinHome(pos) && isValidTarget(bear.level(), pos));
		if (bank != null) {
			blockPos = bank;
			return true;
		}
		return super.findNearestBlock();
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && super.canContinueToUse();
	}

	@Override
	public double acceptedDistance() {
		return 1.4 + bear.getBbWidth() / 2;
	}

	@Override
	public void start() {
		super.start();
		waits = bear.getRandom().nextIntBetweenInclusive(SHORTEST_WAIT, LONGEST_WAIT);
	}

	@Override
	public void tick() {
		super.tick();
		if (!isReachedTarget()) {
			return;
		}
		bear.getNavigation().stop();
		BlockPos water = waterBeside(bear.level(), blockPos);
		if (water == null) {
			return;
		}
		Vec3 at = Vec3.atCenterOf(water).add(0, 0.4, 0);
		bear.getLookControl().setLookAt(at.x, at.y, at.z, 30, 60);
		Gestures.set(bear, Gestures.LOW, true);
		if (--waits == 0) {
			strike((ServerLevel) bear.level(), at);
		}
	}

	private void strike(ServerLevel level, Vec3 at) {
		RedSalmon caught = nearestSalmon(at, REACH);
		ItemStack fish = new ItemStack(caught == null && bear.getRandom().nextInt(3) == 0 ? Items.COD : Items.SALMON);
		if (caught != null) {
			caught.discard();
		}
		bear.swingForAttack(InteractionHand.MAIN_HAND);
		bear.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.6F, 0.8F);
		level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 25, 0.4, 0.1, 0.4, 0.2);
		bear.setAppetite(new Appetite(level.getGameTime() + bear.mealLasts()));
		if (bear.isTame()) {
			bear.spawnAtLocation(level, fish);
		} else {
			ScavengeGoal.eat(bear, fish);
			bear.heal(4);
		}
	}

	@Override
	public void stop() {
		super.stop();
		Gestures.set(bear, Gestures.LOW, false);
	}

	private static @Nullable BlockPos waterBeside(LevelReader level, BlockPos ground) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int down = 0; down <= 1; down++) {
				BlockPos pos = ground.relative(side).below(down);
				if (level.isWaterAt(pos)) {
					return pos;
				}
			}
		}
		return null;
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		return Spawning.isBank(level, pos, 1) && level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
	}
}
