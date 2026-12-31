package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.dappled.Wedge;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Now and then one goose takes off and all the others go with it, in a V, round in a wide ring and down again where they were. */
final class SkeinGoal extends Goal {
	private static final int EVERY = 3600;
	private static final int FEWEST = 3;
	private static final double RADIUS = 20;
	private static final double HEIGHT = 16;
	private static final double CRUISES = 0.42;
	private static final double CATCHES_UP = 0.62;
	private static final int FLIES_FOR = 500;
	private static final int LONGEST = 1100;
	private final Goose goose;
	private Vec3 from = Vec3.ZERO;
	private Vec3 centre = Vec3.ZERO;
	private double angle;
	private double turned;
	private boolean lands;
	private int ticks;

	SkeinGoal(Goose goose) {
		this.goose = goose;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isAbleTo(Goose one) {
		BlockPos pos = one.blockPosition();
		return !one.isBaby() && !one.isLeashed() && !one.isPassenger() && !one.isInLove() && (one.onGround() || one.isInWater())
				&& one.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
	}

	@Override
	public boolean canUse() {
		if (goose.ahead() != null) {
			return goose.ahead().isFlying() && isAbleTo(goose);
		}
		if (!goose.wantsToFly() && (!goose.isActiveNow() || goose.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) || !isAbleTo(goose)) {
			return false;
		}
		List<Goose> flock = goose.flock();
		// Nobody leaves the young behind.
		if (flock.size() + 1 < FEWEST || flock.stream().anyMatch(one -> one.isBaby() || one.isFlying())) {
			return false;
		}
		List<Goose> able = flock.stream().filter(this::isAbleTo).toList();
		if (able.size() + 1 < FEWEST || !findsRing()) {
			return false;
		}
		for (int i = 0; i < able.size(); i++) {
			able.get(i).follow(goose, i + 1);
		}
		return true;
	}

	/** A ring that touches where it is and lies in loaded land all the way round, to its left if possible. */
	private boolean findsRing() {
		for (int turn = 0; turn < 8; turn++) {
			double heading = Math.toRadians(goose.getYRot()) + turn * Mth.HALF_PI / 2;
			Vec3 middle = goose.position().add(Math.cos(heading) * RADIUS, 0, Math.sin(heading) * RADIUS);
			boolean loaded = true;
			for (int point = 0; point < 12 && loaded; point++) {
				double at = point * Mth.TWO_PI / 12;
				loaded = goose.level().hasChunkAt(BlockPos.containing(middle.x + Math.cos(at) * RADIUS, middle.y, middle.z + Math.sin(at) * RADIUS));
			}
			if (loaded) {
				centre = middle;
				return true;
			}
		}
		return false;
	}

	@Override
	public void start() {
		ticks = 0;
		turned = 0;
		lands = false;
		from = goose.position();
		angle = Mth.atan2(from.z - centre.z, from.x - centre.x);
		goose.setFlying(true);
		goose.setResting(false);
		goose.getNavigation().stop();
		goose.honk();
		goose.playSound(SoundEvents.PARROT_FLY, 1, 0.6F);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < LONGEST && (ticks < 30 || !goose.onGround() && !goose.isInWater());
	}

	@Override
	public void tick() {
		ticks++;
		Goose leader = goose.ahead();
		if (leader == null) {
			lead();
		} else if (!lands && leader.isAlive() && leader.isFlying() && !leader.isLanding()) {
			keepPlace(leader);
		} else {
			land();
		}
		if (goose.getRandom().nextInt(90) == 0) {
			goose.honk();
		}
	}

	private void lead() {
		if (lands) {
			land();
			return;
		}
		double step = CRUISES / RADIUS;
		angle += step;
		turned += step;
		Vec3 next = new Vec3(centre.x + Math.cos(angle) * RADIUS, 0, centre.z + Math.sin(angle) * RADIUS);
		BlockPos below = BlockPos.containing(next.x, goose.getY(), next.z);
		if (!goose.level().hasChunkAt(below) || ticks > FLIES_FOR && turned % Mth.TWO_PI > 5) {
			land();
			return;
		}
		double floor = Math.max(from.y, goose.level().getHeight(Heightmap.Types.MOTION_BLOCKING, below.getX(), below.getZ()));
		steer(new Vec3(next.x, floor + HEIGHT, next.z), CATCHES_UP);
	}

	private void keepPlace(Goose leader) {
		Wedge.Place place = Wedge.of(goose.place());
		double heading = Math.toRadians(leader.getYRot());
		Vec3 ahead = new Vec3(-Math.sin(heading), 0, Math.cos(heading));
		Vec3 left = new Vec3(ahead.z, 0, -ahead.x);
		// Not where it is but where it will be: they all move.
		Vec3 spot = leader.position().add(leader.getDeltaMovement().multiply(2, 0, 2)).subtract(ahead.scale(place.back())).add(left.scale(place.left()));
		steer(spot, CATCHES_UP);
	}

	private void land() {
		lands = true;
		goose.setLanding(true);
		Vec3 way = from.subtract(goose.position());
		steer(new Vec3(from.x, from.y + Math.min(way.horizontalDistance() * 0.55, HEIGHT) - 0.5, from.z), CRUISES);
	}

	private void steer(Vec3 to, double fastest) {
		Vec3 way = to.subtract(goose.position());
		double left = way.horizontalDistance();
		double speed = Math.min(fastest, left * 0.4);
		double climb = goose.horizontalCollision ? 0.3 : Math.clamp(way.y * 0.15, -0.28, 0.26);
		Vec3 wanted = left < 0.05 ? new Vec3(0, climb, 0) : new Vec3(way.x / left * speed, climb, way.z / left * speed);
		goose.setDeltaMovement(goose.getDeltaMovement().lerp(wanted, 0.25));
		Vec3 going = goose.getDeltaMovement();
		if (going.horizontalDistance() > 0.08) {
			goose.setYRot(Mth.approachDegrees(goose.getYRot(), (float) Math.toDegrees(Mth.atan2(going.z, going.x)) - 90, 8));
			goose.yBodyRot = goose.yHeadRot = goose.getYRot();
		}
	}

	@Override
	public void stop() {
		goose.setFlying(false);
		goose.setLanding(false);
		goose.follow(null, 0);
	}
}
