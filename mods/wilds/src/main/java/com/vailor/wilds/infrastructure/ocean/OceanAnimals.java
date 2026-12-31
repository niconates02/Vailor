package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.behaviour.ExtraSpawns;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;

/** Animals of the sea and cold coasts. */
public final class OceanAnimals {
	public static final EntityType<GreatWhiteShark> GREAT_WHITE_SHARK =
			AnimalType.of("great_white_shark", GreatWhiteShark::new, MobCategory.WATER_CREATURE)
					.sized(1.32F, 1.2F, 0.7F).grown(1.5F)
					.attributes(GreatWhiteShark.createAttributes())
					.placed(Spawning.IN_WATER, Spawning::inOpenSea)
					.spawning(1, 1, 1)
					.register();

	public static final EntityType<HammerheadShark> HAMMERHEAD_SHARK =
			AnimalType.of("hammerhead_shark", HammerheadShark::new, MobCategory.WATER_CREATURE)
					.sized(1.2F, 0.9F, 0.5F).grown(1.3F)
					.attributes(HammerheadShark.createAttributes())
					.placed(Spawning.IN_WATER, Spawning::inOpenSea)
					.spawning(1, 2, 3)
					.register();

	public static final EntityType<Orca> ORCA =
			AnimalType.of("orca", Orca::new, MobCategory.WATER_CREATURE)
					.sized(1.9F, 1.6F, 0.9F).grown(1.5F)
					.attributes(Orca.createAttributes())
					.placed(Spawning.IN_WATER, OceanSpawning::nowAndThen)
					.spawning(1, 2, 3)
					.register();

	public static final EntityType<Whale> WHALE =
			AnimalType.of("whale", Whale::new, MobCategory.WATER_CREATURE)
					.sized(4.5F, 3.2F, 1.8F)
					.with(builder -> builder.clientTrackingRange(16))
					.attributes(Whale.createAttributes())
					.placed(Spawning.IN_WATER, OceanSpawning::inTheDeep)
					.spawning(1, 1, 2)
					.register();

	public static final EntityType<SpermWhale> SPERM_WHALE =
			AnimalType.of("sperm_whale", SpermWhale::new, MobCategory.WATER_CREATURE)
					.sized(4.5F, 3.2F, 1.8F)
					.with(builder -> builder.clientTrackingRange(16))
					.attributes(SpermWhale.createAttributes())
					.placed(Spawning.IN_WATER, OceanSpawning::overSquid)
					.spawning(1, 1, 2)
					.register();

	public static final EntityType<Narwhal> NARWHAL =
			AnimalType.of("narwhal", Narwhal::new, MobCategory.WATER_CREATURE)
					.sized(1.1F, 0.8F, 0.5F)
					.attributes(Narwhal.createAttributes())
					.placed(Spawning.IN_WATER, OceanSpawning::nowAndThen)
					.spawning(1, 2, 4)
					.register();

	public static final EntityType<Seal> SEAL = AnimalType.of("seal", Seal::new, MobCategory.CREATURE)
			.sized(0.95F, 0.7F, 0.45F)
			.attributes(Seal.createAttributes())
			.placed(OceanSpawning.ON_SHORE, OceanSpawning::onTheShore)
			.spawning(3, 2, 3)
			.register();

	public static final EntityType<Stingray> STINGRAY = AnimalType.of("stingray", Stingray::new, MobCategory.WATER_AMBIENT)
			.sized(1.1F, 0.25F, 0.15F)
			.attributes(Stingray.createAttributes())
			.placed(Spawning.IN_WATER, OceanSpawning::overShallowSand)
			.spawning(4, 1, 2)
			.register();

	public static final EntityType<Walrus> WALRUS = AnimalType.of("walrus", Walrus::new, MobCategory.CREATURE)
			.sized(1.6F, 1.4F, 1.1F).grown(1.15F)
			.attributes(Walrus.createAttributes())
			.placed(OceanSpawning.ON_SHORE, OceanSpawning::onTheShore)
			.spawning(2, 2, 4)
			.register();

	private OceanAnimals() {
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		// The polar bear is the only other animal there and weighs 1. The tags would let these crowd it out, and even so
		// it needs 2 more to stay the commonest.
		ExtraSpawns.add(SEAL, 1, 1, 2, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
		ExtraSpawns.add(WALRUS, 1, 1, 2, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
		ExtraSpawns.add(EntityTypes.POLAR_BEAR, 2, 1, 2, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
	}
}
