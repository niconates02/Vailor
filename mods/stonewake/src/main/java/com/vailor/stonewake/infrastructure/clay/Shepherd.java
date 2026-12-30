package com.vailor.stonewake.infrastructure.clay;

import com.vailor.core.game.Footing;
import com.vailor.stonewake.domain.clay.Gateway;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Brings animals through a gate. A lead only pulls straight, and whoever stands beside the gate then hangs at the fence. So the
 * golem stands inside next to the gate and calls them in one after the other: in front of the gate, through its middle, and on to
 * a place where they block nobody. While it does, their leads do not pull. Who is too wide for a gate squeezes through.
 */
final class Shepherd {
	private static final double INSIDE = 1.2;
	private static final double NOT_YET = 0.9;
	/** So close to the straight way through that it can go. */
	private static final double LINED_UP = 0.3;
	/** As briskly as that, though some are slow by nature. */
	private static final double BRISK = 0.28, SLOWEST = 1, FASTEST = 3;
	/** A camel first has to get up. */
	private static final int ONE_TAKES = 200;
	private static final int TO_ITS_PLACE = 60;
	private static final int STEPS_ASIDE = 60;
	/** Whoever has failed so often is lifted in. */
	private static final int TRIES = 2;
	private static final double NEAR = 1.5;
	private static final int LOOKS_EVERY = 10;
	private static final int STUCK_AFTER = 20;
	private static final double A_BIT = 0.02, SQUEEZES = 0.12;
	private static final int DEEP = 7, WIDE = 6;
	private static final double LEAD_HOLDS = 11;

	private enum Step { WAITS, LINES_UP, GOES_THROUGH, TO_PLACE, DONE }

	private static final class Guest {
		private Step step = Step.WAITS;
		private int since;
		private int tries;
		private double deepest = -99;
		private int stuck;
		private @Nullable Vec3 place;
	}

	private final ClayGolem golem;
	private final Map<Mob, Guest> guests = new LinkedHashMap<>();
	private @Nullable BlockPos gate;
	private Gateway way = new Gateway(0, 0, 1, 0);
	private @Nullable Vec3 stand;
	private int begun;

	Shepherd(ClayGolem golem) {
		this.golem = golem;
	}

	/** Asked for every creature before its lead pulls it. */
	static boolean guides(Entity one) {
		return one instanceof Mob mob && mob.getLeashHolder() instanceof ClayGolem golem && golem.isAlive() && golem.level() == one.level() && golem.shepherd().guests.containsKey(mob)
				&& golem.closerThan(one, LEAD_HOLDS);
	}

	boolean isAt(BlockPos pos) {
		return pos.equals(gate);
	}

	void end() {
		gate = null;
		guests.clear();
	}

