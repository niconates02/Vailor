package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Grab;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Lies along the water's edge and lets others come to it. It coils round what it catches, pulls it
 * into the water and squeezes. Slow on land, and it hisses first: watch where you step.
 */
public class Anaconda extends WildAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT)
			.eating(Diet.hunter(48000, 2400, 2))
			.livingWithin(20)
			.chasing(new Chase.Limits(160, 10, 80));
	/** Drags for 4 seconds, squeezes for 5, costs at most 35% of a player's health; 5 presses or 2 blows free them. */
	private static final Grab.Rules SQUEEZE = new Grab.Rules(80, 100, 25, 0.35, 5, 2, 600);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("anaconda_prey");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("anaconda_food");
	private static final int WATER_IN_REACH = 8;
	private static final double STRIKES_WITHIN = 4;
	private static final double STRIKES_WITHIN_BY_DAY = 2.5;
	private static final float HOLDS_ON = 0.6F;

	private static final SoundEvent HISS = AnimalType.sound("entity.anaconda.hiss");
	private static final SoundEvent SQUEEZED = AnimalType.sound("entity.anaconda.squeeze");
	private static final SoundEvent HURT = AnimalType.sound("entity.anaconda.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.anaconda.death");

	public Anaconda(EntityType<? extends Anaconda> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.9)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected Grab.Rules grabRules() {
		return SQUEEZE;
	}

	@Override
	public float babyScale() {
		return 0.4F;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(7, new RestGoal(this, 1, 16, (level, ground) -> Spawning.isBank(level, ground, 2)
				&& level.isEmptyBlock(ground.above()) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.6, 200));
		goalSelector.addGoal(10, new HangAtSurfaceGoal(this, 0.2));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	/** Stepping softly halves the distance at which it strikes. */
	private boolean isTooClose(Player player) {
		double reach = isActiveNow() ? STRIKES_WITHIN : STRIKES_WITHIN_BY_DAY;
		return distanceTo(player) < (player.isCrouching() ? reach / 2 : reach);
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (target instanceof Player && getTarget() == null) {
			makeSound(HISS);
		}
		super.setTarget(target);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt && target instanceof LivingEntity victim && random.nextFloat() < HOLDS_ON) {
			coilAround(victim);
		}
		return hurt;
	}

	/** Holds on, if there is water near enough to pull the victim into. */
	public boolean coilAround(LivingEntity victim) {
		boolean held = (isInWater() || isWaterWithin(WATER_IN_REACH)) && jaws().seize(victim);
		if (held) {
			makeSound(SQUEEZED);
		}
		return held;
	}

	@Override
	protected boolean rollsWithVictim() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || isHolding() ? null : HISS;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 700;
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
		return 0.7F;
	}
}
