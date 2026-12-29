package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Shoal;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** In, one small bite, out again. Lets go of anyone who leaves the water. */
final class NibbleGoal extends Goal {
	private static final double SPEED = 1.25;
	/** Blocks per tick. A sprinting swimmer makes about 0.28 and gets away. */
	private static final double RUSH = 0.22;
	private final Piranha piranha;
	private int untilBite;
	private int darting;
	private Vec3 clear = Vec3.ZERO;
	private int ticks;

	NibbleGoal(Piranha piranha) {
		this.piranha = piranha;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = piranha.getTarget();
		if (target != null && (!target.isInWater() || target.isPassenger())) {
			piranha.giveUp();
			return false;
		}
		return target != null && target.isAlive() && piranha.isInWater();
	}

	@Override
	public void start() {
		// They do not all arrive at once.
		untilBite = piranha.getRandom().nextInt(Shoal.BITES_EVERY);
		darting = 0;
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		LivingEntity target = piranha.getTarget();
		if (target == null) {
			return;
		}
		ticks++;
		untilBite--;
		Vec3 at = target.getBoundingBox().getCenter();
		if (darting > 0) {
			darting--;
			StraightAhead.rush(piranha, clear, RUSH);
			return;
		}
		piranha.getLookControl().setLookAt(at.x, at.y, at.z, 60, 60);
		if (piranha.distanceTo(target) < 5) {
			StraightAhead.rush(piranha, at, RUSH);
		} else if (ticks % 10 == 1) {
			piranha.getNavigation().moveTo(target, SPEED);
		}
		if (untilBite <= 0 && piranha.getBoundingBox().inflate(0.35).intersects(target.getBoundingBox())) {
			piranha.swingForAttack(InteractionHand.MAIN_HAND);
			piranha.doHurtTarget((ServerLevel) piranha.level(), target);
			untilBite = Shoal.BITES_EVERY;
			dart(at);
		}
	}

	private void dart(Vec3 from) {
		darting = Shoal.DARTS_FOR;
		Vec3 away = piranha.position().subtract(from);
		away = (away.lengthSqr() < 1e-4 ? piranha.getForward().scale(-1) : away.normalize())
				.yRot((piranha.getRandom().nextFloat() - 0.5F) * 2).scale(2.5);
		clear = piranha.position().add(away.x, away.y * 0.3, away.z);
	}

	@Override
	public void stop() {
		piranha.getNavigation().stop();
	}
}
