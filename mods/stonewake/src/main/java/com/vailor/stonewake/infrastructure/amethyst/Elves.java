package com.vailor.stonewake.infrastructure.amethyst;

import com.vailor.stonewake.domain.amethyst.Sighting;
import com.vailor.stonewake.domain.amethyst.Sighting.Belongs;
import com.vailor.stonewake.infrastructure.StonewakeTags;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import org.jspecify.annotations.Nullable;

/** Elves as a golem sees them: at any height, through any wall. Which creatures are elves a tag says. */
final class Elves {
	private static final double SEES = 48;
	/** One it has seen it does not lose at the very edge. */
	private static final double LOSES = 56;

	private Elves() {
	}

	/** The one to look at now. */
	static @Nullable LivingEntity look(ServerLevel level, AmethystGolem golem, @Nullable LivingEntity present) {
		boolean stays = isThere(golem, present);
		LivingEntity best = level.getEntitiesOfClass(LivingEntity.class, golem.getBoundingBox().inflate(SEES), one -> one.is(StonewakeTags.AMETHYST_GOLEM_FOLLOWS) && one.isAlive() && one.closerThan(golem, SEES))
				.stream().min(Comparator.comparing(one -> sighting(golem, one), Sighting.BEST_FIRST)).orElse(null);
		return stays && (best == null || !sighting(golem, best).isWorthLeaving(sighting(golem, present))) ? present : best;
	}

	static boolean isThere(AmethystGolem golem, @Nullable LivingEntity elf) {
		return elf != null && elf.isAlive() && elf.level() == golem.level() && elf.closerThan(golem, LOSES);
	}

	/** Whose it is can only be told of creatures that say so the way the game's own pets do. All others count as wild. */
	private static Sighting sighting(AmethystGolem golem, LivingEntity elf) {
		var owner = elf instanceof OwnableEntity owned ? owned.getOwnerReference() : null;
		var ours = golem.getOwnerReference();
		Belongs belongs = owner == null ? Belongs.NOBODY : ours != null && ours.getUUID().equals(owner.getUUID()) ? Belongs.OWNER : Belongs.SOMEBODY_ELSE;
		return new Sighting(belongs, golem.distanceTo(elf));
	}
}
