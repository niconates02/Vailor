package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Goes to their own bed and lies down in it, or on the ground by the hearth if they have none. */
final class SleepErrand extends Errand {
	private final @Nullable BlockPos bed;
	/** Less than this was only a nap. */
	private static final int A_NIGHT = 4000;

	private boolean asleep;
	private int slept;

	SleepErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
		bed = subject.bed() == null ? null : Settler.pos(subject.bed().spot());
	}

	@Override
	void start() {
		// They were asleep when the world was saved.
		asleep = who.isSleeping() && who.getSleepingPos().filter(pos -> pos.equals(bed)).isPresent();
		if (who.isSleeping() && !asleep) {
			who.stopSleeping();
		}
	}

	@Override
	boolean isUnderWay() {
		return asleep;
	}

	@Override
	Status tick() {
		if (asleep) {
			return stayAsleep();
		}
		if (bed == null) {
			if (go(town.hearth(), 4, WALK) == Walk.Progress.WALKING) {
				return Status.RUNNING;
			}
			who.posture(Settler.Posture.DOZING);
			asleep = true;
			return Status.RUNNING;
		}
		return switch (go(bed, 1.9, WALK)) {
			case WALKING -> Status.RUNNING;
			case STUCK -> Status.FAILED;
			case THERE -> lieDown();
		};
	}

	private Status lieDown() {
		BlockState state = level().getBlockState(bed);
		if (!(state.getBlock() instanceof AbstractBedBlock) || state.getValue(AbstractBedBlock.OCCUPIED) || !who.startSleeping(bed)) {
			return Status.FAILED;
		}
		asleep = true;
		return Status.RUNNING;
	}

	/** The game gets them up by itself if the bed is broken or they are hit. */
	private Status stayAsleep() {
		who.getNavigation().stop();
		slept++;
		if (bed == null) {
			return Status.RUNNING;
		}
		who.setDeltaMovement(Vec3.ZERO);
		return who.isSleeping() ? Status.RUNNING : Status.DONE;
	}

	@Override
	void stop() {
		if (who.isSleeping()) {
			who.stopSleeping();
			if (slept >= A_NIGHT) {
				who.wokeAtHome(town, subject);
			}
		}
		if (who.posture() == Settler.Posture.DOZING) {
			who.posture(Settler.Posture.UPRIGHT);
		}
	}
}
