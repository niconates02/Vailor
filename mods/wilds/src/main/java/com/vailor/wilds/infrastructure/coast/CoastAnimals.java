package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Animals of the beach, the kelp and the blue water beyond. */
public final class CoastAnimals {
	public static final EntityType<SeaOtter> SEA_OTTER = AnimalType.of("sea_otter", SeaOtter::new, MobCategory.CREATURE)
			.sized(0.6F, 0.45F, 0.3F)
			.attributes(SeaOtter.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, CoastSpawning::amongTheKelp)
			.spawning(2, 2, 4)
			.register();

	/** Weighs less than the turtles of the beach. */
	public static final EntityType<Seagull> SEAGULL = AnimalType.of("seagull", Seagull::new, MobCategory.CREATURE)
			.sized(0.45F, 0.85F, 0.75F)
			.attributes(Seagull.createAttributes())
			.placed(Spawning.ON_LAND, CoastSpawning::onTheBeach)
			.spawning(6, 3, 6)
			.register();

	public static final EntityType<Pelican> PELICAN = AnimalType.of("pelican", Pelican::new, MobCategory.CREATURE)
			.sized(0.7F, 1.4F, 1.25F)
			.attributes(Pelican.createAttributes())
			.placed(Spawning.ON_LAND, CoastSpawning::onTheBeach)
			.spawning(1, 1, 3)
			.register();

	/** Cod weigh 8 to 15 in the same seas. */
	public static final EntityType<Tuna> TUNA = AnimalType.of("tuna", Tuna::new, MobCategory.WATER_AMBIENT)
			.sized(0.6F, 0.5F, 0.3F)
			.attributes(Tuna.createAttributes())
			.placed(Spawning.IN_WATER, CoastSpawning::inTheBlue)
			.spawning(2, 4, 7)
			.register();

	private CoastAnimals() {
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		CoastFood.register();
	}
}
