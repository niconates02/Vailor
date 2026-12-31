package com.vailor.wilds.dryland.infrastructure;

import com.mojang.serialization.MapCodec;
import com.vailor.wilds.dryland.domain.SaguaroPlan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A full-grown saguaro, or now and then a young one that is still all trunk. */
public record SaguaroFeature() implements Feature {
	private static final SaguaroFeature INSTANCE = new SaguaroFeature();
	public static final MapCodec<SaguaroFeature> CODEC = MapCodec.unit(INSTANCE);

	@Override
	public MapCodec<SaguaroFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!DrylandContent.SAGUARO.defaultBlockState().canSurvive(level, origin)) {
			return false;
		}
		SaguaroPlan plan = SaguaroBlock.planFor(origin);
		if (random.nextInt(5) == 0) {
			plan = new SaguaroPlan(1 + random.nextInt(3), List.of());
		}
		// Room for its arms and a little more, so that two never grow into each other.
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-2, 1, -2), origin.offset(2, plan.height(), 2))) {
			if (!level.isEmptyBlock(pos)) {
				return false;
			}
		}
		List<SaguaroBlock.Placed> pieces = SaguaroBlock.grown(origin, plan);
		if (!pieces.stream().allMatch(piece -> level.isEmptyBlock(piece.pos()))) {
			return false;
		}
		pieces.forEach(piece -> level.setBlock(piece.pos(), piece.state(), Block.UPDATE_CLIENTS));
		return true;
	}
}
