package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.ocean.Rescue;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Takes a player who is running out of air on its back and carries them to the surface. Sneaking gets off. */
final class LiftSwimmerGoal extends Goal {
	private static final double SEES = 24;
	private static final double REACH = 2;
	private static final double HURRY = 3.2;
	/** Ticks of finding a way round after it swam against something. */
	private static final int DETOUR = 20;
	/** Blocks per tick when it swims straight there. */
	private static final double DASH = 0.5;
	private static final double RISE = 0.3;
	private final WildAnimal animal;
	private final Rescue rescue;
	private @Nullable Player swimmer;
	private boolean carried;
	private int ticks;
	private int breathed;
	private int detourUntil;
	private long restsUntil;

	LiftSwimmerGoal(WildAnimal animal, Rescue rescue) {
		this.animal = animal;
		this.rescue = rescue;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean needsHelp(Player player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator()
				&& rescue.isInTrouble(player.isUnderWater(), player.getAirSupply(), player.getMaxAirSupply());
	}

	@Override
	public boolean canUse() {
		if (animal.level().getGameTime() < restsUntil || animal.getRandom().nextInt(reducedTickDelay(10)) != 0
				|| animal.isBaby() || animal.isVehicle() || !animal.isInWater()) {
			return false;
		}
		Player nearest = animal.level().getNearestPlayer(animal.getX(), animal.getY(), animal.getZ(), SEES,
				e -> e instanceof Player player && needsHelp(player) && !player.isPassenger());
		// It does not forget who struck it.
		swimmer = nearest != null && animal.getLastHurtByMob() != nearest ? nearest : null;
		return swimmer != null;
	}

	@Override
	public boolean canContinueToUse() {
		if (swimmer == null || !swimmer.isAlive() || swimmer.level() != animal.level() || rescue.isOver(ticks, breathed)) {
			return false;
		}
		return carried ? swimmer.getVehicle() == animal : needsHelp(swimmer) && !swimmer.isPassenger();
	}

	@Override
	public boolean isInterruptable() {
		return false;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		carried = false;
		ticks = 0;
		breathed = 0;
		detourUntil = 0;
		animal.setTarget(null);
	}

	@Override
	public void tick() {
		ticks++;
		if (!carried) {
			animal.getLookControl().setLookAt(swimmer, 30, 30);
			if (animal.horizontalCollision) {
				detourUntil = ticks + DETOUR;
			}
			if (animal.getBoundingBox().inflate(REACH).intersects(swimmer.getBoundingBox())) {
				carried = swimmer.startRiding(animal, true, false);
				animal.getNavigation().stop();
			} else if (ticks >= detourUntil && animal.hasLineOfSight(swimmer)) {
				animal.getNavigation().stop();
				Vec3 there = swimmer.position().subtract(animal.position());
				animal.setDeltaMovement(animal.getDeltaMovement().lerp(there.normalize().scale(DASH), 0.2));
				animal.setYRot(Mth.approachDegrees(animal.getYRot(), (float) (Mth.atan2(there.z, there.x) * Mth.RAD_TO_DEG) - 90, 12));
				animal.yBodyRot = animal.getYRot();
			} else if (ticks % 5 == 1 || animal.getNavigation().isDone()) {
				animal.getNavigation().moveTo(swimmer, HURRY);
			}
			return;
		}
		boolean breathing = !swimmer.isUnderWater();
		breathed += breathing ? 1 : 0;
		Vec3 now = animal.getDeltaMovement();
		double rise = breathing ? now.y * 0.5 : Math.min(RISE, now.y + 0.06);
		animal.setDeltaMovement(now.x * 0.8, rise, now.z * 0.8);
		animal.setXRot(breathing ? 0 : -25);
	}

	@Override
	public void stop() {
		if (carried && swimmer != null && swimmer.getVehicle() == animal) {
			swimmer.stopRiding();
		}
		restsUntil = animal.level().getGameTime() + rescue.restAfter(breathed);
		swimmer = null;
		carried = false;
	}
}
