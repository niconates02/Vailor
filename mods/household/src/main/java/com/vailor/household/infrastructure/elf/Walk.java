package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.way.AirStep;
import com.vailor.household.domain.way.Headway;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Getting somewhere: on foot if that is any use, and otherwise by a step through the air, which only works in the elf's own base. */
final class Walk {
	enum Progress { WALKING, THERE, NO_WAY }

	private static final int WAITS_FOR_GROUND = 20;
	private static final int TRIES = 3;

	private final Elf who;
	private final Place target;
	private @Nullable BlockPos stand;
	private @Nullable Headway onFoot;
	private int untilStep = -1;
	private int waited;
	private int tries;
	private boolean lost;

	Walk(Elf who, Place target) {
		this.who = who;
		this.target = target;
	}

	Progress tick() {
		ServerLevel level = (ServerLevel) who.level();
		if (lost) {
			return Progress.NO_WAY;
		}
		if (stand == null) {
			List<BlockPos> stands = Standing.beside(level, target, who.blockPosition());
			if (stands.isEmpty() || tries++ >= TRIES) {
				return Progress.NO_WAY;
			}
			stand = stands.getFirst();
			if (isThere(stands)) {
				return arrive();
			}
			if (who.remembersNoWayTo(stand)) {
				beginStep();
			}
		}
		if (isThere(List.of(stand))) {
			return arrive();
		}
		if (untilStep >= 0) {
			return gather(level);
		}
		if (onFoot == null) {
			return setOut();
		}
		Path way = who.getNavigation().getPath();
		double left = way == null || way.isDone() ? Math.sqrt(stand.distSqr(who.blockPosition())) : way.getNodeCount() - way.getNextNodeIndex();
		if (who.getNavigation().isDone() || !onFoot.goesOn(left)) {
			who.getNavigation().stop();
			beginStep();
		}
		return Progress.WALKING;
	}

	private boolean isThere(List<BlockPos> stands) {
		return stands.stream().anyMatch(pos -> Math.abs(who.getX() - pos.getX() - 0.5) < 0.8 && Math.abs(who.getZ() - pos.getZ() - 0.5) < 0.8 && Math.abs(who.getY() - pos.getY()) < 0.9);
	}

	private Progress arrive() {
		who.getNavigation().stop();
		who.gathers(false);
		return Progress.THERE;
	}

	private Progress setOut() {
		if (!who.onGround() && !who.isInWater() && ++waited < WAITS_FOR_GROUND) {
			return Progress.WALKING;
		}
		Path way = who.getNavigation().createPath(stand, 0);
		boolean leadsThere = way != null && way.canReach();
		if (AirStep.isBetter(leadsThere, way == null ? 0 : way.getNodeCount())) {
			if (!leadsThere) {
				who.rememberNoWayTo(stand);
			}
			beginStep();
		} else {
			onFoot = new Headway();
			who.getNavigation().moveTo(way, who.spirits().pace());
		}
		return Progress.WALKING;
	}

	private void beginStep() {
		if (!who.looksAfter(who.blockPosition())) {
			// Its magic ends where its base does.
			lost = true;
			return;
		}
		untilStep = (int) (AirStep.ticks(Math.sqrt(stand.distSqr(who.blockPosition()))) / who.spirits().pace());
		who.getNavigation().stop();
		who.gathers(true);
	}

	private Progress gather(ServerLevel level) {
		if (--untilStep > 0) {
			return Progress.WALKING;
		}
		who.gathers(false);
		untilStep = -1;
		Vec3 feet = Standing.feet(level, stand);
		if (!who.looksAfter(stand) || feet == null) {
			// Somebody has put something there meanwhile, or it was never for elves to step to.
			boolean ours = who.looksAfter(stand);
			stand = null;
			onFoot = null;
			return ours ? Progress.WALKING : Progress.NO_WAY;
		}
		who.stepTo(level, feet);
		return arrive();
	}

	/** However it ended. */
	void stop() {
		who.getNavigation().stop();
		who.gathers(false);
	}
}
