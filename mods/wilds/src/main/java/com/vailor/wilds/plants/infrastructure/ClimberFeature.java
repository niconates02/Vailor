package com.vailor.wilds.plants.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Grows a climbing plant from the ground up the trunks of nearby trees. */
public record ClimberFeature(Block climber, int trunks, int height) implements Feature {
	private static final int REACH = 7;
	private static final int SHORTEST = 2;

	public static final MapCodec<ClimberFeature> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("climber").forGetter(ClimberFeature::climber),
			Codec.intRange(1, 16).fieldOf("trunks").forGetter(ClimberFeature::trunks),
			Codec.intRange(1, 16).fieldOf("height").forGetter(ClimberFeature::height)
	).apply(fields, ClimberFeature::new));

	@Override
	public MapCodec<ClimberFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int grown = 0;
		int width = 2 * REACH + 1;
		for (int cell : Util.toShuffledList(IntStream.range(0, width * width), random)) {
			int x = origin.getX() + cell % width - REACH;
			int z = origin.getZ() + cell / width - REACH;
			BlockPos foot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
				if (isTrunk(level, foot.relative(side)) && level.isEmptyBlock(foot)) {
					climb(level, foot, side, SHORTEST + random.nextInt(height));
					grown++;
					break;
				}
			}
			if (grown == trunks) {
				break;
			}
		}
		return grown > 0;
	}

	private void climb(WorldGenLevel level, BlockPos foot, Direction side, int length) {
		BlockPos.MutableBlockPos pos = foot.mutable();
		for (int i = 0; i < length && level.isEmptyBlock(pos) && isTrunk(level, pos.relative(side)); i++) {
			level.setBlock(pos, climber.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true),
					Block.UPDATE_CLIENTS);
			pos.move(Direction.UP);
		}
	}

	private static boolean isTrunk(WorldGenLevel level, BlockPos pos) {
		return level.getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS);
	}
}
