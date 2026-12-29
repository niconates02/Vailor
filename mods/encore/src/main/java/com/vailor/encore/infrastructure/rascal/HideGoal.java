package com.vailor.encore.infrastructure.rascal;

import com.vailor.encore.domain.rascal.HideAndSeek;
import com.vailor.encore.domain.rascal.HideAndSeek.Stage;
import com.vailor.encore.domain.rascal.HidingPlace;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sits still while hidden. Once found it points out where it is off to, and walks there, never vanishes. */
final class HideGoal extends Goal {
	private static final int COLUMNS_PER_LOOK = 36;
	private static final int[] REACHES = {(int) HidingPlace.FARTHEST, 12, 7};
	private static final int PATHS_PER_LOOK = 2;
	private static final int TICKS_BETWEEN_LOOKS = 5;
	private static final int UP_AND_DOWN = 4;
	private static final double RUNS_AT = 1.25;
	private static final double SEEKER_REACH = 2;
	private static final double HIDDEN_WITHIN = 0.2;
	/** Half its width and what it may be off the middle. */
	private static final double SIDE = 0.45;

	private final Rascal rascal;
	private @Nullable BlockPos place;
	private @Nullable Stage before;

	HideGoal(Rascal rascal) {
		this.rascal = rascal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return rascal.game().stage() != Stage.DONE && !rascal.isLeashed() && !rascal.isPassenger();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		before = null;
	}

	@Override
	public void stop() {
		rascal.game().gaveUp();
		rascal.getNavigation().stop();
		place = null;
	}

	@Override
	public void tick() {
		if (!(rascal.level() instanceof ServerLevel level)) {
			return;
		}
		HideAndSeek game = rascal.game();
		boolean entered = before != game.stage();
		before = game.stage();
		switch (game.stage()) {
			case HIDES -> {
				if (entered) {
					rascal.getNavigation().stop();
					place = null;
				}
			}
			case TELLS -> tell(level, game, entered);
			case RUNS -> run(level, game);
			case DONE -> { }
		}
	}

	private void tell(ServerLevel level, HideAndSeek game, boolean entered) {
		Player seeker = rascal.seeker();
		if (entered) {
			place = null;
			rascal.playSound(EncoreSounds.RASCAL_TELL, 1.2F, rascal.getVoicePitch());
		}
		if (place == null && seeker != null && game.ticks() % TICKS_BETWEEN_LOOKS == 0) {
			place = findPlace(level, seeker);
		}
		if (place != null) {
			rascal.getLookControl().setLookAt(Vec3.atCenterOf(place));
			if (game.ticks() % 4 == 0) {
				pointTo(level, place);
			}
		}
		if (game.hasTold()) {
			// The way may have been closed while it dithered.
			Path way = place == null ? null : walkTo(place);
			if (way != null && rascal.getNavigation().moveTo(way, RUNS_AT)) {
				game.run();
			} else {
				game.gaveUp();
			}
		}
	}

	/** Sparks that start at its hand and lead off the way it will run. */
	private void pointTo(ServerLevel level, BlockPos to) {
		Vec3 way = Vec3.atBottomCenterOf(to).subtract(rascal.position()).multiply(1, 0, 1).normalize();
		for (int i = 1; i <= 3; i++) {
			level.sendParticles(ParticleTypes.GLOW, rascal.getX() + way.x * i * 0.6, rascal.getY() + 0.9, rascal.getZ() + way.z * i * 0.6, 1, 0.05, 0.05, 0.05, 0);
		}
	}

	private void run(ServerLevel level, HideAndSeek game) {
		if (place == null) {
			game.gaveUp();
			return;
		}
		if (rascal.tickCount % 3 == 0) {
			level.sendParticles(ParticleTypes.GLOW, rascal.getX(), rascal.getY() + 0.2, rascal.getZ(), 1, 0.1, 0.1, 0.1, 0);
		}
		if (rascal.blockPosition().equals(place)) {
			// Right into the middle, as at the edge of the block it might still be seen.
			Vec3 middle = Vec3.atBottomCenterOf(place);
			rascal.getNavigation().stop();
			rascal.getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, RUNS_AT);
			if (rascal.position().subtract(middle).horizontalDistance() < HIDDEN_WITHIN) {
				game.arrived();
			}
		} else if (rascal.getNavigation().isDone()) {
			Path way = walkTo(place);
			if (way == null || !rascal.getNavigation().moveTo(way, RUNS_AT)) {
				game.gaveUp();
			}
		}
	}

	private @Nullable Path walkTo(BlockPos to) {
		Path path = rascal.getNavigation().createPath(to, 0);
		return path != null && path.canReach() ? path : null;
	}

	/** It falls no farther than it can climb, so a way from here to the seeker is also one from the seeker to here. */
	private boolean isWithinReachOf(Player seeker) {
		if (rascal.closerThan(seeker, SEEKER_REACH)) {
			return true;
		}
		Path path = rascal.getNavigation().createPath(seeker, 2);
		return path != null && path.canReach();
	}

	private @Nullable BlockPos findPlace(ServerLevel level, Player seeker) {
		BlockPos best = null;
		int cosiest = -1;
		int paths = 0;
		if (!isWithinReachOf(seeker)) {
			return null;
		}
		for (int i = 0; i < COLUMNS_PER_LOOK && paths < PATHS_PER_LOOK; i++) {
			// Some looks stay close: in a small cave the wide ones only find rock.
			int reach = REACHES[i % REACHES.length];
			BlockPos floor = floorIn(level, rascal.blockPosition().offset(
					rascal.getRandom().nextIntBetweenInclusive(-reach, reach), UP_AND_DOWN, rascal.getRandom().nextIntBetweenInclusive(-reach, reach)));
			if (floor == null || nooks(level, floor) <= cosiest) {
				continue;
			}
			double away = Math.sqrt(seeker.distanceToSqr(Vec3.atBottomCenterOf(floor)));
			boolean seen = isInSight(level, seeker, floor);
			// Asked twice, as finding out whether one can walk there is the costly part.
			if (!new HidingPlace(true, away, seen).isFair()) {
				continue;
			}
			paths++;
			if (new HidingPlace(walkTo(floor) != null, away, seen).isFair()) {
				best = floor;
				cosiest = nooks(level, floor);
			}
		}
		return best;
	}

	private static @Nullable BlockPos floorIn(Level level, BlockPos top) {
		if (!level.isLoaded(top)) {
			return null;
		}
		for (int down = 0; down <= 2 * UP_AND_DOWN; down++) {
			BlockPos pos = top.below(down);
			if (isRoom(level, pos) && isRoom(level, pos.above()) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
				return pos;
			}
		}
		return null;
	}

	private static boolean isRoom(Level level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
	}

	/** How many walls a place has. */
	private static int nooks(Level level, BlockPos pos) {
		int walls = 0;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			walls += isRoom(level, pos.relative(side)) ? 0 : 1;
		}
		return walls;
	}

	/** Whether any side of its head would show. */
	private static boolean isInSight(Level level, Player seeker, BlockPos pos) {
		Vec3 head = Vec3.atBottomCenterOf(pos).add(0, 1, 0);
		return isInSight(level, seeker, head) || Direction.Plane.HORIZONTAL.stream().anyMatch(side ->
				isInSight(level, seeker, head.add(side.getStepX() * SIDE, 0, side.getStepZ() * SIDE)));
	}

	private static boolean isInSight(Level level, Player seeker, Vec3 point) {
		return level.clip(new ClipContext(seeker.getEyePosition(), point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, seeker))
				.getType() == HitResult.Type.MISS;
	}
}
