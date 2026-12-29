package com.vailor.wilds.infrastructure.kit;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;

/**
 * What every flying animal needs, whatever else it is. Give it a FLYING_SPEED attribute, these controls
 * and this navigation, {@link #glide} when it sinks, and a goal: {@link FlyAbout} from perch to perch
 * or {@link SoarGoal} in rings. {@code FlyingPet} and {@code SoaringAnimal} have it all in place.
 */
public final class Flight {
	private final WildAnimal bird;
	private float spread;
	private float spreadBefore;

	public Flight(WildAnimal bird) {
		this.bird = bird;
	}

	/** For the {@code moveControl} field, set in the constructor. */
	public static MoveControl<?> controls(WildAnimal bird) {
		return new FlyingMoveControl<>(bird, 10, false);
	}

	/** What {@code createNavigation} returns. */
	public static PathNavigation navigation(WildAnimal bird, Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(bird, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	public static boolean isAloft(WildAnimal bird) {
		return !bird.onGround() && !bird.isPassenger() && !bird.isInWater();
	}

	/** Sinks on spread wings rather than falls. Call it every tick in which it comes down. */
	public static void glide(WildAnimal bird) {
		if (!bird.onGround() && bird.getDeltaMovement().y < 0) {
			bird.setDeltaMovement(bird.getDeltaMovement().multiply(1, 0.6, 1));
		}
	}

	/** Opens and folds the wings. Call it from {@code aiStep}. */
	public void tick() {
		spreadBefore = spread;
		spread = Math.clamp(spread + (isAloft(bird) ? 0.25F : -0.2F), 0, 1);
	}

	/** 0 with folded wings, 1 in full flight. Client only. */
	public float spread(float partialTick) {
		return Mth.lerp(partialTick, spreadBefore, spread);
	}
}
