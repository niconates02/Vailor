package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.Flight;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A bird. Give it a FLYING_SPEED attribute and a {@link FlyAbout} goal. It only leaves the ground to
 * go somewhere, and glides down as soon as it has nowhere to go, so it never drifts away.
 */
public abstract class FlyingPet extends ShoulderPet {
	private final Flight flight = new Flight(this);

	protected FlyingPet(EntityType<? extends FlyingPet> type, Level level) {
		super(type, level);
		moveControl = Flight.controls(this);
		setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1);
		setPathfindingMalus(PathType.FIRE, -1);
		setPathfindingMalus(PathType.AVOID_IN_AIR, -1);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return Flight.navigation(this, level);
	}

	@Override
	protected boolean canFlyToOwner() {
		return true;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!isInWater()) {
			Flight.glide(this);
		}
		flight.tick();
	}

	public boolean isAloft() {
		return Flight.isAloft(this);
	}

	/** 0 with folded wings, 1 in full flight. Client only. */
	public float spread(float partialTick) {
		return flight.spread(partialTick);
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState on, BlockPos pos) {
	}
}
