package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.WaterPush;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turned by the water in the eight blocks around it: under it, over it or falling past it. */
public final class WaterWheelBlockEntity extends SourceBlockEntity {
	public static final int SPEED = 12;
	public static final int STRENGTH = 6;

	private int direction;
	private @Nullable BlockPos obstacle;

	public WaterWheelBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.WATER_WHEEL_ENTITY, pos, state);
	}

	@Override
	protected void serverTick(ServerLevel level) {
		if (timeToLook(level)) {
			look(level);
		}
	}

	private void look(ServerLevel level) {
		Direction.Axis axis = getBlockState().getValue(WaterWheelBlock.AXIS);
		WaterPush push = new WaterPush(Sides.of(axis));
		obstacle = null;
		for (int across = -1; across <= 1; across++) {
			for (int up = -1; up <= 1; up++) {
				if (across == 0 && up == 0) {
					continue;
				}
				int x = axis == Direction.Axis.X ? 0 : across;
				int z = axis == Direction.Axis.X ? across : 0;
				BlockPos rim = getBlockPos().offset(x, up, z);
				if (!level.isLoaded(rim)) {
					return;
				}
				if (!level.getBlockState(rim).getCollisionShape(level, rim).isEmpty()) {
					obstacle = rim;
				}
				FluidState water = level.getFluidState(rim);
				if (water.is(FluidTags.WATER)) {
					// The game's own flow of falling water is only partly downwards.
					Vec3 flow = water.isFalling() ? new Vec3(0, -1, 0) : water.getFlow(level, rim);
					push.add(x, up, z, flow.x, flow.y, flow.z);
				}
			}
		}
		int now = obstacle == null ? push.direction() : 0;
		if (now != direction) {
			direction = now;
			setChanged();
			Drives.changed(this);
		}
	}

	@Override
	protected Optional<Drive> drive() {
		return direction == 0 ? Optional.empty() : Optional.of(new Drive(SPEED * direction, STRENGTH));
	}

	@Override
	public Component report() {
		if (obstacle != null) {
			return Component.translatable("drive.vailor_machina.blocked", obstacle.toShortString());
		}
		return direction == 0 && turning().speed() == 0 ? Component.translatable("drive.vailor_machina.no_water") : super.report();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("direction", direction);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		direction = Integer.signum(input.getIntOr("direction", 0));
	}
}
