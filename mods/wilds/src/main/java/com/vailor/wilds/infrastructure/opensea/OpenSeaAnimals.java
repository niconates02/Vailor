package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Animals of the open sea and the reefs. All but the colossal squid are gentle. */
public final class OpenSeaAnimals {
	public static final EntityType<MantaRay> MANTA_RAY = AnimalType.of("manta_ray", MantaRay::new, MobCategory.WATER_CREATURE)
			.sized(2.4F, 0.7F, 0.4F)
			.with(builder -> builder.clientTrackingRange(10))
			.attributes(MantaRay.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning.inGroups(MantaRay.class, 3, 2))
			.spawning(1, 1, 2)
			.register();

	public static final EntityType<WhaleShark> WHALE_SHARK = AnimalType.of("whale_shark", WhaleShark::new, MobCategory.WATER_CREATURE)
			.sized(2.2F, 1.6F, 0.9F)
			.with(builder -> builder.clientTrackingRange(16))
			.attributes(WhaleShark.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning::aloneInTheDeep)
			.spawning(1, 1, 2)
			.register();

	public static final EntityType<Jellyfish> JELLYFISH = AnimalType.of("jellyfish", Jellyfish::new, MobCategory.WATER_AMBIENT)
			.sized(0.7F, 1.2F, 0.9F)
			.attributes(Jellyfish.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning.inGroups(Jellyfish.class, 3, 6))
			.spawning(2, 3, 6)
			.register();

	public static final EntityType<Octopus> OCTOPUS = AnimalType.of("octopus", Octopus::new, MobCategory.WATER_AMBIENT)
			.sized(0.8F, 0.8F, 0.45F)
			.attributes(Octopus.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning::onTheReef)
			.spawning(4, 1, 1)
			.register();

	/** Counted with the glow squids, so that they take no room from the squids and whales above. */
	public static final EntityType<GiantSquid> GIANT_SQUID = AnimalType.of("giant_squid", GiantSquid::new, MobCategory.UNDERGROUND_WATER_CREATURE)
			.sized(1.8F, 2, 1)
			.with(builder -> builder.clientTrackingRange(12))
			.attributes(GiantSquid.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning.inTheDark(GiantSquid.class, 20, 3))
			.spawning(1, 1, 1)
			.register();

	public static final EntityType<ColossalSquid> COLOSSAL_SQUID = AnimalType.of("colossal_squid", ColossalSquid::new, MobCategory.UNDERGROUND_WATER_CREATURE)
			.sized(2.8F, 3, 1.5F)
			.with(builder -> builder.clientTrackingRange(12))
			.attributes(ColossalSquid.createAttributes())
			.placed(Spawning.IN_WATER, OpenSeaSpawning.inTheDark(ColossalSquid.class, 26, 5))
			.spawning(1, 1, 1)
			.register();

	private OpenSeaAnimals() {
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		EatJellyfishGoal.register();
	}
}
