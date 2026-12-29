package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipBlockStateContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where to stand outside a door so that nobody in the house can see you. */
final class Hideout {
	private static final int ALONG = 6;
	private static final int OUT = 4;
	/** Finding a way costs more than looking, so only this many places are tried in earnest. */
	private static final int WAYS_TRIED = 4;
	private static final double WATCHED_RANGE = 32;

	private Hideout() {
	}

	/** The place nearest to the door that is out of sight and can be walked to, if there is one. */
	static @Nullable Vec3 find(Mob mob, Door door) {
		Level level = mob.level();
		List<Vec3> places = new ArrayList<>();
		Direction side = door.outward().getClockWise();
		for (int out = 1; out <= OUT; out++) {
			for (int along = -ALONG; along <= ALONG; along++) {
				// Not before the door itself, where anyone who opens would run into it.
				if (along != 0) {
					Vec3 place = standingRoom(mob, door.pos().relative(door.outward(), out).relative(side, along));
					if (place != null) {
						places.add(place);
					}
				}
			}
		}
		places.sort(Comparator.comparingDouble(place -> place.distanceToSqr(door.middle())));
		int tried = 0;
		for (Vec3 place : places) {
			if (isInSight(level, place, mob.getBbHeight()) || CoreMod.sanctuaries().protects(Positions.of(level, place))) {
				continue;
			}
			if (mob.position().closerThan(place, 0.8)) {
				return place;
			}
			Path way = mob.getNavigation().createPath(BlockPos.containing(place), 0);
			if (way != null && way.canReach()) {
				return place;
			}
			if (++tried == WAYS_TRIED) {
				return null;
			}
		}
		return null;
	}

	/** On firm ground at that spot, one up or one down. */
	private static @Nullable Vec3 standingRoom(Mob mob, BlockPos pos) {
		Level level = mob.level();
		for (int up : new int[] {0, 1, -1}) {
			BlockPos feet = pos.above(up);
			if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) && level.getFluidState(feet).isEmpty()) {
				Vec3 place = Vec3.atBottomCenterOf(feet);
				return level.noCollision(mob, Latchwight.STOOPED.makeBoundingBox(place).deflate(1.0E-5)) ? place : null;
			}
		}
		return null;
	}

	/**
	 * Whether any player could see something that stands there, if they turned to it. Everything one can
	 * see past counts as a window, doors too.
	 */
	static boolean isInSight(Level level, Vec3 place, double height) {
		for (var player : level.players()) {
			if (player instanceof ServerPlayer && !player.isSpectator() && player.isAlive()
					&& player.position().closerThan(place, WATCHED_RANGE) && couldSee(level, player.getEyePosition(), place, height)) {
				return true;
			}
		}
		return false;
	}

	private static boolean couldSee(Level level, Vec3 eye, Vec3 place, double height) {
		Vec3 to = place.subtract(eye);
		Vec3 aside = new Vec3(-to.z, 0, to.x).normalize().scale(0.35);
		Vec3 chest = place.add(0, height * 0.6, 0);
		for (Vec3 point : new Vec3[] {chest, place.add(0, height - 0.2, 0), place.add(0, 0.2, 0), chest.add(aside), chest.subtract(aside)}) {
			var line = new ClipBlockStateContext(eye, point, BlockState::isSolidRender);
			if (level.isBlockInLine(line).getType() == HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}
}
