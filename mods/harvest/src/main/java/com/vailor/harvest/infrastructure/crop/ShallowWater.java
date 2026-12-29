package com.vailor.harvest.infrastructure.crop;

import com.vailor.harvest.HarvestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;

/** Where rice stands: still water one block deep over earth. */
final class ShallowWater {
	static final TagKey<Block> PADDY_SOIL = TagKey.create(Registries.BLOCK, HarvestMod.id("supports_rice"));

	private ShallowWater() {
	}

	static boolean at(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).isSourceOfType(Fluids.WATER)
				&& level.getFluidState(pos.above()).isEmpty()
				&& level.getBlockState(pos.below()).is(PADDY_SOIL);
	}
}
