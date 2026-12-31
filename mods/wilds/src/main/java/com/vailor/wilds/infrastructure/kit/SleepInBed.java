package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.pets.Order;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A pet goes to its bed when it is told to stay home, and sleeps there outside its waking hours. One
 * that follows its owner only does so while the owner is at home too. It wakes up in a good mood.
 */
final class SleepInBed extends Goal {
	private static final int LOOK_EVERY = 40;
	private static final int NO_BED_FOR = 400;
	private static final int PATIENCE = 600;
	private static final double OWNER_AT_HOME = 16;
	private static final double HEIGHT_OF_BED = 0.2;
	/** Beyond the edge of the bed: swimmers follow a path on foot, but cannot be steered the last bit. */
	private static final double GLIDES_WITHIN = 0.9;
	private static final double AS_HIGH_AS = 0.6;
	/** Blocks per tick. */
	private static final double GLIDE = 0.06;
	private static final double RISES_WITHIN = 1.6;
	private static final double RISE = 0.1;
	private static final double IN_THE_MIDDLE = 0.05;
	private static final double LIES_WITHIN = 0.12;
	private static final int LOOKS_WHO_ELSE_EVERY = 40;
	private static final int A_GOOD_NIGHT = 200;
	private static final int WAKES_CHEERFUL_FOR = 2400;
	private final WildAnimal pet;
	private int ticks;
	private int slept;
	private int notBefore;
	private boolean crowded;

	SleepInBed(WildAnimal pet) {
		this.pet = pet;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private Keeping keeping() {
		return pet.keeping();
	}

	/** One that is always awake in the wild keeps the hours of its owner. */
	private boolean isSleepy() {
		DailyRhythm rhythm = pet.habits().rhythm();
		return !(rhythm.equals(DailyRhythm.ALWAYS) ? DailyRhythm.BY_DAY : rhythm).isActiveAt(pet.level().getDefaultClockTime());
	}

	private boolean isFree() {
		return pet.isTame() && !pet.isOrderedToSit() && !pet.isLeashed() && !pet.isPassenger() && !pet.isVehicle()
				&& pet.getTarget() == null && !pet.isInLove();
	}

	private boolean isOwnerAtHome(BlockPos bed) {
		if (keeping().order() == Order.STAY_HOME) {
			return bed.closerToCenterThan(pet.position(), 2.0 * Keeping.LOOKS_FOR_BED_WITHIN + OWNER_AT_HOME);
		}
		LivingEntity owner = pet.getOwner();
		return owner != null && owner.level() == pet.level() && bed.closerToCenterThan(owner.position(), OWNER_AT_HOME);
	}

	@Override
	public boolean canUse() {
		if (!isFree()) {
			return false;
		}
		if (!keeping().isSentToBed()) {
			if (pet.tickCount < notBefore || pet.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0 || !isSleepy()) {
				return false;
			}
			keeping().chooseBed();
		}
		BlockPos bed = keeping().bed();
		if (bed == null) {
			notBefore = pet.tickCount + NO_BED_FOR;
		}
		return bed != null && isOwnerAtHome(bed);
	}

	@Override
	public boolean canContinueToUse() {
		BlockPos bed = keeping().bed();
		return bed != null && isFree() && (keeping().isSentToBed() || isSleepy()) && isOwnerAtHome(bed)
				&& (pet.isResting() || ticks < PATIENCE);
	}

	@Override
	public void start() {
		ticks = 0;
		slept = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		BlockPos bed = keeping().bed();
		if (bed == null) {
			return;
		}
		if (ticks % LOOKS_WHO_ELSE_EVERY == 1) {
			crowded = pet.sharesBed() && keeping().hasBedfellows();
		}
		// Those that share a bed each keep to a corner of it.
		double aside = crowded ? 0.2 : 0;
		Vec3 middle = Vec3.atBottomCenterOf(bed).add((pet.getId() & 1) == 0 ? aside : -aside, HEIGHT_OF_BED,
				(pet.getId() & 2) == 0 ? aside : -aside);
		Vec3 place = keeping().place();
		if (place != null) {
			middle = place;
		}
		Vec3 way = middle.subtract(pet.position());
		double off = way.horizontalDistance();
		if (place != null && off <= GLIDES_WITHIN && way.y > 0 && way.y < RISES_WITHIN && pet.getNavigation() instanceof FlyingPathNavigation) {
			// A path ends below a hanging home, so wings carry it the last bit up.
			pet.getNavigation().stop();
			double far = Math.min(off, GLIDE) / Math.max(off, GLIDE);
			pet.setDeltaMovement(way.x * far, Math.min(way.y + 0.02, RISE), way.z * far);
			return;
		}
		if (off > GLIDES_WITHIN || Math.abs(way.y) > AS_HIGH_AS) {
			pet.setResting(false);
			pet.walkRightTo(middle, 1);
			return;
		}
		pet.getNavigation().stop();
		if (off > (pet.isResting() ? LIES_WITHIN : IN_THE_MIDDLE)) {
			// Legs stop where it is near enough, so the last bit is a glide. Asleep, it is only put right when it was pushed.
			double far = Math.min(off, GLIDE) / off;
			pet.setDeltaMovement(way.x * far, pet.getDeltaMovement().y, way.z * far);
			if (!pet.isResting() && ticks < PATIENCE) {
				return;
			}
		}
		keeping().arrived();
		if (isSleepy()) {
			if (!pet.isResting()) {
				lieFromCornerToCorner();
			}
			pet.setResting(true);
			slept++;
		}
	}

	/** There a long back has the most room. In a home with places of its own it looks out of the door. */
	private void lieFromCornerToCorner() {
		BlockState under = pet.level().getBlockState(pet.blockPosition());
		float yaw = under.getBlock() instanceof PetHome house ? house.facing(under) : Mth.floor(pet.getYRot() / 90) * 90 + 45;
		pet.snapTo(pet.getX(), pet.getY(), pet.getZ(), yaw, 0);
		pet.yBodyRot = pet.yHeadRot = yaw;
	}

	@Override
	public void stop() {
		if (ticks >= PATIENCE && !pet.isResting()) {
			keeping().arrived();
			notBefore = pet.tickCount + NO_BED_FOR;
		}
		pet.setResting(false);
		pet.getNavigation().stop();
		if (slept >= A_GOOD_NIGHT) {
			keeping().pleased(WAKES_CHEERFUL_FOR);
		}
	}
}
