package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.coast.BoatTrip;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Hangs in the air behind a boat with somebody in it, until it is bored. */
final class TrailBoatGoal extends Goal {
	private static final int LOOKS_EVERY = 60;
	private static final double SIGHT = 24;
	private static final double LOSES_IT_AT = 40;
	private static final double HEIGHT = 4.5;
	private final Seagull gull;
	private BoatTrip trip = BoatTrip.NONE;
	private @Nullable AbstractBoat boat;
	private int ticks;

	TrailBoatGoal(Seagull gull) {
		this.gull = gull;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		return !gull.isBaby() && gull.isActiveNow() && !gull.isLeashed() && !gull.isPassenger() && !gull.isInLove() && !gull.isCarrying();
	}

	private static boolean isSailed(AbstractBoat boat) {
		return boat.isAlive() && boat.isInWater() && boat.getControllingPassenger() instanceof Player;
	}

	@Override
	public boolean canUse() {
		if (!isFree() || !trip.mayFollow(gull.level().getGameTime()) || gull.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		boat = gull.level().getEntitiesOfClass(AbstractBoat.class, gull.getBoundingBox().inflate(SIGHT, SIGHT / 2, SIGHT), TrailBoatGoal::isSailed)
				.stream().min(Comparator.comparingDouble(gull::distanceToSqr)).orElse(null);
		return boat != null;
	}

	@Override
	public void start() {
		trip = trip.follow(gull.level().getGameTime());
		ticks = gull.getRandom().nextInt(200);
		gull.hurry(true);
		gull.setResting(false);
		gull.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		return boat != null && isFree() && isSailed(boat) && gull.distanceTo(boat) < LOSES_IT_AT && trip.mayFollow(gull.level().getGameTime());
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (boat == null) {
			return;
		}
		// To and fro behind the stern, each gull on a path of its own.
		double sway = Mth.sin(ticks * 0.035F + gull.getId()) * 1.1;
		Vec3 behind = Vec3.directionFromRotation(0, boat.getYRot()).scale(-4).yRot((float) sway);
		double height = boat.getY() + HEIGHT + Mth.sin(ticks * 0.05F);
		gull.getMoveControl().setWantedPosition(boat.getX() + behind.x, gull.horizontalCollision ? gull.getY() + 2 : height, boat.getZ() + behind.z, 1.1);
		gull.getLookControl().setLookAt(boat);
	}

	@Override
	public void stop() {
		gull.hurry(false);
		boat = null;
		trip = trip.leave(gull.level().getGameTime());
	}
}
