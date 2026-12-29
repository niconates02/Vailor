package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.domain.penguin.Escort;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

/**
 * Penguins swimming beside a boat speed it up. A boat is steered by the client of whoever rows it, so
 * this asks what that client sees, and it ends by itself when the penguins are gone.
 */
public final class BoatEscort {
	private static final double BESIDE = 4;

	private BoatEscort() {
	}

	/** Factor on the push of the oars, and so on the top speed. On ice or land penguins are no help. */
	public static float boost(AbstractBoat boat) {
		if (!boat.isInWater()) {
			return 1;
		}
		return (float) Escort.boost(boat.level().getEntitiesOfClass(Penguin.class, boat.getBoundingBox().inflate(BESIDE, 2, BESIDE),
				penguin -> penguin.isAlive() && penguin.isInWater() && !penguin.isPassenger()).size());
	}
}
