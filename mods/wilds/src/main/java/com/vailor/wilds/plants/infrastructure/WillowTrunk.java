package com.vailor.wilds.plants.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;

/** A straight trunk with four short boughs near the top, which carry the hanging leaves. */
public final class WillowTrunk extends TrunkPlacer {
	static final int BOUGH_LENGTH = 2;
	public static final MapCodec<WillowTrunk> CODEC =
			RecordCodecBuilder.mapCodec(fields -> trunkPlacerParts(fields).apply(fields, WillowTrunk::new));

	public WillowTrunk(int baseHeight, int heightRandA, int heightRandB) {
		super(baseHeight, heightRandA, heightRandB);
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return WildsTrees.WILLOW_TRUNK;
	}

	@Override
	public List<FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> logs,
			RandomSource random, int treeHeight, BlockPos origin, TreeFeature tree) {
		placeBelowTrunkBlock(level, logs, random, origin.below(), tree);
		for (int y = 0; y < treeHeight; y++) {
			placeLog(level, logs, random, origin.above(y), tree);
		}
		BlockPos fork = origin.above(treeHeight - 1);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int i = 1; i <= BOUGH_LENGTH; i++) {
				placeLog(level, logs, random, fork.relative(side, i), tree,
						log -> log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
			}
		}
		return new ArrayList<>(List.of(new FoliageAttachment(fork, 0, false)));
	}
}
