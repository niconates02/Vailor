package com.vailor.wilds.dryland.infrastructure;

import com.mojang.serialization.MapCodec;
import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.domain.OasisShape;
import com.vailor.wilds.dryland.domain.OasisShape.Growth;
import com.vailor.wilds.dryland.domain.OasisShape.Shore;
import com.vailor.wilds.dryland.domain.OasisShape.Water;
import com.vailor.wilds.plants.infrastructure.WildsPlants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * An oasis: a pool sunk into level sand, green around it, palms and reeds. The water lies as high as the lowest ground
 * beside it and touches nothing but itself and solid ground, so it never runs.
 */
public record OasisFeature() implements Feature {
	private static final OasisFeature INSTANCE = new OasisFeature();
	public static final MapCodec<OasisFeature> CODEC = MapCodec.unit(INSTANCE);
	private static final ResourceKey<Feature> PALM =
			ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, "palm"));
	/** Level sand is searched for within the chunk, away from its edges: palm leaves may not reach too far. */
	private static final int TRIES = 24;
	private static final int FROM_THE_EDGE = 5;

	@Override
	public MapCodec<OasisFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (OpenGround.isBuiltUpon(level, origin) || isByOtherWater(level, origin)) {
			return false;
		}
		OasisShape shape = OasisShape.make(random::nextInt);
		for (int i = 0; i < TRIES; i++) {
			int x = (origin.getX() & ~15) + FROM_THE_EDGE + random.nextInt(16 - 2 * FROM_THE_EDGE);
			int z = (origin.getZ() & ~15) + FROM_THE_EDGE + random.nextInt(16 - 2 * FROM_THE_EDGE);
			Integer surface = waterLevel(level, x, z, shape);
			if (surface != null) {
				new Garden(level, generator, random, new BlockPos(x, surface, z), shape).make();
				return true;
			}
		}
		return false;
	}

	/** Beside a river or the sea nobody would call it an oasis. */
	private static boolean isByOtherWater(WorldGenLevel level, BlockPos origin) {
		int west = origin.getX() & ~15;
		int north = origin.getZ() & ~15;
		for (int dx = -16; dx < 32; dx += 3) {
			for (int dz = -16; dz < 32; dz += 3) {
				if (level.getFluidState(OpenGround.top(level, west + dx, north + dz).above()).is(FluidTags.WATER)) {
					return true;
				}
			}
		}
		return false;
	}

	/** The lowest ground beside the pool, or nothing where the sand is not level enough. */
	private static Integer waterLevel(WorldGenLevel level, int x, int z, OasisShape shape) {
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		List<BlockPos> tops = new ArrayList<>();
		shape.water().forEach(cell -> tops.add(OpenGround.top(level, x + cell.x(), z + cell.z())));
		shape.shore().stream().filter(cell -> cell.away() < 2.5).forEach(cell -> tops.add(OpenGround.top(level, x + cell.x(), z + cell.z())));
		for (BlockPos top : tops) {
			if (!level.getBlockState(top).is(BlockTags.SAND) || !level.getBlockState(top.above()).isAir()) {
				return null;
			}
			lowest = Math.min(lowest, top.getY());
			highest = Math.max(highest, top.getY());
		}
		return highest - lowest <= 1 ? lowest : null;
	}

	private record Garden(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos middle, OasisShape shape) {
		void make() {
			for (Water cell : shape.water()) {
				dig(cell);
			}
			for (Water cell : shape.water()) {
				wall(cell);
			}
			for (Shore cell : shape.shore()) {
				flatten(cell);
			}
			for (Shore cell : shape.shore()) {
				if (cell.growth() != Growth.SAND) {
					soil(cell);
				}
			}
			palms();
			shape.water().forEach(this::inWater);
			shape.shore().stream().filter(cell -> cell.growth() != Growth.SAND).forEach(this::onShore);
		}

		private void set(BlockPos pos, BlockState state) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}

		private void dig(Water cell) {
			BlockPos surface = middle.offset(cell.x(), 0, cell.z());
			for (int y = OpenGround.top(level, surface.getX(), surface.getZ()).getY(); y > surface.getY(); y--) {
				set(surface.atY(y), Blocks.AIR.defaultBlockState());
			}
			for (int down = 0; down < cell.depth(); down++) {
				set(surface.below(down), Blocks.WATER.defaultBlockState());
			}
			BlockPos bed = surface.below(cell.depth());
			boolean firm = level.getBlockState(bed.below()).isFaceSturdy(level, bed.below(), Direction.UP);
			int luck = random.nextInt(8);
			set(bed, (luck < 3 ? Blocks.CLAY : luck < 5 ? Blocks.MUD : firm ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState());
		}

		/** Closes any hole beside or under the water, and holds up sand that a cave would let fall. */
		private void wall(Water cell) {
			for (int down = 0; down < cell.depth(); down++) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos pos = middle.offset(cell.x(), -down, cell.z()).relative(side);
					BlockState state = level.getBlockState(pos);
					BlockPos below = pos.below();
					boolean loose = state.is(BlockTags.SAND) && !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
							&& !level.getFluidState(below).is(FluidTags.WATER);
					if (!state.getFluidState().is(FluidTags.WATER) && (loose || !state.isFaceSturdy(level, pos, side.getOpposite()))) {
						set(pos, Blocks.SANDSTONE.defaultBlockState());
					}
				}
			}
		}

		private BlockPos ground(Shore cell) {
			return OpenGround.top(level, middle.getX() + cell.x(), middle.getZ() + cell.z());
		}

		/** The bank lies level with the water; where the sand rises, it does so a few steps away. */
		private void flatten(Shore cell) {
			BlockPos ground = ground(cell);
			if (cell.away() < 2.5 && ground.getY() == middle.getY() + 1) {
				set(ground, Blocks.AIR.defaultBlockState());
			}
		}

		/** Moss and mud lie in patches by the water, and grass around them. */
		private void soil(Shore cell) {
			BlockPos ground = ground(cell);
			if (!level.getBlockState(ground).is(BlockTags.SAND) || !level.getBlockState(ground.above()).isAir()) {
				return;
			}
			if (!cell.isGreen()) {
				if (random.nextInt(5) < 3) {
					set(ground, Blocks.COARSE_DIRT.defaultBlockState());
				}
				return;
			}
			double patch = Math.sin((middle.getX() + cell.x()) * 0.9 + 1.3) + Math.sin((middle.getZ() + cell.z()) * 0.8);
			Block soil = cell.isBank() && patch < -1.4 ? Blocks.MUD
					: cell.away() < 2.6 && patch > 0.5 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
			set(ground, soil.defaultBlockState());
			if (level.getBlockState(ground.below()).is(BlockTags.SAND)) {
				set(ground.below(), Blocks.DIRT.defaultBlockState());
			}
		}

		private void palms() {
			Feature palm = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(PALM);
			// One leans over the water, the others stand back and leave the pool in sight.
			List<BlockPos> stand = new ArrayList<>();
			plant(palm, stand, 1, 0);
			plant(palm, stand, 4 + random.nextInt(2), 2.6);
		}

		private void plant(Feature palm, List<BlockPos> stand, int wanted, double least) {
			for (Shore cell : Util.toShuffledList(shape.shore().stream(), random)) {
				BlockPos spot = ground(cell).above();
				boolean near = stand.stream().anyMatch(other -> other.distSqr(spot) < 14);
				if (stand.size() < wanted && cell.isGreen() && cell.away() >= least && !near && level.isEmptyBlock(spot) && palm.place(level, generator, random, spot)) {
					stand.add(spot);
				}
			}
		}

		private void inWater(Water cell) {
			BlockPos surface = middle.offset(cell.x(), 0, cell.z());
			BlockState reed = WildsPlants.CATTAIL.defaultBlockState();
			int luck = random.nextInt(10);
			if (cell.depth() == 1 && luck < 4 && level.isEmptyBlock(surface.above()) && reed.canSurvive(level, surface)) {
				DoublePlantBlock.placeAt(level, reed, surface, Block.UPDATE_CLIENTS);
			} else if (cell.depth() > 1 && luck == 0 && level.isEmptyBlock(surface.above())) {
				set(surface.above(), Blocks.LILY_PAD.defaultBlockState());
			} else if (cell.depth() > 1 && luck < 4) {
				set(surface.below(cell.depth() - 1), Blocks.SEAGRASS.defaultBlockState());
			}
		}

		private void onShore(Shore cell) {
			BlockPos spot = ground(cell).above();
			if (!level.isEmptyBlock(spot)) {
				return;
			}
			int luck = random.nextInt(100);
			if (!cell.isGreen()) {
				Block tuft = level.getBlockState(spot.below()).is(BlockTags.SAND) ? Blocks.SHORT_DRY_GRASS : Blocks.SHORT_GRASS;
				if (luck < 30 && tuft.defaultBlockState().canSurvive(level, spot)) {
					set(spot, tuft.defaultBlockState());
				}
				return;
			}
			BlockState reed = WildsPlants.CATTAIL.defaultBlockState();
			if (cell.isBank() && luck < 12 && level.isEmptyBlock(spot.above()) && reed.canSurvive(level, spot)) {
				DoublePlantBlock.placeAt(level, reed, spot, Block.UPDATE_CLIENTS);
				return;
			}
			Block plant = luck < 48 ? Blocks.SHORT_GRASS : luck < 54 ? WildsPlants.DESERT_MARIGOLD : luck < 57 ? WildsPlants.ALOE
					: luck < 60 ? Blocks.FIREFLY_BUSH : luck < 66 ? Blocks.BUSH : null;
			if (plant != null && plant.defaultBlockState().canSurvive(level, spot)) {
				set(spot, plant.defaultBlockState());
			}
		}
	}
}
