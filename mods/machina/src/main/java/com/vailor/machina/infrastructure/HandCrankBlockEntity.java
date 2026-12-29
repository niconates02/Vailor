package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.DriveState;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** Turns while someone keeps using it: holding the use button is enough. */
public final class HandCrankBlockEntity extends SourceBlockEntity {
	public static final int SPEED = 16;
	public static final int STRENGTH = 4;
	/** How long one push lasts. Longer than the time between two pushes of a held button. */
	public static final int PUSH_TICKS = 10;
	private static final float HUNGER_PER_PUSH = 0.02F;

	private int ticksLeft;
	private boolean clockwise;

	public HandCrankBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.HAND_CRANK_ENTITY, pos, state);
	}

	void turn(Player player) {
		ticksLeft = PUSH_TICKS;
		clockwise = !player.isShiftKeyDown();
		player.causeFoodExhaustion(HUNGER_PER_PUSH);
		Drives.changed(this);
		DriveState state = turning().motion().state();
		if (state == DriveState.STALLED || state.jammed()) {
			player.sendOverlayMessage(report());
		}
	}

	@Override
	public void rest() {
		ticksLeft = 0;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (ticksLeft > 0 && --ticksLeft == 0) {
			Drives.changed(this);
		}
	}

	@Override
	protected Optional<Drive> drive() {
		if (ticksLeft == 0) {
			return Optional.empty();
		}
		// Clockwise for someone looking at the handle, which points at them.
		int sign = getBlockState().getValue(HandCrankBlock.FACING).getAxisDirection().getStep() * (clockwise ? -1 : 1);
		return Optional.of(new Drive(SPEED * sign, STRENGTH));
	}
}
