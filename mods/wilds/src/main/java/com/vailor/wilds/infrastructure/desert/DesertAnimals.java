package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;

/** Animals of the desert, and small life anywhere. */
public final class DesertAnimals {
	private static final int BY_DAY_ONE_IN = 2;
	private static final SpawnPlacements.SpawnPredicate<Scorpion> SCORPIONS = SmallAnimal.outside("scorpion", 3, 2);
	public static final EntityType<Scorpion> SCORPION = AnimalType.of("scorpion", Scorpion::new, MobCategory.AMBIENT)
			.sized(0.5F, 0.25F, 0.15F)
			.attributes(Scorpion.createAttributes())
			.placed(Spawning.ON_LAND, DesertAnimals::mostlyByNight)
			.spawning(5, 1, 1)
			.register();
	public static final EntityType<Rattlesnake> RATTLESNAKE = AnimalType.of("rattlesnake", Rattlesnake::new, MobCategory.AMBIENT)
			.sized(0.7F, 0.25F, 0.15F)
			.attributes(Rattlesnake.createAttributes())
			.placed(Spawning.ON_LAND, SmallAnimal.outside("rattlesnake", 2, 2))
			.spawning(3, 1, 1)
			.register();
	public static final EntityType<Roadrunner> ROADRUNNER = AnimalType.of("roadrunner", Roadrunner::new, MobCategory.CREATURE)
			.sized(0.5F, 0.75F, 0.65F)
			.attributes(Roadrunner.createAttributes())
			.placed(Spawning.ON_LAND, DesertAnimals::onOpenGround)
			.spawning(6, 1, 2)
			.register();
	public static final EntityType<Lizard> LIZARD = AnimalType.of("lizard", Lizard::new, MobCategory.AMBIENT)
			.sized(0.5F, 0.25F, 0.15F)
			.attributes(Lizard.createAttributes())
			.placed(Spawning.ON_LAND, SmallAnimal.outside("lizard", 3, 1))
			.spawning(10, 1, 2)
			.register();
	public static final EntityType<Snail> SNAIL = AnimalType.of("snail", Snail::new, MobCategory.AMBIENT)
			.sized(0.35F, 0.3F, 0.2F)
			.attributes(Snail.createAttributes())
			.placed(Spawning.ON_LAND, SmallAnimal.outside("snail", 3, 1))
			.spawning(8, 1, 2)
			.register();
	public static final EntityType<Beetle> BEETLE = AnimalType.of("beetle", Beetle::new, MobCategory.AMBIENT)
			.sized(0.3F, 0.2F, 0.15F)
			.attributes(Beetle.createAttributes())
			.placed(Spawning.ON_LAND, SmallAnimal.outside("beetle", 4, 1))
			.spawning(8, 1, 3)
			.register();

	private DesertAnimals() {
	}

	private static boolean mostlyByNight(EntityType<Scorpion> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		boolean itsTime = EntitySpawnReason.isSpawner(reason) || level.getLevel().isDarkOutside() || random.nextInt(BY_DAY_ONE_IN) == 0;
		return itsTime && SCORPIONS.test(type, level, reason, pos, random);
	}

	/** Deserts have no grass, which is where animals usually appear. */
	private static boolean onOpenGround(EntityType<Roadrunner> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return level.getBlockState(pos.below()).is(AnimalType.blockTag("roadrunners_live_on"))
				&& (EntitySpawnReason.isSpawner(reason) || level.getRawBrightness(pos, 0) > 8);
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		DesertFood.register();
	}
}
