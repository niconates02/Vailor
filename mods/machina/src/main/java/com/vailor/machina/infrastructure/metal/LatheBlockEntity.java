package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.ChoosingBlockEntity;
import com.vailor.machina.infrastructure.MachineRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Turns logs, planks and blocks into round things. A hand crank can just drive it. */
public final class LatheBlockEntity extends ChoosingBlockEntity {
	public static final int LOAD = 3;

	public LatheBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.LATHE_ENTITY, pos, state, LOAD, MachineRecipe.Kind.TURNING);
	}

	@Override
	protected double noiseReach() {
		return 16;
	}
}
