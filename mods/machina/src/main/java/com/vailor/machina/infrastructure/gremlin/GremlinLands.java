package com.vailor.machina.infrastructure.gremlin;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.gremlin.GremlinKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/** Which kind lives where: in the biomes of the tag {@code gremlins/<kind>}, and nowhere else by itself. */
final class GremlinLands {
	private static final Map<GremlinKind, TagKey<Biome>> HOMES = new EnumMap<>(GremlinKind.class);

	static {
		for (GremlinKind kind : GremlinKind.values()) {
			HOMES.put(kind, TagKey.create(Registries.BIOME, MachinaMod.id("gremlins/" + kind.id())));
		}
	}

	private GremlinLands() {
	}

	/** The kind of a biome, or null if none lives there. */
	static @Nullable GremlinKind nativeTo(Holder<Biome> biome) {
		for (var home : HOMES.entrySet()) {
			if (biome.is(home.getValue())) {
				return home.getKey();
			}
		}
		return null;
	}

	/** The same, but with an answer for every place, as one may be brought anywhere. */
	static GremlinKind of(ServerLevelAccessor level, BlockPos pos) {
		GremlinKind kind = nativeTo(level.getBiome(pos));
		if (kind != null) {
			return kind;
		}
		float warmth = level.getBiome(pos).value().getBaseTemperature();
		return level.dimensionType().hasCeiling() ? GremlinKind.NETHER : warmth < 0.3F ? GremlinKind.COLD : warmth > 1 ? GremlinKind.MESA : GremlinKind.SWAMP;
	}
}
