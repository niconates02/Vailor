package com.vailor.wilds.reef.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Puts blocks that lie flat on a face, such as starfish, on floors and walls under water. */
public record ClingingFeature(HolderSet<Block> blocks, HolderSet<Block> on, int tries) implements Feature {
	private static final int SPREAD = 5;
	private static final int UP_AND_DOWN = 2;

	public static final MapCodec<ClingingFeature> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
			RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(ClingingFeature::blocks),
			RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("on").forGetter(ClingingFeature::on),
			Codec.intRange(1, 64).fieldOf("tries").forGetter(ClingingFeature::tries)
	).apply(fields, ClingingFeature::new));

	@Override
	public MapCodec<ClingingFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		boolean placed = false;
		for (int i = 0; i < tries; i++) {
			BlockPos pos = origin.offset(random.nextInt(2 * SPREAD + 1) - SPREAD,
					random.nextInt(2 * UP_AND_DOWN + 1) - UP_AND_DOWN, random.nextInt(2 * SPREAD + 1) - SPREAD);
			placed |= level.getBlockState(pos).is(Blocks.WATER) && cling(level, random, pos);
		}
		return placed;
	}

	private boolean cling(WorldGenLevel level, RandomSource random, BlockPos pos) {
		for (Direction side : Direction.allShuffled(random)) {
			if (level.getBlockState(pos.relative(side)).is(on)) {
				BlockState state = blocks.getRandomElement(random).orElseThrow().value().defaultBlockState()
						.setValue(BlockStateProperties.FACING, side.getOpposite()).setValue(BlockStateProperties.WATERLOGGED, true);
				return state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			}
		}
		return false;
	}
}
