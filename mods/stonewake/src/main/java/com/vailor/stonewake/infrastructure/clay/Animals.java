package com.vailor.stonewake.infrastructure.clay;

import com.vailor.core.game.LandRights;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.clay.Leads;
import com.vailor.stonewake.domain.clay.Pen;
import com.vailor.stonewake.infrastructure.StonewakeTags;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Which animals a clay golem may take on a lead. */
final class Animals {
	private static final int LOOKS_FROM = 32;
	private static final int UP_AND_DOWN = 8;
	/** Whether one is penned and can be reached takes some thought. */
	private static final int THINKS_ABOUT = 3;
	private static final int SHUNS_FOR = 1200;
	/** It may stand somewhere else soon. */
	private static final int SHUNS_FOR_NOW = 200;
	/** A fence is higher than anybody steps. */
	private static final double STEP = 1.1;
	private static final int DROP = 3;
	private static final int KNOWS_PASTURE_FOR = 1200;

	private final ClayGolem golem;
	private final Map<UUID, Long> shunnedUntil = new HashMap<>();
	private @Nullable Pen pasture;
	private @Nullable BlockPos pastureOf;
	private long pastureUntil;

	Animals(ClayGolem golem) {
		this.golem = golem;
	}

	/** All it would lead if it could get to them, the nearest first. */
	List<Mob> wanted() {
		BlockPos home = golem.home();
		return golem.level().getEntitiesOfClass(Mob.class, new AABB(home).inflate(LOOKS_FROM, UP_AND_DOWN, LOOKS_FROM), this::isWanted).stream()
				.sorted(Comparator.comparingDouble(golem::distanceToSqr)).toList();
	}

	boolean isWanted(Mob one) {
		if (!one.is(StonewakeTags.CLAY_GOLEM_LEADS) || !one.isAlive() || one.mayBeLeashed() || !one.canBeLeashed() || one.isPassenger() || one.isVehicle() || isShunned(one)
				|| one instanceof OwnableEntity owned && owned.getOwnerReference() != null && !owned.getOwnerReference().equals(golem.getOwnerReference())) {
			return false;
		}
		double fromHome = Math.sqrt(one.distanceToSqr(golem.home().getX() + 0.5, one.getY(), golem.home().getZ() + 0.5));
		// It takes its own flock along, and brings home the others. With a fence, whoever is outside is not at home, however near.
		return golem.order() == Order.FOLLOW ? Leads.isAtHome(fromHome) : isFenced() ? !isHome(one) : Leads.isStray(fromHome);
	}

	/** Whether there is a fence around its home. */
	boolean isFenced() {
		return pasture() != null;
	}

	/** Behind the fence around its home if there is one, or else near enough. */
	boolean isHome(Entity one) {
		Pen fenced = pasture();
		return fenced != null ? fenced.has(one.getBlockX(), one.getBlockZ()) : Leads.isAtHome(one.position().subtract(Vec3.atBottomCenterOf(golem.home())).horizontalDistance());
	}

	boolean isHome(Vec3 spot) {
		Pen fenced = pasture();
		return fenced == null || fenced.has(Mth.floor(spot.x), Mth.floor(spot.z));
	}

	/** A gate belongs to the fence, open or not. */
	private @Nullable Pen pasture() {
		ServerLevel level = (ServerLevel) golem.level();
		BlockPos home = golem.home();
		if (!home.equals(pastureOf) || level.getGameTime() >= pastureUntil) {
			pastureOf = home;
			pastureUntil = level.getGameTime() + KNOWS_PASTURE_FOR;
			pasture = Pen.around(home.getX(), home.getY(), home.getZ(), (x, y, z, nextX, nextZ) -> {
				int feet = step(level, x, y, z, nextX, nextZ);
				return feet != Pen.Ground.BLOCKED && level.getBlockState(new BlockPos(nextX, feet, nextZ)).getBlock() instanceof FenceGateBlock ? Pen.Ground.BLOCKED : feet;
			});
		}
		return pasture;
	}

	/** The nearest it may take and can get to, or null. */
	@Nullable Mob choose(List<Mob> wanted) {
		ServerLevel level = (ServerLevel) golem.level();
		for (Mob one : wanted.subList(0, Math.min(THINKS_ABOUT, wanted.size()))) {
			// Its own pasture may have a gate. Whoever stands behind another one was put there.
			if (!LandRights.isOpen(level, one.blockPosition(), golem) || golem.order() != Order.FOLLOW && isPenned(level, one)) {
				shun(one);
			} else if (canReach(one)) {
				return one;
			} else {
				shun(one, SHUNS_FOR_NOW);
			}
		}
		return null;
	}

	private boolean canReach(Mob one) {
		Path path = golem.getNavigation().createPath(one, 1);
		return path != null && path.canReach();
	}

	void shun(Mob one) {
		shun(one, SHUNS_FOR);
	}

	private void shun(Mob one, int ticks) {
		long now = golem.level().getGameTime();
		shunnedUntil.values().removeIf(until -> until <= now);
		shunnedUntil.put(one.getUUID(), now + ticks);
	}

	private boolean isShunned(Mob one) {
		return shunnedUntil.getOrDefault(one.getUUID(), 0L) > golem.level().getGameTime();
	}

	static boolean isPenned(ServerLevel level, Mob one) {
		BlockPos at = one.blockPosition();
		// In the middle of a hop. There is no way on from the air, and it would seem to be penned.
		for (int i = 0; i < DROP && level.isLoaded(at) && Double.isNaN(floor(level, at)); i++) {
			at = at.below();
		}
		return Pen.isPenned(at.getX(), at.getY(), at.getZ(), (x, y, z, nextX, nextZ) -> step(level, x, y, z, nextX, nextZ));
	}

	private static int step(ServerLevel level, int x, int y, int z, int nextX, int nextZ) {
		double floor = floor(level, new BlockPos(x, y, z));
		for (int to = y + 1; to >= y - DROP; to--) {
			BlockPos feet = new BlockPos(nextX, to, nextZ);
			if (!level.isLoaded(feet)) {
				// Who knows what is there. It is at least not a fence one could see.
				return to;
			}
			double nextFloor = floor(level, feet);
			if (Double.isNaN(nextFloor)) {
				continue;
			}
			return nextFloor - floor <= STEP && isOpenAbove(level, feet) ? to : Pen.Ground.BLOCKED;
		}
		return Pen.Ground.BLOCKED;
	}

	/** The height one stands at there, or no number if there is nothing to stand on or no room for feet. */
	private static double floor(ServerLevel level, BlockPos feet) {
		VoxelShape in = level.getBlockState(feet).getCollisionShape(level, feet);
		if (!in.isEmpty()) {
			double top = in.max(Direction.Axis.Y);
			return top < 1 ? feet.getY() + top : Double.NaN;
		}
		if (!level.getFluidState(feet).isEmpty()) {
			return feet.getY();
		}
		VoxelShape under = level.getBlockState(feet.below()).getCollisionShape(level, feet.below());
		return under.isEmpty() ? Double.NaN : feet.getY() - 1 + under.max(Direction.Axis.Y);
	}

	private static boolean isOpenAbove(ServerLevel level, BlockPos feet) {
		return level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
	}
}
