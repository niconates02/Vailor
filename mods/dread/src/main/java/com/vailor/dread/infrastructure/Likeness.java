package com.vailor.dread.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import org.jspecify.annotations.Nullable;

/**
 * Somebody to be taken for: a pet of the player who is stalked, another player, or that player themselves. Never anybody who is close by.
 *
 * @param whom only for the wight's own use, to know when the real one comes
 */
record Likeness(UUID whom, Guise guise) {
	/** Whoever is as near as this to the player might be seen beside the picture. */
	static final double ELSEWHERE = 48;

	static @Nullable Likeness choose(ServerPlayer of, Predicate<EntityDimensions> fits) {
		RandomSource random = of.getRandom();
		List<Likeness> pets = PetsSeen.of(of).stream().filter(pet -> isElsewhere(pet, of)).map(pet -> new Likeness(pet.id(), Guise.of(pet.look())))
				.filter(pet -> fits.test(pet.guise().size())).toList();
		List<Likeness> people = new ArrayList<>();
		for (ServerPlayer other : of.level().getServer().getPlayerList().getPlayers()) {
			if (other != of && isElsewhere(other, of)) {
				people.add(new Likeness(other.getUUID(), Guise.of(other)));
			}
		}
		if (people.isEmpty()) {
			people.add(new Likeness(of.getUUID(), Guise.of(of)));
		}
		people.removeIf(one -> !fits.test(one.guise().size()));
		return Util.getRandomSafe(pets.isEmpty() || !people.isEmpty() && random.nextBoolean() ? people : pets, random).orElse(null);
	}

	/** Whether the real one is still where nobody can compare the two. */
	boolean isBelievable(ServerPlayer of) {
		if (guise.pet().isPresent()) {
			return PetsSeen.of(of).stream().anyMatch(pet -> pet.id().equals(whom) && isElsewhere(pet, of));
		}
		return whom.equals(of.getUUID())
				|| of.level().getServer().getPlayerList().getPlayer(whom) instanceof ServerPlayer other && isElsewhere(other, of);
	}

	private static boolean isElsewhere(ServerPlayer other, ServerPlayer of) {
		return !other.isSpectator() && other.isAlive() && (other.level() != of.level() || !other.closerThan(of, ELSEWHERE));
	}

	/** One that is not loaded is far away. One that has another owner by now is no pet of theirs. */
	private static boolean isElsewhere(PetsSeen.Pet pet, ServerPlayer of) {
		Entity real = ((ServerLevel) of.level()).getEntity(pet.id());
		return real == null || !real.closerThan(of, ELSEWHERE) && of.getUUID().equals(PetsSeen.owner(real));
	}
}
