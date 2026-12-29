package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.domain.drive.Motion;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.drive.Train;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.jspecify.annotations.Nullable;

/**
 * How one block turns. Clients get it when the block comes into view and when it changes, and work
 * out every frame from that. It is never saved: the drivetrain works it out again after loading.
 */
public final class Turning {
	private static final String STATE = "turning_state";
	private final BlockEntity owner;
	private Motion motion = Motion.STILL;
	private @Nullable Train train;

	Turning(BlockEntity owner) {
		this.owner = owner;
	}

	public Motion motion() {
		return motion;
	}

	/** Turns a minute, 0 unless turning. */
	public double speed() {
		return motion.speed();
	}

	/** The train this block is in. Only the server knows it. */
	public Optional<Train> train() {
		return Optional.ofNullable(train);
	}

	/** Tells clients only if they would otherwise show something else. */
	void joined(Train train) {
		this.train = train;
		Motion next = train.motionAt(Sides.of(owner.getBlockPos()));
		if (!motion.looksLike(next)) {
			motion = next;
			tellClients();
		}
	}

	void tellClients() {
		Level level = owner.getLevel();
		if (level != null) {
			level.sendBlockUpdated(owner.getBlockPos(), owner.getBlockState(), owner.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	CompoundTag forClients() {
		CompoundTag tag = new CompoundTag();
		tag.putInt(STATE, motion.state().ordinal());
		tag.putDouble("turning_speed", motion.speed());
		tag.putDouble("turning_angle", motion.angle());
		tag.putLong("turning_since", motion.since());
		tag.putBoolean("turning_fault", motion.fault());
		return tag;
	}

	void read(ValueInput input) {
		input.getInt(STATE).ifPresent(state -> {
			DriveState[] all = DriveState.values();
			motion = new Motion(all[Math.clamp(state, 0, all.length - 1)], input.getDoubleOr("turning_speed", 0),
					input.getDoubleOr("turning_angle", 0), input.getLongOr("turning_since", 0),
					input.getBooleanOr("turning_fault", false));
		});
	}

	/** One line for a player who asks the block how it is doing. */
	public Component report() {
		if (train == null || train.state() == DriveState.STILL) {
			return Component.translatable("drive.vailor_machina.still");
		}
		Spot here = Sides.of(owner.getBlockPos());
		String load = number(train.loadAt(here));
		String strength = number(train.strengthAt(here));
		return switch (train.state()) {
			case STILL -> Component.translatable("drive.vailor_machina.still");
			case TURNING -> Component.translatable("drive.vailor_machina.turning", number(Math.abs(motion.speed())), load, strength);
			case STALLED -> Component.translatable("drive.vailor_machina.stalled", load, strength);
			case FIGHTING -> Component.translatable("drive.vailor_machina.fighting", places());
			case LOCKED -> Component.translatable("drive.vailor_machina.locked", places());
			case TOO_FAST -> Component.translatable("drive.vailor_machina.too_fast", places());
		};
	}

	/** The first two trouble spots, which is enough to walk to. */
	private String places() {
		return String.join(" / ", train.faults().stream().limit(2).map(s -> s.x() + " " + s.y() + " " + s.z()).toList());
	}

	static String number(double value) {
		return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
	}
}
