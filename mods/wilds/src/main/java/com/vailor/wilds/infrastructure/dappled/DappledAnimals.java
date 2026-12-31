package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.river.RiverSpawning;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The animals of the dappled forest, where it is always autumn, and of the rivers beside it. */
public final class DappledAnimals {
	public static final EntityType<Lynx> LYNX = AnimalType.of("lynx", Lynx::new, MobCategory.CREATURE)
			.sized(0.7F, 0.85F, 0.7F)
			.attributes(Lynx.createAttributes()).spawning(1, 1, 1).register();
	public static final EntityType<Turkey> TURKEY = AnimalType.of("turkey", Turkey::new, MobCategory.CREATURE)
			.sized(0.65F, 0.95F, 0.85F)
			.attributes(Turkey.createAttributes()).spawning(4, 3, 5).register();
	public static final EntityType<Goose> GOOSE = AnimalType.of("goose", Goose::new, MobCategory.CREATURE)
			.sized(0.7F, 1.1F, 1.0F)
			.attributes(Goose.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("goose", 7))
			.spawning(3, 4, 7).register();
	public static final EntityType<GiantSalamander> GIANT_SALAMANDER =
			AnimalType.of("giant_salamander", GiantSalamander::new, MobCategory.CREATURE)
					.sized(1.1F, 0.5F, 0.3F)
					.attributes(GiantSalamander.createAttributes())
					.placed(Spawning.IN_WATER, RiverSpawning.inTheWatersOf("giant_salamander", 2))
					.spawning(2, 1, 1).register();
	public static final EntityType<Crayfish> CRAYFISH = AnimalType.of("crayfish", Crayfish::new, MobCategory.WATER_AMBIENT)
			.sized(0.45F, 0.3F, 0.2F)
			.attributes(Crayfish.createAttributes())
			.placed(Spawning.IN_WATER, RiverSpawning.inTheWatersOf("crayfish", 3))
			.spawning(3, 1, 3).register();
	public static final EntityType<RedSalmon> RED_SALMON = AnimalType.of("red_salmon", RedSalmon::new, MobCategory.WATER_AMBIENT)
			.sized(0.7F, 0.4F, 0.26F)
			.attributes(RedSalmon.createAttributes())
			.placed(Spawning.IN_WATER, RiverSpawning.inTheWatersOf("red_salmon", RedSalmon.MOST_TOGETHER))
			.spawning(6, 4, 6).register();

	private DappledAnimals() {
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		DappledFood.register();
	}
}
