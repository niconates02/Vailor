package com.vailor.wilds.plants.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;

/** A round crown whose rim hangs down in curtains, almost to the ground. */
public final class WillowFoliage extends FoliagePlacer {
	/** Leaves further than this from a log would wither. */
	private static final int FARTHEST_FROM_WOOD = 6;
	private static final int HEADROOM = 1;
	/** The gaps let the trunk show through. */
	private static final float CURTAIN_CHANCE = 0.65F;
	public static final MapCodec<WillowFoliage> CODEC =
			RecordCodecBuilder.mapCodec(fields -> foliagePlacerParts(fields).apply(fields, WillowFoliage::new));

	public WillowFoliage(IntProvider radius, IntProvider offset) {
		super(radius, offset);
	}

	@Override
	protected FoliagePlacerType<?> type() {
		return WildsTrees.WILLOW_FOLIAGE;
	}

	@Override
	protected void createFoliage(WorldGenLevel level, FoliageSetter leaves, RandomSource random, TreeFeature tree,
			int treeHeight, FoliageAttachment attachment, int foliageHeight, int radius, int offset) {
		BlockPos fork = attachment.pos();
		placeLeavesRow(level, leaves, random, tree, fork, radius - 2, 2, false);
		placeLeavesRow(level, leaves, random, tree, fork, radius - 1, 1, false);
		placeLeavesRow(level, leaves, random, tree, fork, radius, 0, false);
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				boolean rim = Math.max(Math.abs(x), Math.abs(z)) == radius || Math.abs(x) + Math.abs(z) == 2 * radius - 2;
				if (rim && random.nextFloat() < CURTAIN_CHANCE && !shouldSkipLocation(random, Math.abs(x), 0, Math.abs(z), radius, false)) {
					int longest = Math.min(FARTHEST_FROM_WOOD - stepsFromBough(x, z), treeHeight - 1 - HEADROOM);
					int length = 1 + random.nextInt(Math.max(1, longest));
					for (int y = 1; y <= length; y++) {
						tryPlaceLeaf(level, leaves, random, tree, fork.offset(x, -y, z));
					}
				}
			}
		}
	}

	private static int stepsFromBough(int x, int z) {
		int along = Math.max(Math.abs(x), Math.abs(z));
		int across = Math.min(Math.abs(x), Math.abs(z));
		return across + Math.max(0, along - WillowTrunk.BOUGH_LENGTH);
	}

	@Override
	public int foliageHeight(RandomSource random, int treeHeight, TreeFeature tree) {
		return 0;
	}

	@Override
	protected boolean shouldSkipLocation(RandomSource random, int x, int y, int z, int radius, boolean doubleTrunk) {
		return x == radius && z == radius && radius > 0;
	}
}