	/** @return whether it is busy at a gate, and the golem has to go nowhere else */
	boolean tick(ServerLevel level, List<Mob> led) {
		if (gate == null && !begin(level, led)) {
			return false;
		}
		if (!golem.gates().hold(level, gate) || golem.tickCount - begun > (led.size() + 1) * TRIES * ONE_TAKES) {
			end();
			return false;
		}
		guests.keySet().removeIf(one -> !led.contains(one));
		for (Mob one : led) {
			guests.computeIfAbsent(one, fresh -> new Guest());
		}
		boolean aside = Math.abs(way.aside(golem.getX(), golem.getZ())) > INSIDE || golem.tickCount - begun > STEPS_ASIDE;
		if (stand != null && golem.position().subtract(stand).horizontalDistance() > 0.4) {
			golem.getNavigation().stop();
			golem.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, 1);
		}
		boolean isFree = guests.values().stream().allMatch(guest -> guest.step == Step.WAITS || guest.step == Step.DONE);
		if (aside && isFree) {
			guests.entrySet().stream().filter(guest -> guest.getValue().step == Step.WAITS)
					.min(Comparator.<Map.Entry<Mob, Guest>>comparingInt(guest -> guest.getValue().tries).thenComparingDouble(guest -> -depth(guest.getKey()) + Math.abs(aside(guest.getKey()))))
					.ifPresent(next -> {
						turnTo(next.getValue(), isIn(next.getKey()) ? Step.TO_PLACE : Step.LINES_UP);
						golem.getLookControl().setLookAt(next.getKey());
						// A tug, so that one that sits gets up.
						next.getKey().onElasticLeashPull();
					});
		}
		guests.forEach((one, guest) -> guide(level, one, guest));
		if (guests.values().stream().allMatch(guest -> guest.step == Step.DONE)) {
			end();
			return false;
		}
		return true;
	}

	private double depth(Entity one) {
		return way.depth(one.getX(), one.getZ());
	}

	/** Beside the fence outside one may be further than the gate, too. */
	private boolean isIn(Entity one) {
		return depth(one) >= NOT_YET && golem.animals().isHome(one);
	}

	private double aside(Entity one) {
		return way.aside(one.getX(), one.getZ());
	}

	/** Once it is through an open gate and somebody on its leads is not. */
	private boolean begin(ServerLevel level, List<Mob> led) {
		for (BlockPos pos : golem.gates().opened()) {
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof FenceGateBlock) || !golem.animals().isHome(golem)) {
				continue;
			}
			Direction.Axis through = state.getValue(FenceGateBlock.FACING).getAxis();
			Vec3 middle = Vec3.atBottomCenterOf(pos);
			double side = golem.position().subtract(middle).get(through);
			int in = side > 0 ? 1 : -1;
			Gateway seen = new Gateway(middle.x, middle.z, through == Direction.Axis.X ? in : 0, through == Direction.Axis.Z ? in : 0);
			if (Math.abs(side) < INSIDE || led.stream().allMatch(one -> seen.depth(one.getX(), one.getZ()) >= NOT_YET && golem.animals().isHome(one))) {
				continue;
			}
			gate = pos;
			way = seen;
			begun = golem.tickCount;
			guests.clear();
			stand = null;
			for (double beside : new double[] {2, -2, 3, -3}) {
				Vec3 spot = ground(level, golem, 1, beside);
				if (spot != null && (stand == null || Math.abs(beside) < 3 && spot.distanceToSqr(golem.position()) < stand.distanceToSqr(golem.position()))) {
					stand = spot;
				}
			}
			return true;
		}
		return false;
	}

	private void turnTo(Guest guest, Step step) {
		guest.step = step;
		guest.since = golem.tickCount;
	}

	private void guide(ServerLevel level, Mob one, Guest guest) {
		double half = one.getBbWidth() / 2, front = half + 1.6, behind = half + 1.2;
		int took = golem.tickCount - guest.since;
		if (guest.step != Step.LINES_UP) {
			one.getNavigation().stop();
		}
		switch (guest.step) {
			case LINES_UP -> {
				if (Math.abs(aside(one)) < LINED_UP && depth(one) < 0 || depth(one) > -half && Math.abs(aside(one)) < 0.5) {
					guest.step = Step.GOES_THROUGH;
					guest.deepest = -99;
					guest.stuck = 0;
				}
				double x = way.toX(-front, 0), z = way.toZ(-front, 0);
				if (one.position().subtract(x, one.getY(), z).horizontalDistance() < NEAR) {
					one.getNavigation().stop();
					go(one, -front, 0);
				} else if (took % LOOKS_EVERY == 0 && !one.getNavigation().moveTo(x, one.getY(), z, pace(one)) || one.getNavigation().isDone()) {
					// Perhaps it had to go around a corner of the fence. The last bit a wide one does not look for a way.
					go(one, -front, 0);
				}
			}
			case GOES_THROUGH -> {
				go(one, behind + 0.5, 0);
				double depth = depth(one);
				guest.stuck = depth > guest.deepest + A_BIT ? 0 : guest.stuck + 1;
				guest.deepest = Math.max(guest.deepest, depth);
				if (guest.stuck > STUCK_AFTER || one.getBbWidth() > 1 && depth > -half - 0.7) {
					double next = depth + SQUEEZES, aside = aside(one) * 0.8;
					one.setPos(way.toX(next, aside), golem.getY(), way.toZ(next, aside));
				}
				if (depth(one) >= behind) {
					turnTo(guest, Step.TO_PLACE);
				}
			}
			case TO_PLACE -> {
				if (guest.place == null) {
					guest.place = place(level, one);
				}
				if (guest.place == null || took > TO_ITS_PLACE || one.position().subtract(guest.place).horizontalDistance() < 0.5) {
					guest.step = Step.DONE;
				} else {
					one.getMoveControl().setWantedPosition(guest.place.x, guest.place.y, guest.place.z, pace(one));
				}
			}
			default -> {
			}
		}
		if ((guest.step == Step.LINES_UP || guest.step == Step.GOES_THROUGH) && took > ONE_TAKES) {
			turnTo(guest, Step.WAITS);
			if (++guest.tries >= TRIES) {
				Vec3 place = place(level, one);
				if (place != null) {
					one.teleportTo(place.x, place.y, place.z);
				} else {
					golem.pullAlong(one);
				}
				guest.step = Step.DONE;
			}
		}
	}

	private static double pace(Mob one) {
		return Math.clamp(BRISK / Math.max(one.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.01), SLOWEST, FASTEST);
	}

	private void go(Mob one, double depth, double aside) {
		one.getMoveControl().setWantedPosition(way.toX(depth, aside), one.getY(), way.toZ(depth, aside), pace(one));
	}

	/** Far from the gate, out of the straight way if possible, and where nobody else goes. */
	private @Nullable Vec3 place(ServerLevel level, Mob one) {
		Vec3 best = null;
		double most = 0;
		for (int deep = 1; deep <= DEEP; deep++) {
			for (int beside = -WIDE; beside <= WIDE; beside++) {
				double worth = deep + Math.abs(beside) + (Math.abs(beside) >= 2 ? 10 : 0);
				Vec3 spot = worth <= most || deep < 2 && Math.abs(beside) < 2 ? null : ground(level, one, deep, beside);
				if (spot != null && isFree(one, spot)) {
					best = spot;
					most = worth;
				}
			}
		}
		return best;
	}

	private boolean isFree(Mob one, Vec3 spot) {
		if (stand != null && spot.closerThan(stand, (one.getBbWidth() + golem.getBbWidth()) / 2 + 0.2)) {
			return false;
		}
		return guests.entrySet().stream().allMatch(other -> other.getKey() == one || other.getValue().place == null
				|| !spot.closerThan(other.getValue().place, (one.getBbWidth() + other.getKey().getBbWidth()) / 2 + 0.1));
	}

	/** Where somebody could stand there, inside and in sight of the gate, or null. */
	private @Nullable Vec3 ground(ServerLevel level, Mob one, int deep, double beside) {
		Vec3 from = new Vec3(way.toX(0.9, 0), golem.getY() + 0.6, way.toZ(0.9, 0));
		BlockPos column = BlockPos.containing(way.toX(deep, beside), golem.getY() + 0.1, way.toZ(deep, beside));
		for (BlockPos pos : List.of(column, column.below(), column.above())) {
			Vec3 feet = Footing.feet(level, pos);
			if (feet != null && level.getFluidState(pos).isEmpty() && golem.animals().isHome(feet) && level.noCollision(one, one.getBoundingBox().move(feet.subtract(one.position())))
					&& level.clip(new ClipContext(from, feet.add(0, 0.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, golem)).getType() == HitResult.Type.MISS) {
				return feet;
			}
		}
		return null;
	}
}
