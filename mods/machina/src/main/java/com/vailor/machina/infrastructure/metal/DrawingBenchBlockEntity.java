package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.HandWorkedBlockEntity;
import com.vailor.machina.infrastructure.MachineRecipe;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Pulls ingots into wire. */
public final class DrawingBenchBlockEntity extends HandWorkedBlockEntity {
	public static final int LOAD = 4;

	public DrawingBenchBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.DRAWING_BENCH_ENTITY, pos, state, LOAD);
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		return MachineRecipe.work(MachineRecipe.Kind.DRAWING, level, input);
	}

	@Override
	protected double noiseReach() {
		return 16;
	}
}
