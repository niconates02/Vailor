package com.vailor.wilds.infrastructure.pets.birds;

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
import net.minecraft.world.level.block.state.BlockState;

/** The small parrots of dry lands with trees, which live in a cage as pets. */
public final class CageBirds {
	public static final EntityType<Budgie> BUDGIE = AnimalType.of("budgie", Budgie::new, MobCategory.CREATURE)
			.sized(0.4F, 0.65F, 0.5F).grown(0.75F).attributes(Budgie.createAttributes())
			.placed(Spawning.ON_LAND, CageBirds::nowAndThen).spawning(1, 3, 5).register();
	public static final EntityType<Cockatiel> COCKATIEL = AnimalType.of("cockatiel", Cockatiel::new, MobCategory.CREATURE)
			.sized(0.4F, 0.65F, 0.5F).grown(0.9F).attributes(Cockatiel.createAttributes())
			.placed(Spawning.ON_LAND, CageBirds::nowAndThen).spawning(1, 2, 4).register();

	private CageBirds() {
	}

	public static boolean isOne(EntityType<?> type) {
		return type == BUDGIE || type == COCKATIEL;
	}

	/** By day, on the ground or in a tree. A flock is much for the lowest weight, so half the tries fail. */
	private static boolean nowAndThen(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		BlockState below = level.getBlockState(pos.below());
		return EntitySpawnReason.isSpawner(reason) || (below.is(BlockTags.SUBSTRATE_OVERWORLD) || below.is(BlockTags.LEAVES))
				&& level.getRawBrightness(pos, 0) > 8 && random.nextBoolean();
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		Shoulders.allow(BUDGIE, Budgie::chatFromShoulder);
		Shoulders.allow(COCKATIEL, Cockatiel::chatFromShoulder);
	}
}
