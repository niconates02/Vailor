package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.drive.Side;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Grinds grain into flour. Its shaft comes down from above. */
public final class MillstoneBlockEntity extends HandWorkedBlockEntity {
	public static final int LOAD = 4;

	public MillstoneBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.MILLSTONE_ENTITY, pos, state, LOAD);
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		return MachineRecipe.work(MachineRecipe.Kind.MILLING, level, input);
	}

	@Override
	protected Part shaft() {
		return Part.end(Side.UP);
	}

	@Override
	protected void finished(ServerLevel level) {
		Milestones.FIRST_FLOUR.reach(level, getBlockPos());
	}

	@Override
	protected double noiseReach() {
		return 16;
	}
}
