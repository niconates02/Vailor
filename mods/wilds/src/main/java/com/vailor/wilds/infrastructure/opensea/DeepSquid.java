package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.opensea.SquidStroke;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the two great squids share: they swim in strokes, the tip of the mantle first, and escape behind a cloud of ink. */
public abstract class DeepSquid extends OpenSeaAnimal {
	private static final int INK_EVERY = 100;
	private static final int HEALS_EVERY = 200;
	private static final double HUNTERS_WITHIN = 24;
	/** Share of a half turn for each tick. */
	private static final float TURNS_OVER = 0.06F;

	private final Helm helm;
	private @Nullable Vec3 scaredBy;
	private long inkedAt = -INK_EVERY;
	/** 0 swimming with the mantle ahead, 1 with the arms towards somebody. Client only. */
	private float armsFirst;
	private float armsFirstBefore;

	protected DeepSquid(EntityType<? extends DeepSquid> type, Level level) {
		super(type, level);
		helm = new Helm(this, speed(), 2.5F, 5);
	}

	/** Blocks for each tick, on the whole. */
	protected abstract double speed();

	/** Ticks for one stroke. */
	protected abstract int strokeLasts();

	/** Blocks for each tick when it shoots off. */
	protected abstract double jetForce();

	/** Blocks under the surface at which it likes to be just now. The ground is the limit. */
	protected abstract double keepsBelow();

	protected abstract SoundEvent squirt();

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	public float babyScale() {
		return 0.4F;
	}

	/** It has a better way out, except from fire and the like. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new JetAway());
		goalSelector.addGoal(8, new Roam());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % HEALS_EVERY == 0) {
			heal(1);
		}
	}

	/** Shoots off at its next chance. */
	final void flee(Vec3 danger) {
		scaredBy = danger;
	}

	final boolean isFleeing() {
		return scaredBy != null || act() == Act.JETTING;
	}

	/** Turns its arms towards somebody. */
	final void face(Vec3 middle, float turn) {
		Vec3 way = middle.subtract(getBoundingBox().getCenter());
		float course = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
		setYRot(Mth.approachDegrees(getYRot(), course, turn));
		yBodyRot = yHeadRot = getYRot();
		float pitch = (float) (-Mth.atan2(way.y, Math.max(0.5, way.horizontalDistance())) * Mth.RAD_TO_DEG);
		setXRot(Mth.approachDegrees(getXRot(), Math.clamp(pitch, -60, 60), turn));
	}

	/** Every hunter that is after it may lose it in the cloud. */
	private void ink(ServerLevel level) {
		long now = level.getGameTime();
		if (now < inkedAt + INK_EVERY) {
			return;
		}
		inkedAt = now;
		double width = getBbWidth() * getAgeScale();
		playSound(squirt(), isBaby() ? 0.6F : 1.5F, isBaby() ? 1.2F : 0.7F);
		level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.5), getZ(), isBaby() ? 20 : 110, width * 0.6, width * 0.5, width * 0.6, 0.06);
		for (WildAnimal hunter : level.getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(HUNTERS_WITHIN), one -> one.getTarget() == this)) {
			if (random.nextBoolean()) {
				hunter.giveUp();
			}
		}
	}

	private double stroke(double time) {
		return SquidStroke.at(time, strokeLasts(), getId() * 0.37 % 1);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			boolean arms = act() == Act.WARNING || act() == Act.REACHING || act() == Act.WRAPPING;
			armsFirstBefore = armsFirst;
			armsFirst = Math.clamp(armsFirst + (arms ? TURNS_OVER : -TURNS_OVER), 0F, 1F);
		}
	}

	/** 0 with the mantle ahead, 1 with the arms ahead. Client only. */
	public float armsFirst(float partialTick) {
		return Mth.smoothstep(Mth.lerp(partialTick, armsFirstBefore, armsFirst));
	}

	/** How far a stroke has opened its arms, 0 to 1. */
	public float armsOpen(float partialTick) {
		return isInWater() ? (float) SquidStroke.open(stroke(level().getGameTime() + (double) partialTick)) : 0;
	}

	/** On and on in slow strokes, now this way and now that. */
	private final class Roam extends Goal {
		private static final int THINKS_EVERY = 20;

		private Roam() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return isInWater();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			helm.take(keepsBelow());
		}

		@Override
		public void tick() {
			if ((tickCount + getId()) % THINKS_EVERY == 0) {
				helm.keepBelow(keepsBelow());
				if (getRandom().nextInt(4) == 0) {
					helm.bend(getRandom().nextInt(101) - 50);
				}
			}
			helm.steer(SquidStroke.pace(stroke(level().getGameTime())));
		}
	}

	/** One long jet, away from whatever scared it and down if there is room. */
	private final class JetAway extends Goal {
		private static final int LASTS = 45;
		private static final double FEELS = 5;
		private static final double DOWN = 0.25;
		private Vec3 way = Vec3.ZERO;
		private int ticks;

		private JetAway() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (scaredBy != null && !isInWater()) {
				scaredBy = null;
			}
			return scaredBy != null && !isHolding() && act() != Act.WRAPPING;
		}

		@Override
		public boolean canContinueToUse() {
			return ticks < LASTS && isInWater();
		}

		@Override
		public boolean isInterruptable() {
			return false;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ticks = 0;
			getNavigation().stop();
			way = wayOut(scaredBy == null ? position() : scaredBy);
			scaredBy = null;
			setAct(Act.JETTING);
			if (level() instanceof ServerLevel level) {
				ink(level);
			}
		}

		private Vec3 wayOut(Vec3 danger) {
			Vec3 away = position().subtract(danger).horizontal();
			away = away.lengthSqr() < 1e-4 ? getForward().horizontal().normalize() : away.normalize();
			for (int turn : new int[] {0, 35, -35, 70, -70, 110, -110}) {
				Vec3 side = away.yRot(turn * Mth.DEG_TO_RAD);
				if (isOpen(side, FEELS) && isOpen(side, 2 * FEELS)) {
					return side;
				}
			}
			return away;
		}

		private boolean isOpen(Vec3 side, double far) {
			AABB there = getBoundingBox().deflate(0.1).move(side.scale(far));
			return level().noBlockCollision(DeepSquid.this, there) && OpenWater.isWater(level(), BlockPos.containing(there.getCenter()));
		}

		@Override
		public void tick() {
			double force = jetForce() * Math.max(0, 1 - ticks / (double) LASTS);
			ticks++;
			if (ticks % 5 == 0 && !isOpen(way, 3)) {
				way = wayOut(position().subtract(way));
			}
			boolean room = OpenWater.isWater(level(), blockPosition().below(2));
			setDeltaMovement(way.x * force, room ? -DOWN * force : 0, way.z * force);
			setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 30));
			yBodyRot = yHeadRot = getYRot();
			setXRot(Mth.approachDegrees(getXRot(), room ? 14 : 0, 6));
		}

		@Override
		public void stop() {
			setAct(Act.NONE);
		}
	}
}
