package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.opensea.Drift;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/** Goes where the water takes it, one beat of its bell after the other. It stings whoever touches it. */
public class Jellyfish extends OpenSeaAnimal {
	public static final int PINK = 0;
	public static final int BLUE = 1;
	public static final int ORANGE = 2;
	/** Those it does not sting. */
	public static final TagKey<EntityType<?>> UNHARMED = AnimalType.animalTag("unharmed_by_jellyfish");
	private static final TagKey<Biome> WARM = TagKey.create(Registries.BIOME, AnimalType.id("warm_seas"));
	private static final TagKey<Biome> COLD = TagKey.create(Registries.BIOME, AnimalType.id("cold_seas"));
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final int POISONED_FOR = 60;
	private static final int STINGS_EVERY = 60;
	private static final int FEELS_EVERY = 4;
	private static final int LOOKS_EVERY = 40;
	private static final int ASIDE_FOR = 200;
	private static final SoundEvent STING = AnimalType.sound("entity.jellyfish.sting");
	private static final SoundEvent HURT = AnimalType.sound("entity.jellyfish.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.jellyfish.death");

	private long stungAt = -STINGS_EVERY;
	private double height = Double.NaN;
	private double aside;
	private int asideFor;

	public Jellyfish(EntityType<? extends Jellyfish> type, Level level) {
		super(type, level);
		xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.ATTACK_DAMAGE, 1);
	}

	/** One look for a whole swarm. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		if (group.place() > 0) {
			return group.firstVariant();
		}
		var here = level.getBiome(blockPosition());
		return here.is(WARM) ? ORANGE : here.is(COLD) ? BLUE : PINK;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	/** It hangs upright, whichever way it goes. */
	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	/** None at all, not even those of the kit. It neither seeks water nor flees, and has nothing to do it with. */
	@Override
	protected void registerGoals() {
	}

	/** Where in its beat it is. The same on both sides, so what is seen is what moves it. */
	public double beat(float partialTick) {
		return Drift.beat(level().getGameTime() + (double) partialTick, getId() * 2.4 % Mth.TWO_PI);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % FEELS_EVERY == 0) {
			sting(level);
		}
		if (isInWater()) {
			drift(level.getGameTime());
		} else if (onGround()) {
			setDeltaMovement(getDeltaMovement().multiply(0.5, 1, 0.5));
		}
	}

	private void drift(long now) {
		if (Double.isNaN(height) || (tickCount + getId()) % LOOKS_EVERY == 0) {
			height = OpenWater.depth(this).cruising(2 + getId() % 5);
		}
		if (horizontalCollision && asideFor <= 0) {
			aside = Math.PI * (0.6 + random.nextDouble() * 0.8);
			asideFor = ASIDE_FOR;
		}
		double turned = --asideFor > 0 ? aside : 0;
		Vec3 way = new Vec3(Drift.east(now, turned), Drift.climb(beat(0), getY() < height), Drift.south(now, turned));
		// It gives way when something swims into it, and is soon carried along again.
		setDeltaMovement(getDeltaMovement().lerp(way, 0.3));
		setYRot(getYRot() + 0.3F);
		yBodyRot = yHeadRot = getYRot();
	}

	private void sting(ServerLevel level) {
		long now = level.getGameTime();
		if (now < stungAt + STINGS_EVERY || level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.1), this::stings)) {
			if (doHurtTarget(level, other)) {
				stungAt = now;
				other.addEffect(new MobEffectInstance(MobEffects.POISON, POISONED_FOR), this);
				playSound(STING, 0.6F, 0.9F + random.nextFloat() * 0.2F);
				return;
			}
		}
	}

	/** Whoever is poisoned already has had enough: a swarm would otherwise sting all at once. */
	private boolean stings(LivingEntity other) {
		return (other instanceof Player || other instanceof Mob) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other) && other.isAlive()
				&& !other.is(UNHARMED) && !other.hasEffect(MobEffects.POISON);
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
		return 0.4F;
	}
}
