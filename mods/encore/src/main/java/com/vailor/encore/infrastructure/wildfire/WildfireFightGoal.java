package com.vailor.encore.infrastructure.wildfire;

import com.vailor.encore.domain.wildfire.RingWave;
import com.vailor.encore.domain.wildfire.WildfireFight;
import com.vailor.encore.domain.wildfire.WildfireFight.Stage;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Comes close, and stands still for every attack. */
final class WildfireFightGoal extends Goal {
	private static final double KEEPS_AT = 4;
	/** A little less than the wave reaches, so that it does not waste one. */
	private static final double NEAR = RingWave.REACH - 1.5;
	private static final int TICKS_BETWEEN_PATHS = 10;
	private static final double SPREAD = 0.06;
	private static final float WAVE_DAMAGE = 7;

	private final Wildfire wildfire;
	private final WildfireFight fight;
	private int ticks;

	WildfireFightGoal(Wildfire wildfire, WildfireFight fight) {
		this.wildfire = wildfire;
		this.fight = fight;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity foe = wildfire.getTarget();
		return foe != null && foe.isAlive() && wildfire.canAttack(foe);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		if (wildfire.getTarget() != null) {
			wildfire.leadBlazes(wildfire.getTarget());
		}
	}

	@Override
	public void stop() {
		fight.calmDown();
		wildfire.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity foe = wildfire.getTarget();
		if (foe == null || !(wildfire.level() instanceof ServerLevel level)) {
			return;
		}
		ticks++;
		boolean seen = wildfire.getSensing().hasLineOfSight(foe);
		if (fight.stage() != Stage.STAGGERS) {
			wildfire.getLookControl().setLookAt(foe, 30, 30);
		}
		if (fight.stage() != Stage.STALKS || seen && wildfire.closerThan(foe, KEEPS_AT)) {
			wildfire.getNavigation().stop();
		} else if (ticks % TICKS_BETWEEN_PATHS == 0) {
			wildfire.getNavigation().moveTo(foe, 1);
		}
		switch (fight.tick(seen && wildfire.closerThan(foe, NEAR), seen, wildfire.shields() > 0)) {
			case WARN_OF_WAVE -> wildfire.playSound(EncoreSounds.WILDFIRE_WARN_WAVE, 1.5F, 1);
			case WARN_OF_VOLLEY -> wildfire.playSound(EncoreSounds.WILDFIRE_WARN_VOLLEY, 1.5F, 1);
			case WAVE -> EmberWave.start(level, wildfire, WAVE_DAMAGE);
			case SHOT -> shoot(level, foe);
			case NOTHING -> { }
		}
	}

	private void shoot(ServerLevel level, LivingEntity foe) {
		Vec3 from = new Vec3(wildfire.getX(), wildfire.getY(0.6), wildfire.getZ());
		var random = wildfire.getRandom();
		Vec3 way = foe.getBoundingBox().getCenter().subtract(from).normalize()
				.add(random.triangle(0, SPREAD), random.triangle(0, SPREAD / 2), random.triangle(0, SPREAD));
		WildfireShot shot = new WildfireShot(level, wildfire, way.normalize());
		shot.setPos(from.add(way.scale(0.8)));
		level.addFreshEntity(shot);
		wildfire.playSound(EncoreSounds.WILDFIRE_SHOOT, 1.2F, 0.9F + random.nextFloat() * 0.2F);
	}
}
