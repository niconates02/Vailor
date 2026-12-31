package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Threat;
import com.vailor.wilds.domain.drylife.Leap;
import com.vailor.wilds.domain.drylife.Upland;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Up onto a ledge too high to step on: in flight, on the way to its bed, after the herd, and now and then for no reason. */
final class LeapUpGoal extends Goal {
	private static final int REACH = 4;
	private static final double NEAREST = 1.4;
	/** Above this, no path leads up. */
	private static final double STEP = 1.1;
	private static final int FOR_NO_REASON = 500;
	private static final int WHILE_LOOKING = 30;
	private static final int IN_FLIGHT = 8;
	private static final int AGAIN_AFTER = 20;
	private static final int LONGEST = 40;
	private final Bighorn animal;
	private @Nullable Vec3 ledge;
	private int ticks;
	private int again;

	LeapUpGoal(Bighorn animal) {
		this.animal = animal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFleeing() {
		return animal.bond().mood() == HerdMood.FLEEING && !animal.isTame();
	}

	/** The others are up there. */
	private boolean isLeftBelow() {
		Herd herd = animal.bond().herd();
		return herd != null && herd.size() > 1 && herd.centre().map(centre -> centre.y() - animal.getY() > STEP).orElse(false);
	}

	@Override
	public boolean canUse() {
		if (!animal.onGround() || animal.isInWater() || animal.isLeashed() || animal.isResting() || animal.rival() != null || animal.tickCount < again) {
			return false;
		}
		boolean wants = isFleeing() ? animal.getRandom().nextInt(reducedTickDelay(IN_FLIGHT)) == 0
				: animal.getRandom().nextInt(reducedTickDelay(WHILE_LOOKING)) == 0
						&& (animal.isLookingForBed() || isLeftBelow() || animal.getRandom().nextInt(FOR_NO_REASON / WHILE_LOOKING) == 0);
		ledge = wants ? find() : null;
		return ledge != null;
	}

	private @Nullable Vec3 find() {
		BlockPos from = animal.blockPosition();
		List<Vec3> ledges = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, 1, -REACH), from.offset(REACH, 2, REACH))) {
			double rise = pos.getY() - animal.getY();
			Vec3 spot = Vec3.atBottomCenterOf(pos);
			double far = spot.subtract(animal.position()).horizontalDistance();
			if (rise > STEP && rise <= Leap.HIGHEST && far >= NEAREST && far <= REACH + 0.5 && Bighorn.isGoodGround(animal.level(), pos.below())) {
				ledges.add(spot);
			}
		}
		Threat threat = isFleeing() ? animal.bond().threat() : null;
		Comparator<Vec3> best = Comparator.comparingDouble(animal::distanceToSqr);
		if (threat != null) {
			Vec3 danger = new Vec3(threat.at().x(), threat.at().y(), threat.at().z());
			double now = animal.position().distanceTo(danger);
			ledges.removeIf(spot -> Upland.worth(spot.y - animal.getY(), now, spot.distanceTo(danger)) < 0);
			best = Comparator.comparingDouble(spot -> -Upland.worth(spot.y - animal.getY(), now, spot.distanceTo(danger)));
		}
		return ledges.stream().sorted(best).limit(6).filter(this::isWayClear).findFirst().orElse(null);
	}

	/** Room to rise where it stands, over the edge, and where it lands. */
	private boolean isWayClear(Vec3 spot) {
		AABB box = animal.getBoundingBox();
		Vec3 way = spot.subtract(animal.position());
		double over = way.y + 0.5;
		return animal.level().noCollision(animal, box.expandTowards(0, over, 0))
				&& animal.level().noCollision(animal, box.move(way.x / 2, over, way.z / 2))
				&& animal.level().noCollision(animal, box.move(way.x, way.y + 0.05, way.z));
	}

	@Override
	public boolean canContinueToUse() {
		return ledge != null && ticks < LONGEST && (ticks < 3 || !animal.onGround()) && !animal.isInWater();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		again = animal.tickCount + AGAIN_AFTER;
		animal.getNavigation().stop();
		if (ledge == null) {
			return;
		}
		Vec3 way = ledge.subtract(animal.position());
		double far = way.horizontalDistance();
		Leap leap = Leap.over(far, way.y);
		animal.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
		animal.yBodyRot = animal.getYRot();
		animal.setDeltaMovement(way.x / far * leap.ahead(), leap.up(), way.z / far * leap.ahead());
		animal.needsSync = true;
		animal.playSound(SoundEvents.GOAT_LONG_JUMP, 0.6F, animal.getVoicePitch() * 0.9F);
	}

	/** Once above the edge it helps itself over, should the wall have held it up. */
	@Override
	public void tick() {
		ticks++;
		if (ledge == null) {
			return;
		}
		Vec3 left = ledge.subtract(animal.position());
		double far = left.horizontalDistance();
		animal.getLookControl().setLookAt(ledge.x, ledge.y + 1, ledge.z);
		if (left.y < 0.05 && far > 0.3 && animal.getDeltaMovement().horizontalDistance() < 0.12) {
			animal.addDeltaMovement(new Vec3(left.x / far * 0.08, 0, left.z / far * 0.08));
		}
	}

	@Override
	public void stop() {
		ledge = null;
	}
}
