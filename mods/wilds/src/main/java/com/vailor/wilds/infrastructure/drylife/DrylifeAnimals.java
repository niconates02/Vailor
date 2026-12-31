package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.MixedHerds;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;

/** The larger animals of desert and badlands. */
public final class DrylifeAnimals {
	private static final double KILL_SEEN_WITHIN = 32;
	public static final EntityType<Coyote> COYOTE = AnimalType.of("coyote", Coyote::new, MobCategory.CREATURE)
			.sized(0.65F, 0.85F, 0.7F)
			.attributes(Coyote.createAttributes())
			.placed(Spawning.ON_LAND, DrylifeSpawning::prowls)
			.spawning(12, 1, 3)
			.register();
	public static final EntityType<Jackal> JACKAL = AnimalType.of("jackal", Jackal::new, MobCategory.CREATURE)
			.sized(0.6F, 0.9F, 0.75F)
			.attributes(Jackal.createAttributes())
			.placed(Spawning.ON_LAND, DrylifeSpawning::prowls)
			.spawning(1, 2, 4)
			.register();
	public static final EntityType<Bighorn> BIGHORN = AnimalType.of("bighorn", Bighorn::new, MobCategory.CREATURE)
			.sized(0.9F, 1.4F, 1.25F)
			.attributes(Bighorn.createAttributes())
			.placed(Spawning.ON_LAND, DrylifeSpawning::onSlopes)
			.spawning(12, 3, 6)
			.register();

	private DrylifeAnimals() {
	}

	public static void register() {
		MixedHerds.register();
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim instanceof Animal && source.getEntity() instanceof LivingEntity killer && Jackal.isHunter(killer)) {
				victim.level().getEntitiesOfClass(Jackal.class, victim.getBoundingBox().inflate(KILL_SEEN_WITHIN, 12, KILL_SEEN_WITHIN))
						.forEach(jackal -> jackal.sawKill(killer));
			}
		});
	}
}
