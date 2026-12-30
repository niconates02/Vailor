package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.behaviour.ExtraSpawns;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.MixedHerds;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.pets.Shoulders;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;

/** Animals of woods and mountains. */
public final class ForestAnimals {
	public static final EntityType<Bear> BEAR = AnimalType.of("bear", Bear::new, MobCategory.CREATURE)
			.sized(1.2F, 1.2F, 0.85F).grown(1.45F)
			.attributes(Bear.createAttributes()).placed(Spawning.ON_LAND, ForestAnimals::onForestFloor).spawning(1, 1, 2).register();
	public static final EntityType<Deer> DEER = AnimalType.of("deer", Deer::new, MobCategory.CREATURE)
			.sized(0.9F, 1.6F, 1.5F)
			.attributes(Deer.createAttributes()).placed(Spawning.ON_LAND, ForestAnimals::onForestFloor).spawning(4, 3, 5).register();
	public static final EntityType<Boar> BOAR = AnimalType.of("boar", Boar::new, MobCategory.CREATURE)
			.sized(0.95F, 1.0F, 0.75F)
			.attributes(Boar.createAttributes()).spawning(3, 2, 4).register();
	public static final EntityType<Raccoon> RACCOON = AnimalType.of("raccoon", Raccoon::new, MobCategory.CREATURE)
			.sized(0.6F, 0.6F, 0.45F)
			.attributes(Raccoon.createAttributes()).spawning(2, 1, 2).register();
	public static final EntityType<Owl> OWL = AnimalType.of("owl", Owl::new, MobCategory.CREATURE)
			.sized(0.5F, 0.8F, 0.65F)
			.attributes(Owl.createAttributes()).placed(Spawning.ON_LAND, ForestAnimals::onForestFloor).spawning(2, 1, 2).register();
	public static final EntityType<Moose> MOOSE = AnimalType.of("moose", Moose::new, MobCategory.CREATURE)
			.sized(1.5F, 2.1F, 1.95F).seat(1.75F)
			.attributes(Moose.createAttributes()).placed(Spawning.ON_LAND, ForestAnimals::onForestFloor).spawning(1, 1, 2).register();
	public static final EntityType<Eagle> EAGLE = AnimalType.of("eagle", Eagle::new, MobCategory.CREATURE)
			.sized(0.8F, 0.95F, 0.8F)
			.attributes(Eagle.createAttributes()).placed(Spawning.ON_LAND, Eagle::onAMountain).spawning(1, 1, 2).register();
	public static final EntityType<Skunk> SKUNK = AnimalType.of("skunk", Skunk::new, MobCategory.CREATURE)
			.sized(0.6F, 0.5F, 0.35F)
			.attributes(Skunk.createAttributes()).spawning(2, 1, 2).register();
	public static final EntityType<Snake> SNAKE = AnimalType.of("snake", Snake::new, MobCategory.CREATURE)
			.sized(0.7F, 0.3F, 0.2F)
			.attributes(Snake.createAttributes()).spawning(2, 1, 1).register();
	public static final EntityType<Duck> DUCK = AnimalType.of("duck", Duck::new, MobCategory.CREATURE)
			.sized(0.5F, 0.6F, 0.5F)
			.attributes(Duck.createAttributes()).placed(Spawning.ON_LAND_OR_IN_WATER, Spawning::atTheWatersEdge)
			.spawning(4, 2, 5).register();
	public static final EntityType<Squirrel> SQUIRREL = AnimalType.of("squirrel", Squirrel::new, MobCategory.CREATURE)
			.sized(0.4F, 0.45F, 0.35F)
			.attributes(Squirrel.createAttributes()).spawning(2, 1, 3).register();
	public static final EntityType<Woodpecker> WOODPECKER = AnimalType.of("woodpecker", Woodpecker::new, MobCategory.CREATURE)
			.sized(0.4F, 0.6F, 0.45F)
			.attributes(Woodpecker.createAttributes()).spawning(2, 1, 1).register();

	private ForestAnimals() {
	}

	/** The oldest forests have podzol where others have grass, and farm rules would leave them empty. */
	private static boolean onForestFloor(EntityType<? extends Animal> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return Spawning.onGrass(type, level, reason, pos, random) || level.getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD)
				&& (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8);
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		MixedHerds.register();
		BearArmor.register();
		Stink.register();
		// The far north has few kinds, and farm animals crowd them out.
		ExtraSpawns.add(DEER, 2, 3, 5, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
		ExtraSpawns.add(MOOSE, 1, 1, 2, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
		ExtraSpawns.add(BEAR, 1, 1, 2, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.WINDSWEPT_FOREST);
		ExtraSpawns.add(MOOSE, 2, 1, 2, Biomes.SNOWY_TAIGA);
		ExtraSpawns.add(OWL, 1, 1, 2, Biomes.SNOWY_TAIGA);
		// Everything together weighs 5 there, so these are not in the biome tags.
		ExtraSpawns.add(DEER, 1, 2, 3, Biomes.CHERRY_GROVE);
		ExtraSpawns.add(OWL, 1, 1, 2, Biomes.CHERRY_GROVE);
		// And 5 in meadows.
		ExtraSpawns.add(DEER, 1, 2, 3, Biomes.MEADOW);
		Shoulders.allow(RACCOON, owner -> { });
		Shoulders.allow(OWL, owner -> Owl.keepPhantomsOff(owner.level(), owner));
	}
}
