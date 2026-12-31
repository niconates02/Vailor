package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.river.RiverSpawning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;

/** The woods where it is always autumn. Some animals have a coat of their own there. */
public final class Autumn {
	public static final TagKey<Biome> WOODS = TagKey.create(Registries.BIOME, AnimalType.id("always_autumn"));

	private Autumn() {
	}

	/** In those woods, or on a river beside them. */
	public static boolean isAt(ServerLevelAccessor level, BlockPos pos) {
		return level.getBiome(pos).is(WOODS) || level.getBiome(pos).is(BiomeTags.IS_RIVER) && RiverSpawning.isNear(level.getLevel(), pos, WOODS);
	}
}
