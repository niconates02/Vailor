package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.MixedHerds;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ServerLevelAccessor;

/** Animals of dry, open grassland. */
public final class SavannaAnimals {
	/** Clear blocks a very large animal wants on every side of where it appears. */
	private static final double ELBOW_ROOM = 1;

	public static final EntityType<Elephant> ELEPHANT = AnimalType.of("elephant", Elephant::new, MobCategory.CREATURE)
			.sized(2.2F, 2.8F, 2.3F).seat(2.75F).grown(1.3F)
			.attributes(Elephant.createAttributes())
			.placed(Spawning.ON_LAND, SavannaAnimals::withRoom).spawning(3, 3, 4).register();
	public static final EntityType<Lion> LION = AnimalType.of("lion", Lion::new, MobCategory.CREATURE)
			.sized(1.1F, 1.3F, 1.15F).grown(1.25F)
			.attributes(Lion.createAttributes()).spawning(3, 3, 4).register();
	public static final EntityType<Zebra> ZEBRA = AnimalType.of("zebra", Zebra::new, MobCategory.CREATURE)
			.sized(1.2F, 1.5F, 1.45F).seat(1.35F)
			.attributes(Zebra.createAttributes()).spawning(8, 3, 5).register();
	public static final EntityType<Gazelle> GAZELLE = AnimalType.of("gazelle", Gazelle::new, MobCategory.CREATURE)
			.sized(0.8F, 1.35F, 1.2F)
			.attributes(Gazelle.createAttributes()).spawning(6, 4, 6).register();
	public static final EntityType<Warthog> WARTHOG = AnimalType.of("warthog", Warthog::new, MobCategory.CREATURE)
			.sized(0.9F, 0.95F, 0.8F)
			.attributes(Warthog.createAttributes()).spawning(4, 2, 4).register();
	public static final EntityType<Giraffe> GIRAFFE = AnimalType.of("giraffe", Giraffe::new, MobCategory.CREATURE)
			.sized(1.4F, 3.9F, 3.7F).grown(1.15F)
			.attributes(Giraffe.createAttributes())
			.placed(Spawning.ON_LAND, SavannaAnimals::withRoom).spawning(4, 2, 3).register();
	/** Of the plains rather than the savanna. */
	public static final EntityType<Bison> BISON = AnimalType.of("bison", Bison::new, MobCategory.CREATURE)
			.sized(1.4F, 1.9F, 1.3F)
			.attributes(Bison.createAttributes())
			.placed(Spawning.ON_LAND, SavannaAnimals::withRoom).spawning(4, 4, 6).register();
	public static final EntityType<Rhino> RHINO = AnimalType.of("rhino", Rhino::new, MobCategory.CREATURE)
			.sized(1.46F, 1.7F, 1.2F).grown(1.35F)
			.attributes(Rhino.createAttributes())
			.placed(Spawning.ON_LAND, SavannaAnimals::withRoom).spawning(1, 1, 2).register();
	public static final EntityType<Hyena> HYENA = AnimalType.of("hyena", Hyena::new, MobCategory.CREATURE)
			.sized(0.9F, 1.1F, 0.95F)
			.attributes(Hyena.createAttributes()).spawning(2, 3, 4).register();

	private SavannaAnimals() {
	}

	private static boolean withRoom(EntityType<? extends Animal> type, ServerLevelAccessor level, EntitySpawnReason reason,
			BlockPos pos, RandomSource random) {
		return Spawning.onGrass(type, level, reason, pos, random) && (EntitySpawnReason.isSpawner(reason)
				|| level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5).inflate(ELBOW_ROOM, 0, ELBOW_ROOM)));
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		MixedHerds.register();
	}
}
