package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.river.ProwlBottomGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** As long as a boat and in no hurry. It lies on the bottom all day like a sunken log, and walks along it at night after fish and crayfish. */
public class GiantSalamander extends WildAnimal implements Gestures.Owner {
	private static final int MEAL = 12000;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).eating(Diet.hunter(MEAL, 1200, 2))
			.chasing(new Chase.Limits(300, 14, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("giant_salamander_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("giant_salamander_prey");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.giant_salamander.grunt");
	private static final SoundEvent GULP = AnimalType.sound("entity.giant_salamander.gulp");
	private static final SoundEvent HURT = AnimalType.sound("entity.giant_salamander.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.giant_salamander.death");
	private final Gestures gestures = new Gestures(this);

	public GiantSalamander(EntityType<? extends GiantSalamander> type, Level level) {
		super(type, level);
		xpReward = 3;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.7)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 10)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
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

	/** It walks on the bottom; it does not point where it looks. */
	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	/** One in three is red like the leaves. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? 1 : 0;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.5, true));
		goalSelector.addGoal(8, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new ProwlBottomGoal(this, 0.7, 120));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isInWater() && getNavigation().isDone()) {
			setDeltaMovement(getDeltaMovement().add(0, -0.012, 0));
		}
		boolean lies = !isActiveNow() && isInWater() && isOnTheBottom() && getTarget() == null && !isInLove() && hurtTime == 0 && getNavigation().isDone();
		if (lies != isResting() && (!lies || tickCount % 20 == 0)) {
			setResting(lies);
		}
	}

	/** Swimmers have no weight, so whether it stands on something says little. */
	private boolean isOnTheBottom() {
		return !level().isWaterAt(getBlockPosBelowThatAffectsMyMovement());
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(PREY)) {
			setAppetite(new Appetite(level.getGameTime() + MEAL));
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	// ---- Voice ----

	@Override
	public void playAttackSound() {
		playSound(GULP);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? GRUNT : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 900;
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
