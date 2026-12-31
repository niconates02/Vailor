package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** The largest fish. It cruises slowly with its mouth open and small fish around it, and harms nobody. */
public class WhaleShark extends OpenSeaAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final SoundEvent FEED = AnimalType.sound("entity.whale_shark.feed");
	private static final SoundEvent HURT = AnimalType.sound("entity.whale_shark.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.whale_shark.death");
	private static final int FEEDS_FOR = 300;
	private static final int FEEDS_EVERY = 900;

	private final Retinue retinue = new Retinue(this);
	private @Nullable DiveAwayGoal dive;
	private int untilChange = FEEDS_EVERY / 3;

	public WhaleShark(EntityType<? extends WhaleShark> type, Level level) {
		super(type, level);
		xpReward = 10;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 1)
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
		return 0.4F;
	}

	/** It dives instead. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return false;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		Helm helm = new Helm(this, 0.075, 1.2F, 5);
		dive = new DiveAwayGoal(this, helm, 2);
		goalSelector.addGoal(1, dive);
		goalSelector.addGoal(5, new GlideGoal(this, helm, 4, 5));
	}

	/** Whoever comes with a grown one is its young. */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(1) : group);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!isBaby()) {
			retinue.tick();
		}
		if (!isInWater()) {
			setAct(Act.NONE);
		} else if (--untilChange <= 0) {
			boolean feeds = act() != Act.FEEDING;
			setAct(feeds ? Act.FEEDING : Act.NONE);
			untilChange = (feeds ? FEEDS_FOR : FEEDS_EVERY) + random.nextInt(FEEDS_FOR);
			if (feeds) {
				playSound(FEED, 1.5F, isBaby() ? 1.5F : 1);
			}
		}
	}

	/** Opens its mouth at once. */
	public void feed() {
		if (act() != Act.FEEDING) {
			untilChange = 0;
		}
	}

	/** How many small fish swim with it, not counting those that follow one of them. Server only. */
	public int companions() {
		return retinue.size();
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		if (!level().isClientSide()) {
			retinue.disband();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && dive != null) {
			dive.struckBy(source);
			setAct(Act.NONE);
			untilChange = FEEDS_EVERY;
		}
		return hurt;
	}

	@Override
	public boolean isPushable() {
		return false;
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
		return 1.5F;
	}
}
