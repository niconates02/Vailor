package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FairGame;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Runs rather than flies, faster than anyone. It races people who sprint, eats snakes and scorpions,
 * and venom does nothing to it. A tame one keeps such things away from its owner.
 */
public class Roadrunner extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(18000, 1200, 0)).livingWithin(32)
			.wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("roadrunner_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("roadrunner_prey");
	private static final TagKey<EntityType<?>> VERMIN = AnimalType.animalTag("roadrunners_drive_off");
	private static final int LOOKS_EVERY = 20;
	static final SoundEvent COO = AnimalType.sound("entity.roadrunner.coo");
	private static final SoundEvent HURT = AnimalType.sound("entity.roadrunner.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.roadrunner.death");
	private final Gestures gestures = new Gestures(this);

	public Roadrunner(EntityType<? extends Roadrunner> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.27)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12)
				.add(Attributes.FOLLOW_RANGE, 20);
	}

	@Override
	protected Habits habits() {
		return HABITS;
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
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.6, true));
		goalSelector.addGoal(3, new RaceGoal(this));
		goalSelector.addGoal(5, new AvoidEntityGoal<>(this, Player.class, 5, 1.3, 1.7, player -> !isTame() && !player.isCrouching()
				&& !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, LOOKS_EVERY, true, false,
				(target, level) -> isTame() && !isOrderedToSit() && target.is(VERMIN) && mayGoTo(target.blockPosition())
						&& !FairGame.isKept(target)) {
			@Override
			public boolean canContinueToUse() {
				LivingEntity target = getTarget();
				return super.canContinueToUse() && (target == null || mayGoTo(target.blockPosition()));
			}
		});
	}

	/** A tame one told to stay home does not run off for prey or for fun. A wild one may. */
	boolean mayGoTo(BlockPos pos) {
		return !isTame() || isWithinHome(pos);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return COO;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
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
		playSound(SoundEvents.PARROT_STEP, 0.12F, 1.1F);
	}
}
