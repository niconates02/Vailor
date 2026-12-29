package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.elf.Day;
import com.vailor.household.domain.elf.Family;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The life of an elf that was born in the house. It has no shackles on and does no work: at first it is too
 * small, later it waits for shackles and a nook. It never leaves the ground around the nook it was born by.
 */
final class Growing {
	private static final int THINKS_EVERY = 5;
	private static final double FEARS_WITHIN = 9;
	private static final double BY_A_PARENT = 4;
	private static final double SEES_PARENTS = 40;

	private final Elf elf;
	/** Ticks until it is grown, or 0. */
	private int left;
	private List<UUID> parents = List.of();

	Growing(Elf elf) {
		this.elf = elf;
	}

	void begin(Elf one, Elf other) {
		left = Family.CHILDHOOD;
		parents = List.of(one.getUUID(), other.getUUID());
	}

	boolean isYoung() {
		return left > 0;
	}

	/** @return whether it has grown up just now */
	boolean olderBy(int ticks) {
		if (left == 0) {
			return false;
		}
		left = Math.max(0, left - ticks);
		return left == 0;
	}

	void treat() {
		left = Family.afterTreat(left);
	}

	int left() {
		return left;
	}

	void tick(ServerLevel level) {
		BlockPos home = elf.homeOrHere();
		int shift = parents.isEmpty() ? elf.getUUID().hashCode() : parents.getFirst().hashCode();
		boolean sleeps = Day.isNapTime(level.getOverworldClockTime(), shift);
		if (elf.isAsleep()) {
			if (!sleeps) {
				elf.wake(level);
			}
			return;
		}
		if ((elf.tickCount + elf.getId()) % THINKS_EVERY != 0) {
			return;
		}
		Entity danger = level.getEntities(elf, elf.getBoundingBox().inflate(FEARS_WITHIN), other -> other instanceof Enemy && other.isAlive()).stream()
				.min(Comparator.comparingDouble(elf::distanceToSqr)).orElse(null);
		Elf parent = danger != null || !isYoung() ? null : parents.stream().map(level::getEntity).filter(Elf.class::isInstance).map(Elf.class::cast)
				.filter(one -> one.isAlive() && elf.distanceTo(one) < SEES_PARENTS && elf.looksAfter(one.blockPosition())).findFirst().orElse(null);
		if (danger != null) {
			go(Vec3.atBottomCenterOf(home), 1.6);
		} else if (sleeps) {
			Vec3 bed = beside(level, home);
			if (bed == null || elf.position().distanceTo(bed) < 0.8) {
				elf.liesDown();
			} else {
				go(bed, 1);
			}
		} else if (parent != null && elf.distanceTo(parent) > BY_A_PARENT) {
			go(parent.position(), 1.3);
		} else if (elf.getNavigation().isDone() && elf.getRandom().nextInt(isYoung() ? 6 : 24) == 0) {
			play(level, parent == null ? Vec3.atBottomCenterOf(home) : parent.position());
		}
	}

	/** Round its parents' legs, with a jump now and then. */
	private void play(ServerLevel level, Vec3 about) {
		var dice = elf.getRandom();
		if (isYoung() && dice.nextInt(3) == 0 && elf.onGround()) {
			elf.getJumpControl().jump();
			return;
		}
		BlockPos there = BlockPos.containing(about).offset(dice.nextInt(7) - 3, 0, dice.nextInt(7) - 3);
		if (elf.looksAfter(there) && Standing.feet(level, there) != null) {
			go(Vec3.atBottomCenterOf(there), isYoung() ? 1.25 : 0.6);
		}
	}

	private void go(Vec3 to, double pace) {
		if (elf.getNavigation().isDone() || elf.tickCount % 20 < THINKS_EVERY) {
			elf.getNavigation().moveTo(to.x, to.y, to.z, 0, pace);
		}
	}

	private static @Nullable Vec3 beside(ServerLevel level, BlockPos nook) {
		return Direction.Plane.HORIZONTAL.stream().map(side -> Standing.feet(level, nook.relative(side))).filter(Objects::nonNull).findFirst().orElse(null);
	}

	/** On the day it is born, and on the day it is grown. */
	static void celebrate(ServerLevel level, Elf elf) {
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, elf.getX(), elf.getY() + 0.7, elf.getZ(), 10, 0.3, 0.3, 0.3, 0);
	}

	void save(ValueOutput output) {
		output.putInt("grows_in", left);
		output.store("parents", UUIDUtil.CODEC.listOf(), parents);
	}

	void load(ValueInput input) {
		left = Math.max(0, input.getIntOr("grows_in", 0));
		parents = input.read("parents", UUIDUtil.CODEC.listOf()).orElse(List.of());
	}
}
