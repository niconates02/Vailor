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

/** A trunk as fat as a hut, four blocks across with the corners cut off, and a crown of short bare boughs. */
public final class BaobabTrunk extends TrunkPlacer {
	private static final int NECK = 2;
	private static final int DEEPEST_ROOT = 3;
	private static final int BOUGHS = 6;
	public static final MapCodec<BaobabTrunk> CODEC =
			RecordCodecBuilder.mapCodec(fields -> trunkPlacerParts(fields).apply(fields, BaobabTrunk::new));

	public BaobabTrunk(int baseHeight, int heightRandA, int heightRandB) {
		super(baseHeight, heightRandA, heightRandB);
	}

	@Override
	protected TrunkPlacerType<?> type() {
		return WildsTrees.BAOBAB_TRUNK;
	}

	/** The origin is the north-west of the four middle columns, where vanilla puts trees grown from four saplings. */
	@Override
	public List<FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> logs,
			RandomSource random, int treeHeight, BlockPos origin, TreeFeature tree) {
		for (int x = -1; x <= 2; x++) {
			for (int z = -1; z <= 2; z++) {
				boolean outerX = x == -1 || x == 2;
				boolean outerZ = z == -1 || z == 2;
				if (outerX && outerZ) {
					continue;
				}
				BlockPos foot = origin.offset(x, 0, z);
				int top = outerX || outerZ ? treeHeight - NECK : treeHeight;
				for (int y = 0; y < top; y++) {
					placeLog(level, logs, random, foot.above(y), tree);
				}
				// On a slope the trunk reaches down to the ground instead of hanging over it.
				int depth = 1;
				while (depth <= DEEPEST_ROOT && placeLog(level, logs, random, foot.below(depth), tree)) {
					depth++;
				}
				placeBelowTrunkBlock(level, logs, random, foot.below(depth), tree);
			}
		}
		List<FoliageAttachment> crowns = new ArrayList<>();
		double turn = random.nextDouble() * Math.PI;
		for (int i = 0; i < BOUGHS; i++) {
			double angle = turn + i * 2 * Math.PI / BOUGHS;
			int length = 3 + random.nextInt(2);
			int rise = 1 + random.nextInt(2);
			BlockPos end = bough(level, logs, random, tree, origin.above(treeHeight - 1), angle, length, rise);
			crowns.add(new FoliageAttachment(end.above(), 0, false));
		}
		crowns.add(new FoliageAttachment(origin.above(treeHeight), 0, true));
		return crowns;
	}

	private BlockPos bough(WorldGenLevel level, BiConsumer<BlockPos, BlockState> logs, RandomSource random, TreeFeature tree,
			BlockPos from, double angle, int length, int rise) {
		boolean alongX = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle));
		BlockPos pos = from;
		for (int i = 1; i <= length; i++) {
			// Half a block off the origin is the true middle of the trunk.
			pos = from.offset((int) Math.floor(1 + Math.cos(angle) * (i + 1)), i * rise / length,
					(int) Math.floor(1 + Math.sin(angle) * (i + 1)));
			placeLog(level, logs, random, pos, tree, log -> log.setValue(RotatedPillarBlock.AXIS,
					alongX ? Direction.Axis.X : Direction.Axis.Z));
		}
		return pos;
	}
}
