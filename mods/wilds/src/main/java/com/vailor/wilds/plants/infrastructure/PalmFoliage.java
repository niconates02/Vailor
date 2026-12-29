package com.vailor.wilds.plants.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** Eight drooping fronds around the top of the trunk. */
public final class PalmFoliage extends FoliagePlacer {
	/** Each step as distance out along the frond and height. Neighbours touch, or the outer leaves would wither. */
	private static final int[][] LONG_FROND = {{1, 0}, {2, 0}, {3, 0}, {3, -1}, {4, -1}, {4, -2}};
	public static final MapCodec<PalmFoliage> CODEC =
			RecordCodecBuilder.mapCodec(fields -> foliagePlacerParts(fields).apply(fields, PalmFoliage::new));

	public PalmFoliage(IntProvider radius, IntProvider offset) {
		super(radius, offset);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return WildsTrees.PALM_FOLIAGE;
	}

	@Override
	protected void createFoliage(WorldGenLevel level, FoliageSetter leaves, RandomSource random, TreeFeature tree,
			int treeHeight, FoliageAttachment attachment, int foliageHeight, int radius, int offset) {
		BlockPos top = attachment.pos();
		tryPlaceLeaf(level, leaves, random, tree, top.above());
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int[] step : LONG_FROND) {
				if (step[0] <= radius) {
					tryPlaceLeaf(level, leaves, random, tree, top.relative(side, step[0]).above(step[1]));
				}
			}
			Direction next = side.getClockWise();
			BlockPos corner = top.relative(side).relative(next);
			tryPlaceLeaf(level, leaves, random, tree, corner);
			tryPlaceLeaf(level, leaves, random, tree, corner.relative(side));
			tryPlaceLeaf(level, leaves, random, tree, corner.relative(side).relative(next));
			tryPlaceLeaf(level, leaves, random, tree, corner.relative(side).relative(next).below());
		}
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return 0;
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int x, int y, int z, int radius, boolean doubleTrunk) {
		return false;
	}
}
