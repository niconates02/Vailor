package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A humpback, the largest thing alive. It sings so that it is heard far away, throws itself out of
 * the water, and sleeps at the surface, where it can be stood upon. It harms nobody.
 */
public class Whale extends SeaAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final SoundEvent SONG = AnimalType.sound("entity.whale.song");
	private static final SoundEvent BLOW = AnimalType.sound("entity.whale.blow");
	private static final SoundEvent HURT = AnimalType.sound("entity.whale.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.whale.death");
	/** Heard sixteen blocks away for each 1 of this. */
	private static final float SONG_CARRIES = 7;
	private static final int SINGS_EVERY = 2400;
	private static final double SLAP_REACH = 5;
	private static final int SLAP_EVERY = 40;
	private static final float SHARE_OF_CALVES = 0.8F;

	private @Nullable CruiseGoal cruise;
	private @Nullable LeapGoal leap;
	private @Nullable FloatAtSurfaceGoal doze;
	private int untilSong = SINGS_EVERY / 2;
	private long slappedAt = -SLAP_EVERY;

	public Whale(EntityType<? extends Whale> type, Level level) {
		super(type, level);
		xpReward = 12;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	public float babyScale() {
		return 0.45F;
	}

	/** Nothing hurries a whale but itself. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return false;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		cruise = new CruiseGoal(this, 0.13);
		leap = new LeapGoal(this, 5000, 1, 0.35, 7);
		doze = new FloatAtSurfaceGoal(this, 4000, 1200);
		goalSelector.addGoal(1, leap);
		goalSelector.addGoal(2, doze);
		goalSelector.addGoal(3, cruise);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(SHARE_OF_CALVES) : group);
	}

	/** Leaps at its next chance. */
	public void leap() {
		if (leap != null) {
			leap.ask();
		}
	}

	/** Comes up to sleep. */
	public void doze() {
		if (doze != null) {
			doze.ask();
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!isBaby() && --untilSong <= 0) {
			untilSong = singsEvery() + random.nextInt(singsEvery());
			if (isInWater()) {
				sing();
			}
		}
	}

	protected int singsEvery() {
		return SINGS_EVERY;
	}

	protected void sing() {
		playSound(SONG, SONG_CARRIES, 0.9F + random.nextFloat() * 0.2F);
	}

	/** Blocks under the surface at which it likes to travel. */
	protected double cruisesBelow() {
		return 7;
	}

	/** Breathes out: a tall plume from the top of its head. */
	void blow() {
		if (level() instanceof ServerLevel level) {
			Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(getBbWidth() * 0.6));
			double top = Math.max(getBoundingBox().maxY, Waters.surface(level, blockPosition()));
			for (int i = 0; i < 6; i++) {
				level.sendParticles(ParticleTypes.CLOUD, at.x, top + 0.3 + i * 0.5, at.z, 5, 0.08 + i * 0.06, 0.2, 0.08 + i * 0.06, 0.02);
			}
			level.sendParticles(ParticleTypes.SPLASH, at.x, top + 0.2, at.z, 30, 0.4, 0.2, 0.4, 0.2);
			playSound(BLOW, isBaby() ? 0.8F : 2, isBaby() ? 1.4F : 1);
		}
	}

	/** Slaps the water, which throws its attacker clear, and goes down. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && source.getEntity() instanceof LivingEntity attacker && slapsAt(attacker) && level.getGameTime() >= slappedAt + SLAP_EVERY) {
			slappedAt = level.getGameTime();
			if (isInWater()) {
				Waters.splash(level, this, SLAP_REACH, 0.9);
			}
			if (cruise != null) {
				cruise.hurry();
			}
		}
		return hurt;
	}

	protected boolean slapsAt(Entity attacker) {
		return true;
	}

	/** An island while it sleeps. At any other time it only pushes. */
	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return isResting() && isAlive() && !isBaby();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void setResting(boolean resting) {
		super.setResting(resting);
		// Or those standing on it would jitter.
		setRequiresPrecisePosition(resting);
	}

	@Override
	protected int getBaseExperienceReward(ServerLevel level) {
		return isBaby() ? 0 : xpReward;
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
	protected float getSoundVolume() {
		return 2;
	}
}
