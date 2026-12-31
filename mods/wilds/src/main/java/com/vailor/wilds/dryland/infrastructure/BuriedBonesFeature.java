package com.vailor.wilds.dryland.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.wilds.dryland.domain.Skeleton;
import com.vailor.wilds.dryland.domain.Skeleton.Beast;
import com.vailor.wilds.dryland.domain.Skeleton.Bone;
import com.vailor.wilds.dryland.domain.Skeleton.Place;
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
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Lays the skeleton of a large beast on level ground, with sand blown against one side of it and a few finds buried
 * between its ribs.
 */
public record BuriedBonesFeature(ResourceKey<LootTable> finds) implements Feature {
	public static final MapCodec<BuriedBonesFeature> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("finds").forGetter(BuriedBonesFeature::finds)
	).apply(fields, BuriedBonesFeature::new));

	private static final int ENDS = Skeleton.REACH + 1;
	private static final int SIDE = Skeleton.HALF_WIDTH + 1;
	private static final int STEEPEST = 2;
	private static final int TRIES = 16;
	private static final int FROM_THE_EDGE = 2;
	private static final int FEWEST_FINDS = 2;
	private static final int MOST_FINDS = 4;

	@Override
	public MapCodec<BuriedBonesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		return !OpenGround.isBuiltUpon(level, origin) && lay(level, random, origin, Util.getRandom(Beast.values(), random));
	}

	/** Lays that beast somewhere in this chunk, or nowhere if the ground is too uneven. */
	public boolean lay(WorldGenLevel level, RandomSource random, BlockPos origin, Beast beast) {
		for (int i = 0; i < TRIES; i++) {
			BlockPos spot = new BlockPos((origin.getX() & ~15) + FROM_THE_EDGE + random.nextInt(16 - 2 * FROM_THE_EDGE), 0,
					(origin.getZ() & ~15) + FROM_THE_EDGE + random.nextInt(16 - 2 * FROM_THE_EDGE));
			Plot plot = Plot.survey(level, spot, Direction.Plane.HORIZONTAL.getRandomDirection(random));
			if (plot != null) {
				Skeleton skeleton = Skeleton.of(beast, random::nextInt);
				plot.level();
				skeleton.bones().forEach(bone -> lay(plot, bone));
				eyes(plot, skeleton);
				drift(plot, random, beast);
				bury(plot, random);
				return true;
			}
		}
		return false;
	}

	/** The ground under the beast, measured once before anything is changed. */
	private record Plot(WorldGenLevel world, BlockPos middle, Direction ahead, int[] ground) {
		static Plot survey(WorldGenLevel world, BlockPos spot, Direction ahead) {
			int[] ground = new int[(2 * ENDS + 1) * (2 * SIDE + 1)];
			List<Integer> flat = new ArrayList<>();
			Direction right = ahead.getClockWise();
			for (int along = -ENDS; along <= ENDS; along++) {
				for (int across = -SIDE; across <= SIDE; across++) {
					BlockPos pos = spot.relative(ahead, along).relative(right, across);
					BlockPos top = OpenGround.top(world, pos.getX(), pos.getZ());
					ground[cell(along, across)] = top.getY();
					if (outwards(along, across) > 1.05) {
						continue;
					}
					flat.add(top.getY());
					BlockState state = world.getBlockState(top);
					if (!state.is(BlockTags.SAND) && !state.is(BlockTags.TERRACOTTA) || !world.getBlockState(top.above()).isAir()) {
						return null;
					}
				}
			}
			Collections.sort(flat);
			int middle = flat.get(flat.size() / 2);
			boolean even = flat.getLast() - middle <= STEEPEST && middle - flat.getFirst() <= STEEPEST;
			return even ? new Plot(world, spot.atY(middle), ahead, ground) : null;
		}

		private static int cell(int along, int across) {
			return (along + ENDS) * (2 * SIDE + 1) + across + SIDE;
		}

		/** Height 0 is the ground, as the skeleton counts it. */
		BlockPos at(int along, int across, int height) {
			return middle.relative(ahead, along).relative(ahead.getClockWise(), across).above(height);
		}

		BlockPos at(Place place) {
			return at(place.along(), place.across(), place.height());
		}

		int groundAt(int along, int across) {
			return ground[cell(along, across)];
		}

		void set(BlockPos pos, BlockState state) {
			world.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}

		/** Takes away what the ground has too much, so that no bone lies deeper than it should. */
		void level() {
			for (int along = -ENDS; along <= ENDS; along++) {
				for (int across = -SIDE; across <= SIDE; across++) {
					if (outwards(along, across) <= 1.05) {
						BlockPos floor = at(along, across, 0);
						for (int y = groundAt(along, across); y > floor.getY(); y--) {
							set(floor.atY(y), Blocks.AIR.defaultBlockState());
						}
						ground[cell(along, across)] = Math.min(groundAt(along, across), floor.getY());
					}
				}
			}
		}
	}

	/** How far out in the oval around the beast: 0 in the middle, 1 on its edge. */
	private static double outwards(int along, int across) {
		return Math.hypot((double) along / ENDS, (double) across / SIDE);
	}

	private static void lay(Plot plot, Bone bone) {
		Direction.Axis axis = switch (bone.grain()) {
			case ALONG -> plot.ahead.getAxis();
			case ACROSS -> plot.ahead.getClockWise().getAxis();
			case UPRIGHT -> Direction.Axis.Y;
		};
		BlockPos pos = plot.at(bone.place());
		plot.set(pos, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
		if (bone.place().height() <= 1) {
			for (int y = pos.getY() - 1; y > plot.groundAt(bone.place().along(), bone.place().across()); y--) {
				plot.set(pos.atY(y), Blocks.BONE_BLOCK.defaultBlockState());
			}
		}
	}

	/** Dark earth at the back of the open hollows, so that they can be told from the pale bone. */
	private static void eyes(Plot plot, Skeleton skeleton) {
		for (Place eye : skeleton.eyes()) {
			plot.set(plot.at(eye), Blocks.AIR.defaultBlockState());
			for (int inwards = -1; inwards <= 1; inwards += 2) {
				BlockPos behind = plot.at(eye.along(), eye.across() + inwards, eye.height());
				if (plot.world.getBlockState(behind).is(Blocks.BONE_BLOCK)) {
					plot.set(behind, Blocks.MUD.defaultBlockState());
				}
			}
		}
	}

	/** Sand blown against the ribs, high on the side the wind comes from and low on the other. Never over the head. */
	private static void drift(Plot plot, RandomSource random, Beast beast) {
		int neck = beast == Beast.LONG_NECK ? 3 : -1;
		int windward = random.nextBoolean() ? 1 : -1;
		BlockState sand = sandOf(plot);
		for (int along = -10; along <= neck; along++) {
			for (int across = -SIDE; across <= SIDE; across++) {
				double hill = Math.cos((along - (neck - 10) / 2.0) * Math.PI / (neck + 13));
				double slope = across * windward > 0 ? 2.6 - Math.abs(across * windward - 2.5) * 0.7 : 1.0 - Math.abs(across) * 0.25;
				int height = (int) Math.floor(hill * slope + random.nextFloat() * 0.7);
				BlockPos pos = plot.at(along, across, 0).atY(plot.groundAt(along, across));
				for (int up = 0; up < height && outwards(along, across) < 1; up++) {
					pos = pos.above();
					if (plot.world.getBlockState(pos).isAir()) {
						plot.set(pos, sand);
					}
				}
			}
		}
	}

	/** The kind of sand that lies around, or the red one where there is only terracotta. */
	private static BlockState sandOf(Plot plot) {
		for (int along = -ENDS; along <= ENDS; along += 4) {
			BlockState state = plot.world.getBlockState(plot.at(along, 0, 0).atY(plot.groundAt(along, 0)));
			if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) {
				return state;
			}
		}
		return Blocks.RED_SAND.defaultBlockState();
	}

	private void bury(Plot plot, RandomSource random) {
		List<BlockPos> spots = new ArrayList<>();
		for (int along = -7; along <= 2; along++) {
			for (int across = -2; across <= 2; across++) {
				BlockPos ground = plot.at(along, across, 0);
				ground = OpenGround.top(plot.world, ground.getX(), ground.getZ());
				// Under the spine the top is bone; there the sand between the ribs counts.
				for (int y = ground.getY(); y >= plot.middle.getY() - STEEPEST; y--) {
					BlockPos pos = ground.atY(y);
					BlockState state = plot.world.getBlockState(pos);
					if (state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA)) {
						if (plot.world.getBlockState(pos.above()).isAir()
								&& plot.world.getBlockState(pos.below()).isFaceSturdy(plot.world, pos.below(), Direction.UP)) {
							spots.add(pos);
						}
						break;
					}
				}
			}
		}
		Util.shuffle(spots, random);
		int count = Math.min(spots.size(), FEWEST_FINDS + random.nextInt(MOST_FINDS - FEWEST_FINDS + 1));
		for (BlockPos spot : spots.subList(0, count)) {
			plot.set(spot, Blocks.SUSPICIOUS_SAND.defaultBlockState());
			if (plot.world.getBlockEntity(spot) instanceof BrushableBlockEntity find) {
				find.setLootTable(finds(), random.nextLong());
			}
		}
	}
}
