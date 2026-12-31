package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.infrastructure.kit.AnimalType;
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

/** The smaller pets of house and garden. */
public final class HomePets {
	public static final EntityType<RedPanda> RED_PANDA = AnimalType.of("red_panda", RedPanda::new, MobCategory.CREATURE)
			.sized(0.6F, 0.6F, 0.45F).attributes(RedPanda.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 1, 2).register();
	public static final EntityType<Fennec> FENNEC = AnimalType.of("fennec", Fennec::new, MobCategory.CREATURE)
			.sized(0.5F, 0.55F, 0.4F).attributes(Fennec.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 1, 2).register();
	public static final EntityType<Tortoise> TORTOISE = AnimalType.of("tortoise", Tortoise::new, MobCategory.CREATURE)
			.sized(0.95F, 0.7F, 0.4F).seat(0.68F).attributes(Tortoise.createAttributes())
			.placed(Spawning.ON_LAND, HomePets::onOpenGround).spawning(2, 1, 1).register();
	public static final EntityType<Chameleon> CHAMELEON = AnimalType.of("chameleon", Chameleon::new, MobCategory.CREATURE)
			.sized(0.5F, 0.4F, 0.25F).attributes(Chameleon.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(2, 1, 1).register();
	public static final EntityType<Gecko> GECKO = AnimalType.of("gecko", Gecko::new, MobCategory.CREATURE)
			.sized(0.4F, 0.2F, 0.12F).attributes(Gecko.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 1, 2).register();
	public static final EntityType<GuineaPig> GUINEA_PIG = AnimalType.of("guinea_pig", GuineaPig::new, MobCategory.CREATURE)
			.sized(0.45F, 0.4F, 0.25F).attributes(GuineaPig.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 2, 3).register();
	public static final EntityType<Hamster> HAMSTER = AnimalType.of("hamster", Hamster::new, MobCategory.CREATURE)
			.sized(0.35F, 0.3F, 0.18F).attributes(Hamster.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 1, 2).register();
	public static final EntityType<LopRabbit> LOP_RABBIT = AnimalType.of("lop_rabbit", LopRabbit::new, MobCategory.CREATURE)
			.sized(0.6F, 0.75F, 0.55F).grown(0.85F).attributes(LopRabbit.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(3, 2, 3).register();
	public static final EntityType<AngoraRabbit> ANGORA_RABBIT = AnimalType.of("angora_rabbit", AngoraRabbit::new, MobCategory.CREATURE)
			.sized(0.65F, 0.8F, 0.55F).grown(0.85F).attributes(AngoraRabbit.createAttributes()).placed(Spawning.ON_LAND, HomePets::onOpenGround)
			.spawning(1, 1, 2).register();

	private HomePets() {
	}

	/**
	 * Grass, sand, moss or podzol in daylight. These lands offer few animals, so that even the lowest
	 * weight is much; half the tries fail.
	 */
	private static boolean onOpenGround(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		boolean ground = level.getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD) || level.getBlockState(pos.below()).is(BlockTags.SAND)
				|| level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON);
		return EntitySpawnReason.isSpawner(reason) || ground && level.getRawBrightness(pos, 0) > 8 && random.nextBoolean();
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		Shoulders.allow(CHAMELEON, Chameleon::changeOnShoulder);
	}
}
