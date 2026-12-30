package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.ChoosingBlockEntity;
import com.vailor.machina.infrastructure.MachineRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Stamps plates into gears and other flat things. It wants an engine or a wheel behind it. */
public final class StampingPressBlockEntity extends ChoosingBlockEntity {
	public static final int LOAD = 8;

	public StampingPressBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.STAMPING_PRESS_ENTITY, pos, state, LOAD, MachineRecipe.Kind.STAMPING);
	}

	@Override
	protected double noiseReach() {
		return 32;
	}
}
