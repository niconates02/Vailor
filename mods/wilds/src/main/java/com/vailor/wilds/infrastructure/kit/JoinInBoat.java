package com.vailor.wilds.infrastructure.kit;

import java.util.EnumSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.jspecify.annotations.Nullable;

/** A following pet takes the free seat in its owner's boat. It gets out when its owner does: see {@link Keeping}. */
final class JoinInBoat extends Goal {
	private static final double SEES = 10;
	private static final double HOPS_FROM = 2.8;
	private static final int PATIENCE = 200;
	private final WildAnimal pet;
	private int ticks;
	private int notBefore;

	JoinInBoat(WildAnimal pet) {
		this.pet = pet;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private @Nullable AbstractBoat boat() {
		LivingEntity owner = pet.getOwner();
		return owner != null && owner.getVehicle() instanceof AbstractBoat boat && boat.level() == pet.level()
				&& boat.getPassengers().size() < 2 && boat.hasEnoughSpaceFor(pet) && pet.distanceTo(boat) < SEES ? boat : null;
	}

	@Override
	public boolean canUse() {
		return pet.isTame() && pet.tickCount >= notBefore && pet.comesAlong() && !pet.unableToMoveToOwner() && boat() != null;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && ticks < PATIENCE;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		AbstractBoat boat = boat();
		if (boat == null) {
			return;
		}
		pet.getLookControl().setLookAt(boat);
		if (pet.distanceTo(boat) < HOPS_FROM) {
			// Refused by a boat with a chest, which has one seat.
			if (!pet.startRiding(boat)) {
				ticks = PATIENCE;
			}
		} else if (ticks % 10 == 0) {
			pet.getNavigation().moveTo((Entity) boat, 1.3);
		}
		ticks++;
	}

	@Override
	public void stop() {
		if (ticks >= PATIENCE) {
			notBefore = pet.tickCount + PATIENCE;
		}
		pet.getNavigation().stop();
	}
}
