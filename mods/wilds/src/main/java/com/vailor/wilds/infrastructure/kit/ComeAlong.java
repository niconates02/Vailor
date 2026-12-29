package com.vailor.wilds.infrastructure.kit;

import com.vailor.core.game.Companions;
import com.vailor.core.game.Journeys;
import com.vailor.core.game.Positions;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A pet that follows goes on journeys with its owner. One that was told to sit or to stay home, or is on a leash, does not. */
public final class ComeAlong implements Companions<WildAnimal> {
	static final ComeAlong PETS = new ComeAlong();

	private ComeAlong() {
	}

	public static void register() {
		Journeys.join(PETS);
	}

	@Override
	public Class<WildAnimal> kind() {
		return WildAnimal.class;
	}

	@Override
	public @Nullable UUID owner(WildAnimal pet) {
		return pet.getOwnerReference() == null ? null : pet.getOwnerReference().getUUID();
	}

	@Override
	public boolean follows(WildAnimal pet) {
		return pet.isPet() && pet.isTame() && pet.comesAlong();
	}

	@Override
	public boolean comesAlong(WildAnimal pet) {
		return follows(pet) && !pet.unableToMoveToOwner();
	}

	@Override
	public Component waits(WildAnimal pet, boolean sameWorld) {
		BlockPos at = pet.blockPosition();
		return sameWorld ? Component.translatable("vailor_wilds.pet.waits_for_you", pet.getDisplayName(), at.getX(), at.getY(), at.getZ())
				: Component.translatable("vailor_wilds.pet.waits_far_off", pet.getDisplayName(), Positions.name(pet.level()), at.getX(), at.getY(), at.getZ());
	}
}
