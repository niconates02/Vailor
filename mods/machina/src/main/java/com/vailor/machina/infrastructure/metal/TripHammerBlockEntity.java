package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.HandWorkedBlockEntity;
import com.vailor.machina.infrastructure.MachineRecipe;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Beats ingots into plates, and the slag out of raw metal without any fire. A hand crank can just drive it. */
public final class TripHammerBlockEntity extends HandWorkedBlockEntity {
	public static final int LOAD = 4;

	public TripHammerBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.TRIP_HAMMER_ENTITY, pos, state, LOAD);
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		return MachineRecipe.work(MachineRecipe.Kind.HAMMERING, level, input);
	}

	@Override
	protected double noiseReach() {
		return 32;
	}
}
