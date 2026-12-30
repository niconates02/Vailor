package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.HandWorkedBlockEntity;
import com.vailor.machina.infrastructure.MachineRecipe;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Rolls ingots into plates, three times as fast as the hammer beats them, but only with an engine or a wheel behind it. */
public final class RollingMillBlockEntity extends HandWorkedBlockEntity {
	public static final int LOAD = 8;

	public RollingMillBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.ROLLING_MILL_ENTITY, pos, state, LOAD);
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		return MachineRecipe.work(MachineRecipe.Kind.ROLLING, level, input);
	}

	@Override
	protected double noiseReach() {
		return 24;
	}
}
