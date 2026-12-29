package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Comes out in the rain and at night, and draws a fading line of slime behind it. Walls do not stop it.
 * In dry sunlight it seals itself into its shell wherever it is, halfway up a house if need be.
 * Like the butterfly it has no goals and looks for no paths.
 */
public class Snail extends SmallAnimal implements Gestures.Owner {
	/** Brown with a band, yellow, and a dark garden snail. */
	public static final int LOOKS = 3;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(12);
	/** Blocks a tick: a third of a block in a second. */
	private static final double SPEED = 0.016;
	private static final double CLIMBS_AT = 0.012;
	private static final double CLINGS_WITHIN = 0.08;
	private static final int LOOKS_AT_WEATHER_EVERY = 40;
	private static final int TURNS_EVERY = 160;
	private static final int TRAIL_EVERY = 12;
	private static final DustParticleOptions SLIME = new DustParticleOptions(0xDCE8DC, 0.5F);
	private static final SoundEvent HURT = AnimalType.sound("entity.snail.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.snail.death");
	private final Gestures gestures = new Gestures(this);
	private float heading = Float.NaN;
	private boolean clings;

	public Snail(EntityType<? extends Snail> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 2).add(Attributes.ARMOR, 6).add(Attributes.MOVEMENT_SPEED, 0.05);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	/** None, on purpose. */
	@Override
	protected void registerGoals() {
	}

	/** On a wall. Known on both sides. */
	public boolean isClimbing() {
		return hasPose(Gestures.HIGH);
	}

	private boolean isWeatherForIt() {
		return isActiveNow() || isInWater() || level().isRainingAt(blockPosition());
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % LOOKS_AT_WEATHER_EVERY == 0) {
			setResting(!isWeatherForIt());
		}
		if (Float.isNaN(heading)) {
			heading = 90 * random.nextInt(4);
		}
		Vec3 ahead = Vec3.directionFromRotation(0, heading);
		clings = clings ? touches(ahead) : horizontalCollision && touches(ahead);
		if (clings != isClimbing()) {
			Gestures.set(this, Gestures.HIGH, clings);
		}
		if (isResting() || hurtTime > 0) {
			setDeltaMovement(clings ? Vec3.ZERO : new Vec3(0, getDeltaMovement().y, 0));
		} else if (clings) {
			crawlUp(ahead);
		} else {
			crawl(ahead);
		}
		face(heading);
	}

	private boolean touches(Vec3 ahead) {
		return !level().noCollision(this, getBoundingBox().move(ahead.scale(CLINGS_WITHIN)));
	}

	private void crawl(Vec3 ahead) {
		setDeltaMovement(ahead.x * SPEED, getDeltaMovement().y, ahead.z * SPEED);
		if (random.nextInt(TURNS_EVERY) == 0) {
			boolean strayed = hasHome() && !isWithinHome(blockPosition());
			heading = strayed ? towardsHome() : Mth.wrapDegrees(heading + (random.nextBoolean() ? 90 : -90));
		}
	}

	private float towardsHome() {
		Vec3 way = Vec3.atCenterOf(getHomePosition()).subtract(position());
		return Direction.getApproximateNearest(way.x, 0, way.z).toYRot();
	}

	/** Up, and over the edge when there is no more wall. A ceiling turns it round. */
	private void crawlUp(Vec3 ahead) {
		setDeltaMovement(ahead.x * SPEED, CLIMBS_AT, ahead.z * SPEED);
		if (verticalCollision && !onGround()) {
			clings = false;
			heading = Mth.wrapDegrees(heading + 180);
		}
	}

	private void face(float yaw) {
		setYRot(Mth.approachDegrees(getYRot(), yaw, 4));
		yBodyRot = yHeadRot = getYRot();
	}

	/** Holds on while it has a wall. */
	@Override
	protected double getDefaultGravity() {
		return isClimbing() ? 0 : super.getDefaultGravity();
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
		if (level().isClientSide() && !isResting() && (tickCount + getId()) % TRAIL_EVERY == 0 && !isInWater()) {
			Vec3 behind = Vec3.directionFromRotation(0, getYRot()).scale(isClimbing() ? 0.15 : -0.2);
			level().addParticle(SLIME, getX() + behind.x, getY() + 0.03, getZ() + behind.z, 0, 0, 0);
		}
	}

	@Override
	protected Entity.MovementEmission getMovementEmission() {
		return Entity.MovementEmission.NONE;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}
}
