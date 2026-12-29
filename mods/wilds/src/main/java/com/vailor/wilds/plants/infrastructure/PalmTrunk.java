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

/** A thin trunk that leans further the higher it gets. */
public final class PalmTrunk extends TrunkPlacer {
	private static final int LONGEST_LEAN = 3;
	public static final MapCodec<PalmTrunk> CODEC =
			RecordCodecBuilder.mapCodec(fields -> trunkPlacerParts(fields).apply(fields, PalmTrunk::new));

	public PalmTrunk(int baseHeight, int heightRandA, int heightRandB) {
		super(baseHeight, heightRandA, heightRandB);
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return WildsTrees.PALM_TRUNK;
	}

	@Override
	public List<FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> logs,
			RandomSource random, int treeHeight, BlockPos origin, TreeFeature tree) {
		placeBelowTrunkBlock(level, logs, random, origin.below(), tree);
		Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		int reach = 1 + random.nextInt(LONGEST_LEAN);
		BlockPos top = origin;
		for (int y = 0; y < treeHeight; y++) {
			double height = (double) y / treeHeight;
			top = origin.above(y).relative(lean, (int) Math.round(reach * height * height));
			placeLog(level, logs, random, top, tree);
		}
		return new ArrayList<>(List.of(new FoliageAttachment(top, 0, false)));
	}
}
