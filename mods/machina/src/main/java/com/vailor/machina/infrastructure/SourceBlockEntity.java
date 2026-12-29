package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.Part;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A part that turns its shaft by itself while {@link #drive()} says so. */
public abstract class SourceBlockEntity extends TurningBlockEntity {
	private static final int TICKS_BETWEEN_LOOKS = 20;

	protected SourceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	protected abstract void serverTick(ServerLevel level);

	protected abstract Optional<Drive> drive();

	/** True once a second, at a different tick for each block. */
	protected boolean timeToLook(ServerLevel level) {
		return Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_LOOKS) == 0;
	}

	@Override
	public Part part() {
		Part idle = super.part();
		return drive().map(idle::driven).orElse(idle);
	}
}
