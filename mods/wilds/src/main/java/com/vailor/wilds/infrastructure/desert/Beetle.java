package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Walks about by day. At night any lamp draws it: it whirrs there on a crooked line, bumps into things
 * and lands on its back with its legs in the air. Ladybirds do some good on a field.
 * It has no goals and looks for no paths, and looks for light at a handful of places at a time.
 */
public class Beetle extends SmallAnimal implements Gestures.Owner {
	public static final int LADYBIRD = 0;
	public static final int STAG = 1;
	public static final int RHINOCEROS = 2;
	public static final int JEWEL = 3;
	public static final int SCARAB = 4;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).livingWithin(16);
	private static final double WALKS_AT = 0.035;
	private static final double FLIES_AT = 0.17;
	private static final int DRAWN_BY = 9;
	private static final int LOOKS_FOR_LIGHT_EVERY = 40;
	private static final int PLACES = 10;
	private static final int REACH = 12;
	private static final int LONGEST_FLIGHT = 160;
	private static final int ON_ITS_BACK_FOR = 70;
	private static final int HELPS_ONCE_IN = 1200;
	private static final SoundEvent FLY = AnimalType.sound("entity.beetle.fly");
	private static final SoundEvent HURT = AnimalType.sound("entity.beetle.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.beetle.death");
	private final Gestures gestures = new Gestures(this);
	private @Nullable Vec3 lamp;
	private float heading;
	private int flown;
	private int onItsBack;

	public Beetle(EntityType<? extends Beetle> type, Level level) {
		super(type, level);
		heading = random.nextFloat() * 360;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 2).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.1);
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
		var here = level.getBiome(blockPosition());
		if (here.is(AnimalType.biomes("scorpion")) || here.is(BiomeTags.IS_SAVANNA)) {
			return SCARAB;
		}
		if (here.is(BiomeTags.IS_JUNGLE)) {
			return random.nextBoolean() ? JEWEL : RHINOCEROS;
		}
		if (here.is(BiomeTags.IS_FOREST)) {
			return random.nextInt(SCARAB);
		}
		return random.nextInt(5) == 0 ? JEWEL : LADYBIRD;
	}

	/** None, on purpose. */
	@Override
	protected void registerGoals() {
	}

	public boolean isOnItsBack() {
		return hasPose(Gestures.LOW);
	}

	public boolean isFlying() {
		return lamp != null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (onItsBack > 0) {
			lieOnItsBack();
		} else if (lamp != null) {
			fly(lamp);
		} else {
			walk();
			if (variant() == LADYBIRD && random.nextInt(HELPS_ONCE_IN) == 0) {
				eatGreenfly(level);
			}
			if (level.isDarkOutside() && (tickCount + getId()) % LOOKS_FOR_LIGHT_EVERY == 0) {
				lookForLight(level);
			}
		}
	}

	private void walk() {
		boolean pauses = (tickCount / 50 + getId()) % 3 == 0;
		if (horizontalCollision || random.nextInt(80) == 0) {
			heading += random.nextInt(180) - 90;
		}
		Vec3 ahead = Vec3.directionFromRotation(0, heading).scale(pauses ? 0 : WALKS_AT);
		setDeltaMovement(ahead.x, isInWater() ? 0.08 : getDeltaMovement().y, ahead.z);
		face(heading, 12);
	}

	// ---- By night ----

	/** The brightest of a few places picked at random. Whoever hangs up a lamp gets beetles, sooner or later. */
	void lookForLight(ServerLevel level) {
		BlockPos here = blockPosition();
		int best = Math.max(DRAWN_BY - 1, level.getBrightness(LightLayer.BLOCK, here));
		for (int i = 0; i < PLACES; i++) {
			BlockPos there = here.offset(random.nextInt(2 * REACH + 1) - REACH, random.nextInt(6), random.nextInt(2 * REACH + 1) - REACH);
			if (level.isLoaded(there) && level.isEmptyBlock(there) && level.getBrightness(LightLayer.BLOCK, there) > best) {
				best = level.getBrightness(LightLayer.BLOCK, there);
				lamp = Vec3.atCenterOf(there);
			}
		}
		if (lamp != null) {
			flown = 0;
			playSound(FLY);
		}
	}

	private void fly(Vec3 there) {
		Vec3 way = there.subtract(position());
		boolean bumped = flown > 10 && (horizontalCollision || verticalCollision);
		if (++flown > LONGEST_FLIGHT || way.lengthSqr() < 0.2 || bumped) {
			lamp = null;
			if (random.nextInt(3) != 0) {
				onItsBack = ON_ITS_BACK_FOR;
			}
			return;
		}
		if (flown % 30 == 0) {
			playSound(FLY);
		}
		// Corrects its course too late, every time.
		double wide = Math.min(1, way.length() / 3) * 0.13;
		Vec3 wanted = way.normalize().scale(FLIES_AT).add(Mth.sin(flown * 0.22F + getId()) * wide,
				Mth.sin(flown * 0.31F) * wide * 0.7, Mth.cos(flown * 0.19F + getId()) * wide);
		setDeltaMovement(getDeltaMovement().lerp(flown < 10 ? wanted.add(0, 0.12, 0) : wanted, 0.2));
		heading = (float) (Mth.atan2(getDeltaMovement().z, getDeltaMovement().x) * Mth.RAD_TO_DEG) - 90;
		face(heading, 15);
	}

	/** Counts only once it has come down. */
	private void lieOnItsBack() {
		setDeltaMovement(0, getDeltaMovement().y, 0);
		if (onGround()) {
			onItsBack--;
		}
		boolean down = onItsBack > 0;
		if (down != isOnItsBack()) {
			Gestures.set(this, Gestures.LOW, down);
		}
	}

	// ---- By day ----

	private void eatGreenfly(ServerLevel level) {
		// Farmland is a little lower than a block, so its feet are in the soil and the plant is just above them.
		BlockPos here = BlockPos.containing(getX(), getY() + 0.2, getZ());
		BlockState plant = level.getBlockState(here);
		if (plant.getBlock() instanceof CropBlock crop && !crop.isMaxAge(plant) && Ground.isOpenTo(this, here)) {
			level.setBlock(here, crop.getStateForAge(crop.getAge(plant) + 1), Block.UPDATE_CLIENTS);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 4, 0.25, 0.2, 0.25, 0);
		}
	}

	private void face(float yaw, float turn) {
		setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
		yBodyRot = yHeadRot = getYRot();
	}

	@Override
	protected double getDefaultGravity() {
		return lamp != null ? 0 : super.getDefaultGravity();
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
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
}
