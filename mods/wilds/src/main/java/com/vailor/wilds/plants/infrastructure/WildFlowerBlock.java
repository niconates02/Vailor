package com.vailor.wilds.plants.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class WildFlowerBlock extends FlowerBlock {
	private final Ground ground;

	public WildFlowerBlock(Ground ground, Holder<MobEffect> stewEffect, float seconds, Properties properties) {
		super(stewEffect, seconds, properties);
		this.ground = ground;
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return ground.holds(state);
	}
}
