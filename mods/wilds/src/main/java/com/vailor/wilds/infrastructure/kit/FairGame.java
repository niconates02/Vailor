package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.animal.Quarry;
import java.util.List;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

/** Reads a creature in the world as a possible meal. */
public final class FairGame {
	private FairGame() {
	}

	/** Belongs to a player in any way the game can show. */
	public static boolean isKept(LivingEntity animal) {
		return animal.hasCustomName() || animal.isPassenger() || animal.isVehicle()
				|| animal instanceof Leashable leashable && leashable.isLeashed()
				|| animal instanceof Mob mob && mob.isSaddled()
				|| animal instanceof OwnableEntity owned && owned.getOwnerReference() != null
				|| animal instanceof AbstractHorse horse && horse.isTamed()
				|| animal instanceof Bucketable fish && fish.fromBucket();
	}

	/** @param around everything found in the same search, to count the others of its kind */
	public static Quarry quarry(LivingEntity animal, List<? extends LivingEntity> around) {
		int kin = (int) around.stream().filter(e -> e != animal && e.isAlive() && e.getType() == animal.getType()).count();
		return new Quarry(isKept(animal), animal.isBaby(), kin);
	}
}
