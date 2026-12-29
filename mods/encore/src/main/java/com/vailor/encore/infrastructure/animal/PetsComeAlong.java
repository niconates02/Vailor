package com.vailor.encore.infrastructure.animal;

import com.vailor.core.game.Companions;
import com.vailor.core.game.Journeys;
import com.vailor.core.game.Positions;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.TamableAnimal;
import org.jspecify.annotations.Nullable;

/**
 * Whatever of this mod can be tamed goes on journeys with its owner.
 * One that sits, waits with its saddle on, is on a leash or carries somebody stays.
 */
public final class PetsComeAlong implements Companions<TamableAnimal> {
	public static final PetsComeAlong PETS = new PetsComeAlong();

	private PetsComeAlong() {
	}

	public static void register() {
		Journeys.join(PETS);
	}

	@Override
	public Class<TamableAnimal> kind() {
		return TamableAnimal.class;
	}

	@Override
	public @Nullable UUID owner(TamableAnimal pet) {
		return pet.getOwnerReference() == null ? null : pet.getOwnerReference().getUUID();
	}

	@Override
	public boolean follows(TamableAnimal pet) {
		return pet.isTame() && !pet.isOrderedToSit() && !(pet instanceof Ostrich ostrich && ostrich.isWaiting())
				&& BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).getNamespace().equals(EncoreMod.MOD_ID);
	}

	@Override
	public boolean comesAlong(TamableAnimal pet) {
		return follows(pet) && !pet.unableToMoveToOwner() && !pet.isVehicle();
	}

	@Override
	public Component waits(TamableAnimal pet, boolean sameWorld) {
		BlockPos at = pet.blockPosition();
		return sameWorld ? Component.translatable("message.vailor_encore.waits_for_you", pet.getDisplayName(), at.getX(), at.getY(), at.getZ())
				: Component.translatable("message.vailor_encore.waits_far_off", pet.getDisplayName(), Positions.name(pet.level()), at.getX(), at.getY(), at.getZ());
	}
}
