package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Territory;
import com.vailor.wilds.domain.river.Territory.Phase;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Carries out a {@link Territory} against whoever is too close to a hippo's water or its calf. */
final class GuardWaterGoal extends Goal {
	private static final TagKey<EntityType<?>> THREATENS_CALVES = AnimalType.animalTag("hippos_drive_off");
	private static final int LOOKS_EVERY = 10;
	private static final int WATER_IN_REACH = 5;
	private static final double CHARGE = 1.35;
	/** From here it goes straight for them. */
	private static final double STRAIGHT_AHEAD = 5;
	/** Blocks per tick, a little more than a sprinting player makes. */
	private static final double RUSH = 0.32;
	private static final double SHOVE = 0.7;
	/** How hard a boat rocks. The game breaks one at 40, when it is next struck. */
	private static final float ROCKS = 14;
	private final Hippo hippo;
	private @Nullable LivingEntity intruder;
	private Territory territory = new Territory(Territory.TOO_CLOSE, false);
	private int ticks;
	private boolean charged;

	GuardWaterGoal(Hippo hippo) {
		this.hippo = hippo;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (hippo.isBaby() || hippo.isLeashed()) {
			return false;
		}
		LivingEntity attacker = hippo.getTarget();
		if (attacker != null && attacker.isAlive() && hippo.distanceTo(attacker) < 16) {
			intruder = attacker;
			territory = new Territory(Territory.TOO_CLOSE, true);
			return true;
		}
		if (hippo.isCalm() || hippo.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		boolean calf = !hippo.level().getEntitiesOfClass(Hippo.class, hippo.getBoundingBox().inflate(8, 4, 8), Hippo::isBaby).isEmpty();
		double limit = calf ? Territory.TOO_CLOSE_TO_A_CALF : Territory.TOO_CLOSE;
		intruder = hippo.level().getEntitiesOfClass(LivingEntity.class, hippo.getBoundingBox().inflate(limit, 5, limit),
						near -> (near instanceof Player player ? minds(player) && !Noticing.overlooks(hippo, player, limit) : calf && near.is(THREATENS_CALVES))
								&& near.isAlive() && hippo.distanceTo(near) < limit && hippo.getSensing().hasLineOfSight(near))
				.stream().findFirst().orElse(null);
		if (intruder == null || !hippo.isInWater() && !hippo.isWaterWithin(WATER_IN_REACH)) {
			return false;
		}
		territory = new Territory(limit, false);
		return true;
	}

	private boolean minds(Player player) {
		return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isHolding(hippo::isFood);
	}

	/** Whatever calms it takes its target away. */
	@Override
	public boolean canContinueToUse() {
		return intruder != null && intruder.isAlive() && hippo.getTarget() == intruder && territory.phase() != Phase.OVER
				&& (!(intruder instanceof Player player) || minds(player));
	}

	@Override
	public void start() {
		ticks = 0;
		charged = false;
		hippo.setTarget(intruder);
		hippo.getNavigation().stop();
		hippo.makeSound(Hippo.BELLOW);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (intruder == null) {
			return;
		}
		Phase before = territory.phase();
		Phase phase = territory.tick(hippo.distanceTo(intruder));
		Gestures.set(hippo, Gestures.THREAT, phase == Phase.GAPING);
		hippo.getLookControl().setLookAt(intruder, 30, 30);
		if (phase == Phase.GAPING) {
			Vec3 to = intruder.position().subtract(hippo.position());
			hippo.setYRot(Mth.rotLerp(0.15F, hippo.getYRot(), (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90));
			if (hippo.isInWater() && ticks % 5 == 0) {
				splash(6);
			}
		} else if (phase == Phase.CHARGING) {
			if (before != phase) {
				hippo.makeSound(Hippo.BELLOW);
				charged = true;
				ticks = 0;
			}
			charge(intruder);
		}
		ticks++;
	}

	private void charge(LivingEntity target) {
		if (hippo.distanceTo(target) < STRAIGHT_AHEAD) {
			StraightAhead.rush(hippo, target.getBoundingBox().getCenter(), RUSH);
		} else if (ticks % 10 == 0) {
			hippo.getNavigation().moveTo(target, CHARGE);
		}
		if (target.getVehicle() instanceof AbstractBoat boat) {
			if (hippo.getBoundingBox().inflate(0.5).intersects(boat.getBoundingBox())) {
				hippo.swingForAttack(InteractionHand.MAIN_HAND);
				rock(boat, hippo.position());
				splash(30);
				territory.madeItsPoint();
			}
		} else if (hippo.isWithinMeleeAttackRange(target) && hippo.getSensing().hasLineOfSight(target)) {
			hippo.swingForAttack(InteractionHand.MAIN_HAND);
			hippo.doHurtTarget((ServerLevel) hippo.level(), target);
			territory.madeItsPoint();
		}
	}

	/** Shoves a boat and sets it rocking, the way a blow does, without any of the damage. */
	private static void rock(AbstractBoat boat, Vec3 from) {
		Vec3 away = boat.position().subtract(from).multiply(1, 0, 1);
		away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
		boat.push(away.x * SHOVE, 0.12, away.z * SHOVE);
		boat.syncVelocity = true;
		boat.setHurtDir(-boat.getHurtDir());
		boat.setHurtTime(10);
		boat.setDamage(Math.max(boat.getDamage(), ROCKS));
		SoundEvents.WOOD.hitSound().ifPresent(sound -> boat.playSound(sound, 1, 0.6F));
	}

	private void splash(int drops) {
		Vec3 ahead = hippo.getForward().scale(1.2);
		((ServerLevel) hippo.level()).sendParticles(ParticleTypes.SPLASH, hippo.getX() + ahead.x, hippo.getY(0.8),
				hippo.getZ() + ahead.z, drops, 0.7, 0.1, 0.7, 0.2);
	}

	/** Once it has charged, it leaves everyone alone for a while. Someone who backed off is simply forgotten. */
	@Override
	public void stop() {
		Gestures.set(hippo, Gestures.THREAT, false);
		hippo.getNavigation().stop();
		if (charged) {
			hippo.giveUp();
		} else {
			hippo.setTarget(null);
		}
		intruder = null;
	}
}
