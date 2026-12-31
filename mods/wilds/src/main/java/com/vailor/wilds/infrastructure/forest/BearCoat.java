package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * The kinds of bear. Saved by number, so new ones go at the end. Each lives in the biomes of the tag
 * {@code bears/<name>}; everywhere else a bear is brown.
 */
public enum BearCoat {
	BROWN(1),
	BLACK(0.88),
	CINNAMON(0.92),
	SPIRIT(0.92),
	SUN(0.72),
	MOON(0.82),
	RUST(0.88);

	private final double size;
	private final TagKey<Biome> biomes = TagKey.create(Registries.BIOME, AnimalType.id("bears/" + name().toLowerCase(Locale.ROOT)));

	BearCoat(double size) {
		this.size = size;
	}

	public double size() {
		return size;
	}

	public static BearCoat of(Holder<Biome> biome) {
		for (BearCoat coat : values()) {
			if (biome.is(coat.biomes)) {
				return coat;
			}
		}
		return BROWN;
	}
}
