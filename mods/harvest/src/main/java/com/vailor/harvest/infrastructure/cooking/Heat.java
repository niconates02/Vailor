package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.HarvestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Whether a station has fire under it. Every station asks this and nothing else about heat. */
public final class Heat {
	/** Anything here gives heat, unless it can be lit and is not. */
	public static final TagKey<Block> SOURCES = TagKey.create(Registries.BLOCK, HarvestMod.id("heat_sources"));
	/** Heat passes up through these, so a hopper can empty a station from below. */
	public static final TagKey<Block> CONDUCTORS = TagKey.create(Registries.BLOCK, HarvestMod.id("conducts_heat"));

	private Heat() {
	}

	public static boolean reaches(BlockGetter level, BlockPos station) {
		BlockPos below = station.below();
		BlockState state = level.getBlockState(below);
		return isHot(state) || state.is(CONDUCTORS) && isHot(level.getBlockState(below.below()));
	}

	private static boolean isHot(BlockState state) {
		return state.is(SOURCES) && state.getValueOrElse(BlockStateProperties.LIT, true);
	}
}
