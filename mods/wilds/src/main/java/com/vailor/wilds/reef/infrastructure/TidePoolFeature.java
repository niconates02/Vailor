package com.vailor.wilds.reef.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.wilds.reef.domain.PoolShape;
import com.vailor.wilds.reef.domain.PoolShape.Cell;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Hollows a tide pool out of level ground just above the sea. The water lies as high as the lowest ground around it,
 * so it has a rim everywhere.
 *
 * @param sandy a hollow in the sand of a beach, level with it, instead of a basin in the rocks
 */
public record TidePoolFeature(boolean sandy) implements Feature {
	public static final MapCodec<TidePoolFeature> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			Codec.BOOL.optionalFieldOf("sandy", false).forGetter(TidePoolFeature::sandy)
	).apply(fields, TidePoolFeature::new));
	/** How far the water may lie above the surface of the sea. */
	private static final int HIGHEST = 4;
	private static final int STEEPEST = 2;
	private static final int FROM_THE_SEA = 12;
	private static final int TRIES_ON_SAND = 24;

	@Override
	public MapCodec<TidePoolFeature> codec() {
		return CODEC;
	}

	/** Level sand is hard to come by, so a beach is searched for it. It gets one pool at most. */
	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!sandy) {
			return dig(level, random, origin);
		}
		for (int i = 0; i < TRIES_ON_SAND; i++) {
			BlockPos spot = new BlockPos((origin.getX() & ~15) + random.nextInt(16), origin.getY(), (origin.getZ() & ~15) + random.nextInt(16));
			if (level.getBiome(spot).equals(level.getBiome(origin)) && dig(level, random, spot)) {
				return true;
			}
		}
		return false;
	}

	private boolean dig(WorldGenLevel level, RandomSource random, BlockPos origin) {
		PoolShape pool = sandy ? PoolShape.washedOut(random::nextInt) : PoolShape.make(random::nextInt);
		int surface = waterLevel(level, origin, pool);
		if (surface == Integer.MIN_VALUE || !isNearSea(level, origin)) {
			return false;
		}
		if (sandy) {
			washOut(level, random, origin, pool, surface);
			settle(level, random, origin, pool, surface);
			return true;
		}
		for (Cell cell : pool.rim()) {
			rim(level, random, column(origin, cell, surface));
		}
		for (Cell cell : pool.water()) {
			hollow(level, random, pool, column(origin, cell, surface), cell.depth());
		}
		settle(level, random, origin, pool, surface);
		return true;
	}

	private static BlockPos column(BlockPos origin, Cell cell, int y) {
		return new BlockPos(origin.getX() + cell.x(), y, origin.getZ() + cell.z());
	}

	/** The highest block of the ground there. */
	private static int ground(WorldGenLevel level, int x, int z) {
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
	}

	/** The lowest ground of the whole plot, or nothing if it is too steep, too high, under water or not bare ground. */
	private int waterLevel(WorldGenLevel level, BlockPos origin, PoolShape pool) {
		List<Cell> cells = new ArrayList<>(pool.water());
		cells.addAll(pool.rim());
		List<Integer> tops = new ArrayList<>();
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (Cell cell : cells) {
			BlockPos top = column(origin, cell, 0);
			top = top.atY(ground(level, top.getX(), top.getZ()));
			tops.add(top.getY());
			lowest = Math.min(lowest, top.getY());
			highest = Math.max(highest, top.getY());
			if (!level.getBlockState(top.above()).isAir() || !(sandy ? isSand(level.getBlockState(top)) : isGround(level.getBlockState(top)))) {
				return Integer.MIN_VALUE;
			}
		}
		int sea = level.getSeaLevel() - 1;
		if (sandy) {
			// Level with the beach: at most a low bank on one side, where the beach itself rises.
			int lip = lowest;
			long banks = tops.stream().filter(top -> top > lip).count();
			return highest - lowest <= 1 && banks * 4 <= tops.size() && lowest >= sea && lowest <= sea + 2 ? lowest : Integer.MIN_VALUE;
		}
		return highest - lowest <= STEEPEST && lowest >= sea && lowest <= sea + HIGHEST ? lowest : Integer.MIN_VALUE;
	}

	private static boolean isGround(BlockState state) {
		return state.is(BlockTags.BASE_STONE_OVERWORLD) || isLoose(state);
	}

	private static boolean isSand(BlockState state) {
		return state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.SANDSTONE);
	}

	private static boolean isLoose(BlockState state) {
		return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.GRAVEL)
				|| state.is(Blocks.SANDSTONE);
	}

	private static boolean isNearSea(WorldGenLevel level, BlockPos origin) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int away = PoolShape.REACH; away <= FROM_THE_SEA; away += 2) {
				BlockPos pos = origin.relative(side, away).atY(level.getSeaLevel() - 1);
				if (level.getFluidState(pos).is(FluidTags.WATER)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Digs the hollow and leaves the sand around it as it is, but for some gravel and two or three stones sunk into it. */
	private static void washOut(WorldGenLevel level, RandomSource random, BlockPos origin, PoolShape pool, int surface) {
		for (Cell cell : pool.water()) {
			BlockPos top = column(origin, cell, surface);
			for (int y = ground(level, top.getX(), top.getZ()); y > surface - cell.depth(); y--) {
				set(level, top.atY(y), (y > surface ? Blocks.AIR : Blocks.WATER).defaultBlockState());
			}
			BlockPos bed = top.below(cell.depth());
			set(level, bed, sediment(level, random, bed, 4));
		}
		// Nothing but water and solid ground may touch the water, or it would run out into a cave.
		for (Cell cell : pool.water()) {
			for (int down = 0; down < cell.depth(); down++) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos wall = column(origin, cell, surface - down).relative(side);
					BlockState state = level.getBlockState(wall);
					if (!state.getFluidState().is(FluidTags.WATER) && !state.isFaceSturdy(level, wall, side.getOpposite())) {
						set(level, wall, Blocks.SANDSTONE.defaultBlockState());
					}
				}
			}
		}
		int stones = 2 + random.nextInt(2);
		for (Cell cell : Util.toShuffledList(pool.rim().stream(), random)) {
			BlockPos lip = column(origin, cell, 0);
			lip = lip.atY(ground(level, lip.getX(), lip.getZ()));
			if (stones-- > 0) {
				set(level, lip, (random.nextInt(3) == 0 ? Blocks.STONE : random.nextBoolean() ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
			} else if (random.nextInt(8) == 0) {
				set(level, lip, sediment(level, random, lip, 1));
			}
		}
	}

	/** Gravel once in so many times, or else sand. Where it would fall, sandstone. */
	private static BlockState sediment(WorldGenLevel level, RandomSource random, BlockPos pos, int gravel) {
		if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
			return Blocks.SANDSTONE.defaultBlockState();
		}
		return (random.nextInt(gravel) == 0 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
	}

	private static void rim(WorldGenLevel level, RandomSource random, BlockPos lip) {
		int top = ground(level, lip.getX(), lip.getZ());
		boolean loose = false;
		for (int y = lip.getY() - 1; y <= top; y++) {
			BlockPos pos = lip.atY(y);
			BlockState state = level.getBlockState(pos);
			if (!state.is(BlockTags.BASE_STONE_OVERWORLD)) {
				loose |= y == top;
				set(level, pos, rock(random));
			}
		}
		if (loose && top == lip.getY() && random.nextInt(4) == 0) {
			set(level, lip.above(), rock(random));
		}
	}

	private static void hollow(WorldGenLevel level, RandomSource random, PoolShape pool, BlockPos surface, int depth) {
		int top = ground(level, surface.getX(), surface.getZ());
		for (int y = top; y > surface.getY(); y--) {
			set(level, surface.atY(y), Blocks.AIR.defaultBlockState());
		}
		for (int down = 0; down < depth; down++) {
			set(level, surface.below(down), Blocks.WATER.defaultBlockState());
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos wall = surface.below(down).relative(side);
				if (down > 0 && !level.getFluidState(wall).is(FluidTags.WATER) && !level.getBlockState(wall).is(BlockTags.BASE_STONE_OVERWORLD)) {
					set(level, wall, rock(random));
				}
			}
		}
		BlockPos bed = surface.below(depth);
		boolean firm = level.getBlockState(bed.below()).isFaceSturdy(level, bed.below(), Direction.UP);
		set(level, bed, firm && random.nextInt(3) == 0 ? Blocks.SAND.defaultBlockState()
				: firm && random.nextInt(5) == 0 ? Blocks.GRAVEL.defaultBlockState() : rock(random));
	}

	/** One anemone, one starfish and one shell for certain, and then whatever else finds room. */
	private static void settle(WorldGenLevel level, RandomSource random, BlockPos origin, PoolShape pool, int surface) {
		Block anemone = Util.getRandom(ReefContent.ANEMONES, random);
		int place = 0;
		for (Cell cell : Util.toShuffledList(pool.water().stream(), random)) {
			BlockPos pos = column(origin, cell, surface - cell.depth() + 1);
			int luck = random.nextInt(100);
			if (place == 0 || place > 2 && luck < 15) {
				put(level, pos, anemone.defaultBlockState());
			} else if (place == 1 || place > 2 && luck < 27) {
				starfish(level, random, pos);
			} else if (place == 2 || luck < 35) {
				put(level, pos, Util.getRandom(ReefContent.SHELLS, random).defaultBlockState());
			} else if (luck < 60) {
				put(level, pos, Blocks.SEAGRASS.defaultBlockState());
			}
			place++;
		}
		for (Cell cell : pool.rim()) {
			BlockPos pos = column(origin, cell, 0);
			pos = pos.atY(ground(level, pos.getX(), pos.getZ()) + 1);
			if (random.nextInt(12) == 0 && level.getBlockState(pos).isAir()) {
				Block find = random.nextInt(3) == 0 ? Util.getRandom(ReefContent.STARFISH, random) : Util.getRandom(ReefContent.SHELLS, random);
				put(level, pos, find.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
			}
		}
	}

	private static void starfish(WorldGenLevel level, RandomSource random, BlockPos pos) {
		BlockState star = Util.getRandom(ReefContent.STARFISH, random).defaultBlockState();
		for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
			BlockState onWall = star.setValue(StarfishBlock.FACING, side);
			if (random.nextBoolean() && onWall.canSurvive(level, pos)) {
				put(level, pos, onWall);
				return;
			}
		}
		put(level, pos, star);
	}

	private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
		if (state.canSurvive(level, pos)) {
			set(level, pos, state);
		}
	}

	private static BlockState rock(RandomSource random) {
		int luck = random.nextInt(10);
		return (luck < 6 ? Blocks.STONE : luck < 9 ? Blocks.ANDESITE : Blocks.COBBLESTONE).defaultBlockState();
	}

	private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS);
	}
}
