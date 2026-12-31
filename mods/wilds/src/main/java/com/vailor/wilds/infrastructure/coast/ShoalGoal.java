package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.coast.Shoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One leads from one far point to the next without ever stopping. The others keep their places behind it. */
final class ShoalGoal extends Goal {
	private static final TagKey<EntityType<?>> FEARS = AnimalType.animalTag("tuna_fear");
	private static final int LOOKS_EVERY = 8;
	private static final double SEES_HUNTERS = 10;
	private static final double SEES_SWIMMERS = 7;
	private static final double CRUISES = 0.2;
	private static final double FLEES = 0.24;
	private static final double SPRINTS = 0.42;
	private static final int TRIES = 14;
	private static final int LONGEST = 120;
	private final Tuna tuna;
	private @Nullable Tuna leader;
	private int number;
	private @Nullable Vec3 goal;
	private @Nullable Vec3 fled;
	private int ticks;

	ShoalGoal(Tuna tuna) {
		this.tuna = tuna;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return tuna.isInWater() && !tuna.isPassenger() && !tuna.isLeashed();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		goal = null;
		leader = null;
		number = 0;
	}

	@Override
	public void tick() {
		if ((tuna.tickCount + tuna.getId()) % LOOKS_EVERY == 0) {
			look();
		}
		double speed = tuna.isDashing() ? SPRINTS : tuna.isFleeing() ? FLEES : CRUISES;
		if (leader != null && leader != tuna && leader.isAlive() && leader.isInWater()) {
			follow(leader, speed);
		} else {
			lead(speed);
		}
	}

	private void look() {
		List<Tuna> shoal = tuna.shoal();
		number = Math.max(0, shoal.indexOf(tuna));
		leader = shoal.isEmpty() ? tuna : shoal.getFirst();
		tuna.setLeads(leader == tuna);
		LivingEntity threat = tuna.level().getEntitiesOfClass(LivingEntity.class, tuna.getBoundingBox().inflate(SEES_HUNTERS), this::isThreat)
				.stream().min(Comparator.comparingDouble(tuna::distanceToSqr)).orElse(null);
		if (threat != null) {
			Vec3 from = threat.position();
			shoal.forEach(one -> one.alarm(from));
		}
	}

	private boolean isThreat(LivingEntity other) {
		if (!other.isAlive() || !other.isInWater()) {
			return false;
		}
		return other.is(FEARS) || other instanceof Player && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other)
				&& tuna.distanceTo(other) < SEES_SWIMMERS && Noticing.notices(tuna, other, SEES_SWIMMERS);
	}

	private void follow(Tuna first, double speed) {
		Shoal.Place place = Shoal.of(Math.max(1, number));
		Vec3 ahead = Vec3.directionFromRotation(0, first.getYRot());
		Vec3 spot = first.position().subtract(ahead.scale(place.back())).add(ahead.z * place.left(), place.up(), -ahead.x * place.left());
		// Aims past its place, so that it never has to brake.
		double behind = spot.subtract(tuna.position()).dot(ahead);
		double off = spot.distanceTo(tuna.position());
		Vec3 to = off > 4 ? spot : spot.add(ahead.scale(3));
		double haste = behind < -0.3 && off < 4 ? 0.7 : Shoal.haste(off);
		Swimming.towards(tuna, underWater(to), speed * haste);
	}

	/** Never aims at the air. */
	private Vec3 underWater(Vec3 to) {
		double highest = Shore.surface(tuna) - 1.1;
		return to.y > highest ? new Vec3(to.x, highest, to.z) : to;
	}

	private void lead(double speed) {
		Vec3 danger = tuna.danger();
		boolean startled = danger != null && fled != danger;
		fled = danger;
		if (goal == null || startled || ++ticks > LONGEST || tuna.horizontalCollision || tuna.position().distanceTo(goal) < 2.5) {
			ticks = 0;
			goal = choose(danger);
		}
		Swimming.towards(tuna, underWater(goal), speed);
	}

	private Vec3 choose(@Nullable Vec3 danger) {
		RandomSource random = tuna.getRandom();
		Vec3 here = tuna.position();
		Vec3 best = null;
		double bestWorth = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < TRIES; i++) {
			// Mostly onward, and shorter the longer it has to look.
			float turn = (float) (random.nextGaussian() * (0.5 + i * 0.2));
			double far = Math.max(4, 16 - i) * (0.7 + random.nextDouble() * 0.5);
			Vec3 spot = here.add(Vec3.directionFromRotation(0, tuna.getYRot()).yRot(turn).scale(far)).add(0, random.nextInt(7) - 3, 0);
			if (!isOpen(here, spot)) {
				continue;
			}
			double worth = danger == null ? -i : spot.distanceTo(danger);
			if (worth > bestWorth) {
				best = spot;
				bestWorth = worth;
			}
			if (danger == null) {
				break;
			}
		}
		return best != null ? best : here.subtract(tuna.getForward().multiply(4, 0, 4)).add(0, random.nextInt(3) - 1, 0);
	}

	private boolean isOpen(Vec3 from, Vec3 to) {
		BlockPos pos = BlockPos.containing(to);
		return tuna.level().hasChunkAt(pos) && Shore.isWater(tuna.level(), pos) && Shore.isWater(tuna.level(), pos.above())
				&& tuna.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, tuna)).getType() == HitResult.Type.MISS;
	}
}
