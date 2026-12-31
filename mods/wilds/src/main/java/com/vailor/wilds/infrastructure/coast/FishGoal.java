package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.FairGame;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Over the fish, down on it, up with it, and back to the beach to swallow. A fish that it scoops up is gone whole. */
final class FishGoal extends Goal {
	private enum Step { ABOVE, FALL, RISE, HOME, SIT, SWALLOW }

	/** Fish that swim deeper are safe. */
	private static final double DEEPEST = 4;
	private static final double FALLS_FROM = 6.5;
	private static final double FALLS = 0.75;
	private static final double UNDER_WATER = 0.55;
	private static final int PATIENCE = 220;
	private static final int FALLS_FOR = 40;
	private static final int STAYS_UNDER_FOR = 12;
	private static final int SITS_FOR = 100;
	private static final int SWALLOWS_FOR = 24;
	private final Pelican bird;
	private final Landing landing;
	private Step step = Step.ABOVE;
	private @Nullable BlockPos beach;
	private int ticks;
	private int under;
	private boolean over;

	FishGoal(Pelican bird) {
		this.bird = bird;
		this.landing = new Landing(bird);
		// Not the flag for jumping: with that, the goal that keeps animals afloat would pull it out of its dive.
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private static boolean isInReach(@Nullable LivingEntity fish) {
		return fish != null && fish.isAlive() && fish.isInWater() && !FairGame.isKept(fish) && Shore.surface(fish) - fish.getY() < DEEPEST;
	}

	@Override
	public boolean canUse() {
		LivingEntity fish = bird.getTarget();
		if (fish == null || bird.isBaby() || bird.isLeashed() || bird.isPassenger() || bird.isInLove()) {
			return false;
		}
		if (!isInReach(fish) || !bird.level().canSeeSky(BlockPos.containing(fish.getX(), Shore.surface(fish) + 1, fish.getZ()))) {
			// Too deep, or under a roof or ice.
			bird.giveUp();
			return false;
		}
		return true;
	}

	@Override
	public void start() {
		over = false;
		beach = bird.stands() ? bird.blockPosition().below() : null;
		bird.setResting(false);
		go(Step.ABOVE);
	}

	private void go(Step next) {
		step = next;
		ticks = 0;
		under = 0;
		bird.getNavigation().stop();
		bird.setDiving(next == Step.FALL);
		bird.setNoGravity(false);
		Gestures.set(bird, Gestures.HIGH, next == Step.SWALLOW);
	}

	@Override
	public boolean canContinueToUse() {
		return !over && !bird.isLeashed() && bird.hurtTime == 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (over) {
			return;
		}
		if (++ticks > PATIENCE) {
			over = true;
			return;
		}
		switch (step) {
			case ABOVE -> above(bird.getTarget());
			case FALL -> fall((ServerLevel) bird.level(), bird.getTarget());
			case RISE -> {
				bird.setDeltaMovement(bird.getDeltaMovement().multiply(0.7, 0, 0.7).add(0, 0.3, 0));
				if (!bird.isInWater() && ticks > 6) {
					go(Step.HOME);
				}
			}
			case HOME -> home();
			case SIT -> {
				if (ticks > SITS_FOR) {
					go(Step.SWALLOW);
				}
			}
			case SWALLOW -> {
				if (ticks == SWALLOWS_FOR / 2) {
					bird.playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 0.8F);
					bird.setFull(false);
					bird.heal(4);
				}
				over = ticks >= SWALLOWS_FOR;
			}
		}
	}

	private void above(@Nullable LivingEntity fish) {
		if (fish == null || !isInReach(fish)) {
			bird.giveUp();
			over = true;
			return;
		}
		double top = Shore.surface(fish) + FALLS_FROM;
		double off = Math.hypot(fish.getX() - bird.getX(), fish.getZ() - bird.getZ());
		// It climbs on the way there, so that it need not stop in the air.
		double height = bird.horizontalCollision ? bird.getY() + 3 : top;
		bird.getMoveControl().setWantedPosition(fish.getX(), height, fish.getZ(), 1.1);
		bird.getLookControl().setLookAt(fish);
		if (off < 1.5 && bird.getY() > top - 1.5) {
			go(Step.FALL);
		}
	}

	private void fall(ServerLevel level, @Nullable LivingEntity fish) {
		if (fish == null || !fish.isAlive() || ticks > FALLS_FOR || under > STAYS_UNDER_FOR || bird.onGround()) {
			bird.giveUp();
			go(Step.RISE);
			return;
		}
		Vec3 way = fish.position().add(fish.getDeltaMovement()).subtract(bird.position());
		double down = bird.isInWater() ? Math.clamp(way.y, -UNDER_WATER, UNDER_WATER) : -Math.min(FALLS, 0.25 + ticks * 0.08);
		bird.setDeltaMovement(Math.clamp(way.x * 0.35, -0.4, 0.4), down, Math.clamp(way.z * 0.35, -0.4, 0.4));
		if (way.horizontalDistanceSqr() > 0.05) {
			bird.setYRot(Mth.approachDegrees(bird.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 20));
		}
		if (bird.isInWater() && under++ == 0) {
			bird.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.5F, 1.2F);
			level.sendParticles(ParticleTypes.SPLASH, bird.getX(), Shore.surface(bird) + 0.1, bird.getZ(), 40, 0.4, 0.1, 0.4, 0.2);
		}
		if (bird.isInWater() && bird.getBoundingBox().inflate(0.6).intersects(fish.getBoundingBox()) && !FairGame.isKept(fish)) {
			fish.remove(Entity.RemovalReason.KILLED);
			level.sendParticles(ParticleTypes.BUBBLE, fish.getX(), fish.getY(), fish.getZ(), 12, 0.3, 0.2, 0.3, 0.02);
			bird.setTarget(null);
			bird.setAppetite(new Appetite(0).fed(level.getGameTime(), bird.meal()));
			bird.setFull(true);
			go(Step.RISE);
		}
	}

	private void home() {
		if (beach == null || !Shore.isDry(bird.level(), beach)) {
			beach = Shore.landing(bird, 22);
			if (beach == null) {
				// Far out at sea. It swallows on the wing.
				go(bird.isFull() ? Step.SWALLOW : Step.HOME);
				over = !bird.isFull();
			}
		} else if (landing.flyTo(beach)) {
			go(Step.SIT);
			over = !bird.isFull();
		}
	}

	@Override
	public void stop() {
		bird.setDiving(false);
		bird.setFull(false);
		bird.setNoGravity(false);
		Gestures.set(bird, Gestures.HIGH, false);
	}
}
