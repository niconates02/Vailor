package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.pets.Strays;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.ComeAlong;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.pets.birds.CageBirds;
import com.vailor.wilds.infrastructure.pets.cats.HouseCats;
import com.vailor.wilds.infrastructure.pets.dogs.Corgi;
import com.vailor.wilds.infrastructure.pets.dogs.Dachshund;
import com.vailor.wilds.infrastructure.pets.dogs.Doberman;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import com.vailor.wilds.infrastructure.pets.dogs.Greyhound;
import com.vailor.wilds.infrastructure.pets.dogs.Hound;
import com.vailor.wilds.infrastructure.pets.dogs.Husky;
import com.vailor.wilds.infrastructure.pets.dogs.MountainDog;
import com.vailor.wilds.infrastructure.pets.dogs.Pomeranian;
import com.vailor.wilds.infrastructure.pets.dogs.Sheepdog;
import com.vailor.wilds.infrastructure.pets.dogs.Stabyhoun;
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

	// Those that came later. Like the others they come from villages, not from biomes.
	public static final EntityType<Doberman> DOBERMAN = AnimalType.of("doberman", Doberman::new, MobCategory.CREATURE)
			.sized(0.6F, 0.95F, 0.85F).attributes(Doberman.createAttributes()).register();
	public static final EntityType<Pomeranian> POMERANIAN = AnimalType.of("pomeranian", Pomeranian::new, MobCategory.CREATURE)
			.sized(0.45F, 0.5F, 0.4F).attributes(Pomeranian.createAttributes()).register();
	public static final EntityType<Stabyhoun> STABYHOUN = AnimalType.of("stabyhoun", Stabyhoun::new, MobCategory.CREATURE)
			.sized(0.6F, 0.85F, 0.75F).attributes(Stabyhoun.createAttributes()).register();
	public static final EntityType<Husky> HUSKY = AnimalType.of("husky", Husky::new, MobCategory.CREATURE)
			.sized(0.65F, 0.9F, 0.8F).attributes(Husky.createAttributes()).register();
	public static final EntityType<Corgi> CORGI = AnimalType.of("corgi", Corgi::new, MobCategory.CREATURE)
			.sized(0.55F, 0.6F, 0.5F).attributes(Corgi.createAttributes()).register();
	public static final EntityType<Dachshund> DACHSHUND = AnimalType.of("dachshund", Dachshund::new, MobCategory.CREATURE)
			.sized(0.5F, 0.45F, 0.35F).attributes(Dachshund.createAttributes()).register();
	public static final EntityType<Greyhound> GREYHOUND = AnimalType.of("greyhound", Greyhound::new, MobCategory.CREATURE)
			.sized(0.6F, 1, 0.9F).attributes(Greyhound.createAttributes()).register();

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
			case DOBERMAN -> DOBERMAN;
			case POMERANIAN -> POMERANIAN;
			case STABYHOUN -> STABYHOUN;
			case HUSKY -> HUSKY;
			case CORGI -> CORGI;
			case DACHSHUND -> DACHSHUND;
			case GREYHOUND -> GREYHOUND;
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
		HouseCats.register();
		CageBirds.register();
		StraySpawner.register();
	}
}
