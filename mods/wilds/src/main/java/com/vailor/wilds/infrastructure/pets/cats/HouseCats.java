package com.vailor.wilds.infrastructure.pets.cats;

import com.vailor.wilds.domain.pets.StrayCats;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Cats of a breed. They have no biomes: see {@link StrayCatSpawner}. */
public final class HouseCats {
	/** The game draws its cat at this size too. */
	private static final float AS_A_CAT = 0.8F;

	public static final EntityType<MaineCoon> MAINE_COON = AnimalType.of("maine_coon", MaineCoon::new, MobCategory.CREATURE)
			.sized(0.6F, 0.75F, 0.55F).attributes(HouseCat.build(14, 0.29, 4)).register();
	public static final EntityType<Sphynx> SPHYNX = AnimalType.of("sphynx", Sphynx::new, MobCategory.CREATURE)
			.sized(0.75F, 0.875F, 0.6F).grown(AS_A_CAT).attributes(HouseCat.build(10, 0.3, 3)).register();
	public static final EntityType<Bengal> BENGAL = AnimalType.of("bengal", Bengal::new, MobCategory.CREATURE)
			.sized(0.75F, 0.875F, 0.6F).grown(AS_A_CAT).attributes(HouseCat.build(10, 0.33, 3)).register();
	public static final EntityType<ScottishFold> SCOTTISH_FOLD = AnimalType.of("scottish_fold", ScottishFold::new, MobCategory.CREATURE)
			.sized(0.75F, 0.875F, 0.6F).grown(AS_A_CAT).attributes(HouseCat.build(10, 0.28, 3)).register();

	private HouseCats() {
	}

	public static EntityType<? extends HouseCat> cat(StrayCats.Breed breed) {
		return switch (breed) {
			case MAINE_COON -> MAINE_COON;
			case SPHYNX -> SPHYNX;
			case BENGAL -> BENGAL;
			case SCOTTISH_FOLD -> SCOTTISH_FOLD;
		};
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		StrayCatSpawner.register();
	}
}
