package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.drylife.Clash;
import com.vailor.wilds.domain.drylife.Clash.Phase;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two rams of one herd rear, run at each other and knock heads. Nobody is hurt. */
final class ClashGoal extends Goal {
	private static final int EVERY = 1200;
	private static final double NOTICES_WITHIN = 14;
	private static final double IN_PLACE = 0.5;
	private static final int TRIES_FOR = 240;
	private static final int PEACE_FOR = 6000;
	private static final double FASTEST = 0.3;
	private final Bighorn ram;
	/** Shared by the two once both stand in place. */
	private @Nullable Bout bout;
	private int tried;
	private boolean running;

	private record Bout(Clash clash, long began) {
	}

	ClashGoal(Bighorn ram) {
		this.ram = ram;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (ram.rival != null) {
			if (ram.rival.rival == ram && ram.isUpForClash() && ram.rival.isUpForClash()) {
				return true;
			}
			ram.rival = null;
			return false;
		}
		if (ram.getRandom().nextInt(reducedTickDelay(EVERY)) != 0 || !ram.isUpForClash()) {
			return false;
		}
		Bighorn other = ram.level().getEntitiesOfClass(Bighorn.class, ram.getBoundingBox().inflate(NOTICES_WITHIN, 3, NOTICES_WITHIN),
						one -> one != ram && one.rival == null && one.isUpForClash() && one.bond().herdId().equals(ram.bond().herdId()) && ram.hasLineOfSight(one))
				.stream().min(Comparator.comparingDouble(ram::distanceToSqr)).orElse(null);
		if (other == null) {
			return false;
		}
		ram.rival = other;
		other.rival = ram;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return tried < TRIES_FOR && ram.rival != null && ram.rival.rival == ram && ram.isUpForClash() && ram.rival.isUpForClash()
				&& (bout == null || phase() != Phase.OVER);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		tried = 0;
		running = true;
		bout = null;
		ram.setResting(false);
	}

	private int time() {
		return bout == null ? -1 : (int) (ram.level().getGameTime() - bout.began);
	}

	private Phase phase() {
		return bout == null ? Phase.OVER : bout.clash.phaseAt(time());
	}

	/** One of the two keeps time. */
	private boolean leads() {
		return ram.rival != null && ram.getId() < ram.rival.getId();
	}

	@Override
	public void tick() {
		Bighorn rival = ram.rival;
		if (rival == null) {
			return;
		}
		ram.getLookControl().setLookAt(rival, 30, 30);
		if (bout == null) {
			takePlace(rival);
			return;
		}
		Phase phase = phase();
		if (phase == Phase.OVER) {
			return;
		}
		face(rival);
		// It comes down out of its rearing as it charges.
		if (phase == Phase.REARS) {
			Gestures.set(ram, Gestures.HIGH, true);
		} else {
			Gestures.set(ram, Gestures.HIGH, false);
			Gestures.set(ram, Gestures.THREAT, phase != Phase.BACKS_OFF);
		}
		moveTo(rival, bout.clash.gapAt(time()));
		if (leads() && bout.clash.knocksAt(time())) {
			knock(rival);
		}
	}

	private void takePlace(Bighorn rival) {
		tried++;
		double gap = gapTo(rival);
		if (gap > Clash.APART + IN_PLACE) {
			if (tried % 10 == 1) {
				ram.getNavigation().moveTo(rival, 0.9);
			}
			return;
		}
		ram.getNavigation().stop();
		face(rival);
		moveTo(rival, Clash.APART);
		if (leads() && rival.clash().running && Math.abs(gap - Clash.APART) < IN_PLACE && Math.abs(rival.getY() - ram.getY()) < 0.6 && ram.onGround() && rival.onGround()) {
			Bout shared = new Bout(new Clash(2 + ram.getRandom().nextInt(2)), ram.level().getGameTime());
			bout = shared;
			rival.clash().bout = shared;
		}
	}

	private double gapTo(Bighorn rival) {
		return rival.position().subtract(ram.position()).horizontalDistance();
	}

	private void face(Bighorn rival) {
		Vec3 to = rival.position().subtract(ram.position());
		ram.setYRot(Mth.rotLerp(0.4F, ram.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90));
		ram.yBodyRot = ram.getYRot();
	}

	/** Each takes half of what is too much or too little between them. Nobody backs over an edge. */
	private void moveTo(Bighorn rival, double gap) {
		Vec3 to = rival.position().subtract(ram.position()).multiply(1, 0, 1);
		double now = to.length();
		if (now < 1e-3 || !ram.onGround()) {
			return;
		}
		double step = Math.clamp((now - gap) / 2, -FASTEST, FASTEST);
		Vec3 ahead = to.scale(1 / now);
		if (step < 0 && !hasFooting(ram.position().subtract(ahead))) {
			step = 0;
		}
		ram.setDeltaMovement(ahead.x * step, ram.getDeltaMovement().y, ahead.z * step);
	}

	private boolean hasFooting(Vec3 spot) {
		BlockPos ground = BlockPos.containing(spot.x, spot.y - 0.5, spot.z);
		return !ram.level().getBlockState(ground).getCollisionShape(ram.level(), ground).isEmpty()
				|| !ram.level().getBlockState(ground.below()).getCollisionShape(ram.level(), ground.below()).isEmpty();
	}

	private void knock(Bighorn rival) {
		Vec3 middle = ram.position().lerp(rival.position(), 0.5);
		ram.playSound(Bighorn.CLASH, 1.6F, 0.92F + ram.getRandom().nextFloat() * 0.16F);
		((ServerLevel) ram.level()).sendParticles(ParticleTypes.CRIT, middle.x, ram.getEyeY() - 0.2, middle.z, 8, 0.15, 0.15, 0.15, 0.15);
	}

	@Override
	public void stop() {
		running = false;
		Gestures.set(ram, Gestures.THREAT, false);
		Gestures.set(ram, Gestures.HIGH, false);
		ram.getNavigation().stop();
		ram.clashesAgainAt = ram.level().getGameTime() + PEACE_FOR;
		if (ram.rival != null && ram.rival.rival == ram) {
			ram.rival.clashesAgainAt = ram.clashesAgainAt;
			ram.rival.rival = null;
		}
		ram.rival = null;
		bout = null;
	}
}
