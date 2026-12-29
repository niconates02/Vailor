package com.vailor.wilds.plants.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ThornyShrubBlock extends GroundPlantBlock {
	public ThornyShrubBlock(Ground ground, int width, int height, Properties properties) {
		super(ground, width, height, properties);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier effects, boolean precise) {
		Prickles.touch(level, entity);
	}
}
