package com.vailor.wilds.reef.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.wilds.reef.domain.WhaleSkeleton;
import com.vailor.wilds.reef.domain.WhaleSkeleton.Bone;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Lays a whale skeleton on a level stretch of the deep sea floor, with sand drifted around it, things growing on it
 * and a few finds under the sand between its ribs.
 */
public record WhaleFallFeature(ResourceKey<LootTable> finds) implements Feature {
	private static final int SIDE = WhaleSkeleton.HALF_WIDTH + 2;
	private static final int ENDS = WhaleSkeleton.SNOUT + 1;
	private static final int STEEPEST = 2;
	private static final int SHALLOWEST = 15;
	private static final int MOST_FINDS = 3;

	public static final MapCodec<WhaleFallFeature> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("finds").forGetter(WhaleFallFeature::finds)
	).apply(fields, WhaleFallFeature::new));

	@Override
	public MapCodec<WhaleFallFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		Direction ahead = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		Plot plot = Plot.survey(level, origin, ahead);
		if (plot == null) {
			return false;
		}
		scour(plot);
		drift(plot, random);
		List<BlockPos> laid = new ArrayList<>();
		for (Bone bone : WhaleSkeleton.lay(random::nextInt)) {
			lay(plot, bone, laid);
		}
		bury(plot, random);
		grow(plot, random, laid);
		eyes(plot);
		return true;
	}

	/** The ground under the whale, measured once before anything is changed. */
	private record Plot(WorldGenLevel level, BlockPos middle, Direction ahead, int[] ground) {
		static Plot survey(WorldGenLevel level, BlockPos origin, Direction ahead) {
			int[] ground = new int[(2 * ENDS + 1) * (2 * SIDE + 1)];
			List<Integer> flat = new ArrayList<>();
			int next = 0;
			Direction right = ahead.getClockWise();
			for (int along = -ENDS; along <= ENDS; along++) {
				for (int across = -SIDE; across <= SIDE; across++) {
					BlockPos pos = origin.relative(ahead, along).relative(right, across);
					int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
					ground[next++] = y;
					if (outwards(along, across) > 1.1) {
						continue;
					}
					flat.add(y);
					if (y > level.getSeaLevel() - SHALLOWEST || !isSeabed(level.getBlockState(pos.atY(y)))) {
						return null;
					}
				}
			}
			Collections.sort(flat);
			int middle = flat.get(flat.size() / 2);
			boolean even = flat.getLast() - middle <= STEEPEST && middle - flat.getFirst() <= STEEPEST;
			return even ? new Plot(level, origin.atY(middle), ahead, ground) : null;
		}

		/** Height 0 is the sea floor, as the skeleton counts it. */
		BlockPos at(int along, int across, int height) {
			return middle.relative(ahead, along).relative(ahead.getClockWise(), across).above(height);
		}

		int groundAt(int along, int across) {
			return ground[(along + ENDS) * (2 * SIDE + 1) + across + SIDE];
		}

		/** Whether the ground here is exactly where the skeleton expects it. */
		boolean isEven(int along, int across) {
			return groundAt(along, across) == middle.getY();
		}

		void set(BlockPos pos, BlockState state) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}

	/** How far out in the oval around the whale: 0 in the middle, 1 on its edge. */
	private static double outwards(int along, int across) {
		return Math.hypot((double) along / ENDS, (double) across / SIDE);
	}

	private static boolean isSeabed(BlockState state) {
		return state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(BlockTags.DIRT)
				|| state.is(BlockTags.BASE_STONE_OVERWORLD);
	}

	private static BlockState seabed(RandomSource random) {
		return (random.nextInt(5) == 0 ? Blocks.CLAY : Blocks.SAND).defaultBlockState();
	}

	/** Takes away what the ground has too much around the whale, so that no bone is buried deeper than it should be. */
	private static void scour(Plot plot) {
		for (int along = -ENDS; along <= ENDS; along++) {
			for (int across = -SIDE; across <= SIDE; across++) {
				int cell = (along + ENDS) * (2 * SIDE + 1) + across + SIDE;
				BlockPos floor = plot.at(along, across, 0);
				if (outwards(along, across) <= 1.1 && plot.level.getBlockState(floor).isFaceSturdy(plot.level, floor, Direction.UP)) {
					for (; plot.ground[cell] > floor.getY(); plot.ground[cell]--) {
						plot.set(floor.atY(plot.ground[cell]), Blocks.WATER.defaultBlockState());
					}
				}
			}
		}
	}

	/** Turns the floor around the whale to sand and clay, with a low heap here and there. */
	private static void drift(Plot plot, RandomSource random) {
		for (int along = -ENDS; along <= ENDS; along++) {
			for (int across = -SIDE; across <= SIDE; across++) {
				double out = outwards(along, across);
				BlockPos floor = plot.at(along, across, 0).atY(plot.groundAt(along, across));
				boolean firm = plot.level.getBlockState(floor.below()).isFaceSturdy(plot.level, floor.below(), Direction.UP);
				if (firm && out < 0.7 + random.nextFloat() * 0.35) {
					plot.set(floor, seabed(random));
					// Not in front, where it would hide the jaws.
					boolean besideBones = Math.abs(across) >= 2 && along < 5;
					if (besideBones && out < 0.95 && plot.isEven(along, across) && random.nextInt(8) == 0) {
						plot.set(floor.above(), Blocks.SAND.defaultBlockState());
					}
				}
			}
		}
	}

	private static void lay(Plot plot, Bone bone, List<BlockPos> laid) {
		Direction.Axis axis = switch (bone.grain()) {
			case ALONG -> plot.ahead.getAxis();
			case ACROSS -> plot.ahead.getClockWise().getAxis();
			case UPRIGHT -> Direction.Axis.Y;
		};
		BlockPos pos = plot.at(bone.along(), bone.across(), bone.height());
		place(plot, pos, axis, laid);
		if (bone.rests()) {
			for (int y = pos.getY() - 1; y > plot.groundAt(bone.along(), bone.across()); y--) {
				place(plot, pos.atY(y), Direction.Axis.Y, laid);
			}
		}
	}

	private static void place(Plot plot, BlockPos pos, Direction.Axis axis, List<BlockPos> laid) {
		if (!plot.level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) {
			plot.set(pos, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
			laid.add(pos);
		}
	}

	/** Open hollows with dark silt at the back, so that they can be told from the pale bone. */
	private static void eyes(Plot plot) {
		for (int side = -1; side <= 1; side += 2) {
			plot.set(plot.at(WhaleSkeleton.EYE_ALONG, side * WhaleSkeleton.EYE_ACROSS, WhaleSkeleton.EYE_HEIGHT), Blocks.WATER.defaultBlockState());
			plot.set(plot.at(WhaleSkeleton.EYE_ALONG, side * (WhaleSkeleton.EYE_ACROSS - 1), WhaleSkeleton.EYE_HEIGHT), Blocks.MUD.defaultBlockState());
		}
	}

	private void bury(Plot plot, RandomSource random) {
		List<BlockPos> spots = new ArrayList<>();
		for (int along = -4; along <= 3; along++) {
			for (int across = -2; across <= 2; across++) {
				BlockPos floor = plot.at(along, across, 0).atY(plot.groundAt(along, across));
				boolean bare = plot.level.getBlockState(floor.above()).is(Blocks.WATER);
				if (bare && plot.level.getBlockState(floor.below()).isFaceSturdy(plot.level, floor.below(), Direction.UP)) {
					spots.add(floor);
				}
			}
		}
		Util.shuffle(spots, random);
		int finds = Math.min(spots.size(), MOST_FINDS - random.nextInt(2));
		for (BlockPos spot : spots.subList(0, finds)) {
			plot.set(spot, Blocks.SUSPICIOUS_SAND.defaultBlockState());
			if (plot.level.getBlockEntity(spot) instanceof BrushableBlockEntity find) {
				find.setLootTable(finds(), random.nextLong());
			}
		}
	}

	private static void grow(Plot plot, RandomSource random, List<BlockPos> bones) {
		for (BlockPos bone : bones) {
			BlockPos above = bone.above();
			if (plot.level.getBlockState(above).is(Blocks.WATER)) {
				int luck = random.nextInt(24);
				if (luck < 3) {
					plot.set(above, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(3)));
				} else if (luck == 3) {
					plot.set(above, Util.getRandom(ReefContent.ANEMONES, random).defaultBlockState());
				}
			}
			Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
			BlockPos beside = bone.relative(side);
			if (random.nextInt(5) == 0 && plot.level.getBlockState(beside).is(Blocks.WATER)) {
				boolean star = random.nextInt(4) == 0;
				plot.set(beside, star
						? Util.getRandom(ReefContent.STARFISH, random).defaultBlockState().setValue(StarfishBlock.FACING, side)
						: Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(side.getOpposite()), true)
								.setValue(BlockStateProperties.WATERLOGGED, true));
			}
		}
	}
}
