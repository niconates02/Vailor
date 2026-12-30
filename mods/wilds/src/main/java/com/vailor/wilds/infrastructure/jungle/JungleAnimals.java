package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.infrastructure.behaviour.ExtraSpawns;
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
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;

/** Animals of the jungle. */
public final class JungleAnimals {
	public static final EntityType<Monkey> MONKEY = AnimalType.of("monkey", Monkey::new, MobCategory.CREATURE)
			.sized(0.55F, 0.85F, 0.7F)
			.attributes(Monkey.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::onForestFloor)
			.spawning(4, 3, 5)
			.register();

	public static final EntityType<Macaw> MACAW = AnimalType.of("macaw", Macaw::new, MobCategory.CREATURE)
			.sized(0.5F, 0.8F, 0.65F)
			.attributes(Macaw.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::onForestFloor)
			.spawning(4, 2, 2)
			.register();

	public static final EntityType<Toucan> TOUCAN = AnimalType.of("toucan", Toucan::new, MobCategory.CREATURE)
			.sized(0.5F, 0.7F, 0.55F)
			.attributes(Toucan.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::onForestFloor)
			.spawning(3, 2, 2)
			.register();

	public static final EntityType<Tiger> TIGER = AnimalType.of("tiger", Tiger::new, MobCategory.CREATURE)
			.sized(1.2F, 1.25F, 1.05F).grown(1.3F)
			.attributes(Tiger.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::onForestFloor)
			.spawning(1, 1, 1)
			.register();

	public static final EntityType<Gorilla> GORILLA = AnimalType.of("gorilla", Gorilla::new, MobCategory.CREATURE)
			.sized(1.25F, 1.5F, 1.3F).grown(1.2F)
			.attributes(Gorilla.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::onForestFloor)
			.spawning(2, 3, 5)
			.register();

	public static final EntityType<Anaconda> ANACONDA = AnimalType.of("anaconda", Anaconda::new, MobCategory.CREATURE)
			.sized(1.3F, 0.55F, 0.4F)
			.attributes(Anaconda.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, Spawning::atTheWatersEdge)
			.spawning(1, 1, 1)
			.register();

	public static final EntityType<Butterfly> BUTTERFLY = AnimalType.of("butterfly", Butterfly::new, MobCategory.AMBIENT)
			.sized(0.4F, 0.3F, 0.15F)
			.attributes(Butterfly.createAttributes())
			.placed(Spawning.ON_LAND, JungleAnimals::inTheSun)
			.spawning(4, 2, 4)
			.register();

	private JungleAnimals() {
	}

	/** Bamboo jungle has podzol where other jungles have grass, so any soil will do. */
	private static boolean onForestFloor(EntityType<? extends Animal> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		BlockState below = level.getBlockState(pos.below());
		return (below.is(BlockTags.SUBSTRATE_OVERWORLD) || below.is(BlockTags.LOGS) || below.is(BlockTags.LEAVES))
				&& (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8);
	}

	private static boolean inTheSun(EntityType<? extends Animal> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || level.getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD)
				&& level.getMaxLocalRawBrightness(pos) > 10 && level.canSeeSky(pos);
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		ExtraSpawns.add(ANACONDA, 1, 1, 1, Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.SPARSE_JUNGLE);
		Shoulders.allow(MONKEY, owner -> { });
		Shoulders.allow(MACAW, Macaw::warnFromShoulder);
		Shoulders.allow(TOUCAN, owner -> { });
	}
}
