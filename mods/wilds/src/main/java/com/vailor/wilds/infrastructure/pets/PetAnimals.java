package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.pets.Strays;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.ComeAlong;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import com.vailor.wilds.infrastructure.pets.dogs.Hound;
import com.vailor.wilds.infrastructure.pets.dogs.MountainDog;
import com.vailor.wilds.infrastructure.pets.dogs.Sheepdog;
import com.vailor.wilds.infrastructure.pets.dogs.StraySpawner;
import com.vailor.wilds.infrastructure.pets.dogs.Terrier;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;

/** Small animals kept for company, and what pets of every group share. Dogs have no biomes: see {@link StraySpawner}. */
public final class PetAnimals {
	public static final EntityType<Sheepdog> SHEEPDOG = AnimalType.of("sheepdog", Sheepdog::new, MobCategory.CREATURE)
			.sized(0.6F, 0.85F, 0.7F).attributes(Sheepdog.createAttributes()).register();
	public static final EntityType<Hound> HOUND = AnimalType.of("hound", Hound::new, MobCategory.CREATURE)
			.sized(0.65F, 0.9F, 0.75F).attributes(Hound.createAttributes()).register();
	public static final EntityType<Terrier> TERRIER = AnimalType.of("terrier", Terrier::new, MobCategory.CREATURE)
			.sized(0.5F, 0.6F, 0.5F).attributes(Terrier.createAttributes()).register();
	public static final EntityType<MountainDog> MOUNTAIN_DOG = AnimalType.of("mountain_dog", MountainDog::new, MobCategory.CREATURE)
			.sized(0.9F, 1.1F, 0.95F).attributes(MountainDog.createAttributes()).register();

	public static final EntityType<Ferret> FERRET = AnimalType.of("ferret", Ferret::new, MobCategory.CREATURE)
			.sized(0.5F, 0.4F, 0.3F).attributes(Ferret.createAttributes())
			.placed(Spawning.ON_LAND, PetAnimals::nowAndThen).spawning(1, 1, 1).register();
	public static final EntityType<Hedgehog> HEDGEHOG = AnimalType.of("hedgehog", Hedgehog::new, MobCategory.CREATURE)
			.sized(0.5F, 0.45F, 0.3F).attributes(Hedgehog.createAttributes()).spawning(1, 1, 2).register();

	private PetAnimals() {
	}

	public static EntityType<? extends Dog> dog(Strays.Breed breed) {
		return switch (breed) {
			case SHEEPDOG -> SHEEPDOG;
			case HOUND -> HOUND;
			case TERRIER -> TERRIER;
			case MOUNTAIN_DOG -> MOUNTAIN_DOG;
		};
	}

	/** For lands that offer so few animals that the lowest weight is still too much. */
	private static boolean nowAndThen(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return (EntitySpawnReason.isSpawner(reason) || random.nextBoolean()) && Spawning.onGrass(type, level, reason, pos, random);
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		ComeAlong.register();
		Shoulders.register();
		Shoulders.allow(FERRET, owner -> { });
		PetGoods.register();
		HomePets.register();
		StraySpawner.register();
	}
}
