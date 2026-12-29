package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.mind.Headway;
import com.vailor.kingdom.infrastructure.realm.Places;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Going somewhere: finds a way, finds another when it is blocked, and says when it is no use. */
final class Walk {
	enum Progress { WALKING, THERE, STUCK }

	private static final int LOOKS_AGAIN_AFTER = 15;
	private static final double AN_ARMS_LENGTH = 1.6;

	private final Settler who;
	private final BlockPos target;
	private final double reach;
	private final double pace;
	private final Headway headway = new Headway();
	private int untilLook;

	/** @param reach how near is near enough, along the ground */
	Walk(Settler who, BlockPos target, double reach, double pace) {
		this.who = who;
		this.target = target.immutable();
		this.reach = reach;
		this.pace = pace;
	}

	BlockPos target() {
		return target;
	}

	/** Where their feet go: beside a chest or a furnace, not on top of it, where the game would send them. */
	private BlockPos beside() {
		// Whoever has to be nearer than an arm's length wants the very place, such as the foot of a ladder.
		if (reach < AN_ARMS_LENGTH || !(who.level() instanceof ServerLevel level) || !level.isLoaded(target) || level.getBlockState(target).getCollisionShape(level, target).isEmpty()) {
			return target;
		}
		return Direction.Plane.HORIZONTAL.stream().map(target::relative).filter(spot -> Places.canStand(level, spot))
				.min(Comparator.comparingDouble(spot -> spot.distSqr(who.blockPosition()))).orElse(target);
	}

	Progress tick() {
		Vec3 to = Vec3.atBottomCenterOf(target);
		double flat = Math.hypot(to.x - who.getX(), to.z - who.getZ());
		if (flat <= reach && Math.abs(to.y - who.getY()) < 1.6) {
			who.getNavigation().stop();
			return Progress.THERE;
		}
		Path way = who.getNavigation().getPath();
		// Around corners and up stairs the straight distance can grow, so passing nodes counts as getting nearer too.
		double left = left(way, flat, to);
		if (!headway.goesOn(way != null && !way.isDone(), left)) {
			who.getNavigation().stop();
			return Progress.STUCK;
		}
		if (who.getNavigation().isDone() && --untilLook <= 0) {
			untilLook = LOOKS_AGAIN_AFTER;
			BlockPos stand = beside();
			Path found = who.getNavigation().createPath(stand, stand == target ? Math.max(0, (int) reach - 1) : 0);
			if (found == null || !who.getNavigation().moveTo(found, pace)) {
				headway.hasFoundNothing(LOOKS_AGAIN_AFTER * 2);
			} else {
				headway.hasFound(found.canReach(), found.getDistToTarget(), left(found, flat, to), LOOKS_AGAIN_AFTER);
			}
		}
		return Progress.WALKING;
	}

	private double left(@Nullable Path way, double flat, Vec3 to) {
		return way == null || way.isDone() ? flat + Math.abs(to.y - who.getY()) : way.getNodeCount() - way.getNextNodeIndex() + way.getDistToTarget();
	}
}
