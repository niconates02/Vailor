package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.domain.penguin.Escort;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Races a rowing player for the fun of it, keeping beside the boat, until it has had enough or the boat lies still. */
final class FollowBoatGoal extends Goal {
	private static final double SEES = 16;
	private static final double LOSES = 28;
	private static final int LONGEST = 1200;
	private static final int RESTS = 1200;
	/** Ticks beside a boat that does not move, or on land, before it loses interest. */
	private static final int BORED_AFTER = 160;
	private static final double FASTEST = 0.75;
	private static final double MOVING = 0.03;
	private final Penguin penguin;
	private @Nullable AbstractBoat boat;
	private Vec3 boatWas = Vec3.ZERO;
	private int ticks;
	private int bored;
	private int place;
	private long restsUntil;

	FollowBoatGoal(Penguin penguin) {
		this.penguin = penguin;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private static boolean isRowed(AbstractBoat boat) {
		return boat.isAlive() && boat.isInWater() && boat.getControllingPassenger() instanceof Player;
	}

	private List<Penguin> companions(AbstractBoat of) {
		return penguin.level().getEntitiesOfClass(Penguin.class, of.getBoundingBox().inflate(LOSES),
				other -> other != penguin && other.escorted() == of);
	}

	@Override
	public boolean canUse() {
		if (penguin.isBaby() || penguin.isPassenger() || penguin.isLeashed() || penguin.level().getGameTime() < restsUntil
				|| penguin.getRandom().nextInt(reducedTickDelay(20)) != 0) {
			return false;
		}
		for (AbstractBoat near : penguin.level().getEntitiesOfClass(AbstractBoat.class, penguin.getBoundingBox().inflate(SEES, 5, SEES),
				FollowBoatGoal::isRowed)) {
			List<Penguin> others = companions(near);
			if (others.size() < Escort.MOST) {
				boat = near;
				place = 0;
				while (isTaken(others, place)) {
					place++;
				}
				return true;
			}
		}
		return false;
	}

	private static boolean isTaken(List<Penguin> others, int place) {
		return others.stream().anyMatch(other -> other.escortPlace() == place);
	}

	@Override
	public boolean canContinueToUse() {
		return boat != null && isRowed(boat) && ticks < LONGEST && bored < BORED_AFTER && !penguin.isPassenger()
				&& penguin.distanceToSqr(boat) < LOSES * LOSES;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		bored = 0;
		boatWas = boat.position();
		penguin.escort(boat, place);
		penguin.getNavigation().stop();
	}

	@Override
	public void tick() {
		ticks++;
		// The server does not know a rowed boat's speed, only where it is.
		Vec3 way = boat.position().subtract(boatWas);
		boatWas = boat.position();
		bored = way.horizontalDistance() > MOVING && penguin.isInWater() ? 0 : bored + 1;
		if (!penguin.isInWater()) {
			if (ticks % 10 == 1) {
				penguin.getNavigation().moveTo(boat, 1.5);
			}
			return;
		}
		penguin.getNavigation().stop();
		Vec3 there = boat.position().add(beside(place).yRot(-boat.getYRot() * Mth.DEG_TO_RAD)).subtract(penguin.position());
		Vec3 swim = way.add(there.scale(0.2));
		if (swim.length() > FASTEST) {
			swim = swim.normalize().scale(FASTEST);
		}
		penguin.setDeltaMovement(penguin.getDeltaMovement().lerp(swim, 0.5));
		if (swim.horizontalDistance() > MOVING) {
			float heading = (float) (Mth.atan2(swim.z, swim.x) * Mth.RAD_TO_DEG) - 90;
			penguin.setYRot(Mth.approachDegrees(penguin.getYRot(), heading, 20));
			penguin.yBodyRot = penguin.getYRot();
		}
	}

	/** Left, right, then behind on the left. A little under water, clear of the oars. */
	private static Vec3 beside(int place) {
		return new Vec3(place == 1 ? -2 : 2, -0.7, place == 2 ? -2 : 0.3);
	}

	@Override
	public void stop() {
		penguin.escort(null, 0);
		restsUntil = penguin.level().getGameTime() + (ticks < LONGEST ? RESTS / 6 : RESTS);
		boat = null;
	}
}
