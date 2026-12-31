package com.vailor.wilds.plants.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/**
 * Lets a patch grow only in or near a biome. A river is the same biome everywhere, so this is how a plant keeps to
 * the rivers of one forest. It asks the generator, not the chunks: those next door may not exist yet.
 */
public record BesideBiome(HolderSet<Biome> biomes, int reach) implements PlacementFilter {
	private static final int STEP = 16;

	public static final MapCodec<BesideBiome> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			RegistryCodecs.holderSet(Registries.BIOME).fieldOf("biomes").forGetter(BesideBiome::biomes),
			Codec.intRange(0, 128).fieldOf("reach").forGetter(BesideBiome::reach)
	).apply(fields, BesideBiome::new));

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		NoiseBiomeResolver resolver = context.generator().getBiomeSource()
				.createUncachedResolver(context.level().getLevel().getChunkSource().randomState());
		return isNear(resolver, origin);
	}

	public boolean isNear(NoiseBiomeResolver resolver, BlockPos origin) {
		int rings = reach / STEP;
		for (int dx = -rings; dx <= rings; dx++) {
			for (int dz = -rings; dz <= rings; dz++) {
				if (dx * dx + dz * dz <= rings * rings && biomes.contains(resolver.getNoiseBiome(
						QuartPos.fromBlock(origin.getX() + dx * STEP), QuartPos.fromBlock(origin.getY()),
						QuartPos.fromBlock(origin.getZ() + dz * STEP)))) {
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public MapCodec<BesideBiome> codec() {
		return CODEC;
	}
}
