package com.vailor.encore.infrastructure.wildfire;

import com.vailor.encore.infrastructure.EncoreContent;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import org.jspecify.annotations.Nullable;

/** The monsters of a nether fortress, and a wildfire among them. */
public final class FortressGuests {
	/** The others add up to 28. */
	private static final int WEIGHT = 1;

	private static @Nullable WeightedList<MobSpawnSettings.SpawnerData> extended;

	private FortressGuests() {
	}

	/** Any other list comes back as it is. */
	public static synchronized WeightedList<MobSpawnSettings.SpawnerData> withWildfire(WeightedList<MobSpawnSettings.SpawnerData> list) {
		if (list != NetherFortressStructure.FORTRESS_ENEMIES) {
			return list;
		}
		if (extended == null) {
			WeightedList.Builder<MobSpawnSettings.SpawnerData> all = WeightedList.builder();
			list.unwrap().forEach(entry -> all.add(entry.value(), entry.weight()));
			all.add(new MobSpawnSettings.SpawnerData(EncoreContent.WILDFIRE, new ConstantInt(1)), WEIGHT);
			extended = all.build();
		}
		return extended;
	}
}
