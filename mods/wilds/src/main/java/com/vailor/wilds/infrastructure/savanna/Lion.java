package com.vailor.wilds.infrastructure.savanna;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Sleeps in the sun all day. At dusk the pride wakes, picks one animal and closes in on it from every side. */
public class Lion extends WildAnimal implements Gestures.Owner {
	public static final int MALE = 0;
	public static final int LIONESS = 1;
	private static final DailyRhythm DUSK_TO_DAWN = new DailyRhythm(List.of(
			new DailyRhythm.Hours(11000, 17000), new DailyRhythm.Hours(21500, 500)));
	private static final Habits HABITS = Habits.active(DUSK_TO_DAWN)
			.eating(Diet.hunter(48000, 2400, 3))
			.livingWithin(48)
			.chasing(new Chase.Limits(500, 36, 60));
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("lion_prey");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("lion_food");
	private static final double TOLERATES_BEYOND = 7;
	private static final double TOLERATES_BEYOND_BY_DAY = 2.5;
	private static final double GUARDS_CUBS_WITHIN = 5;

	private static final SoundEvent ROAR = AnimalType.sound("entity.lion.roar");
	private static final SoundEvent GROWL = AnimalType.sound("entity.lion.growl");
	private static final SoundEvent HURT = AnimalType.sound("entity.lion.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.lion.death");

	private final Gestures gestures = new Gestures(this);

	public Lion(EntityType<? extends Lion> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? MALE : LIONESS;
	}

	public boolean isMale() {
		return variant() == MALE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new StalkGoal(this, 0.75, 1.75, 7, GROWL));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getFluidState(ground.above()).isEmpty() && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new StayWithKin(this, 8, 32));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	private boolean isTooClose(Player player) {
		double distance = distanceTo(player);
		return distance < (isActiveNow() ? TOLERATES_BEYOND : TOLERATES_BEYOND_BY_DAY) * (player.isCrouching() ? 0.6 : 1)
				|| distance < TOLERATES_BEYOND * 2 && !level().getEntitiesOfClass(Lion.class,
						player.getBoundingBox().inflate(GUARDS_CUBS_WITHIN), cub -> cub.isBaby() && cub.isAlive()).isEmpty();
	}

	/** The pride hunts one animal at a time, and no more than two turn on a player. */
	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (target == null || Pack.agrees(this, target)) {
			super.setTarget(target);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		// One has chosen: the hungry ones nearby join in.
		if (tickCount % 20 == 0 && getTarget() == null && !isBaby() && isHungry() && isActiveNow()
				&& Pack.quarry(this) instanceof LivingEntity quarry && canAttack(quarry)) {
			setTarget(quarry);
		}
		super.customServerAiStep(level);
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		boolean result = super.killedEntity(level, entity, source);
		if (entity.is(PREY)) {
			Pack.shareMeal(this, level.getGameTime() + HABITS.diet().mealLasts());
		}
		return result;
	}

	/** One male to a pride. The rest are lionesses and cubs. */
	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		SpawnGroupData pride = super.finalizeSpawn(level, difficulty, reason,
				group == null ? new AgeableMob.AgeableMobGroupData(0.3F) : group);
		if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) {
			setVariant(group == null ? MALE : LIONESS);
			setAppetite(new Appetite(
					level.getLevel().getGameTime() + level.getRandom().nextInt(HABITS.diet().mealLasts())));
		}
		return pride;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isBaby() || isResting() || getTarget() != null || !isActiveNow() ? null : ROAR;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 900;
	}

	/** A roar carries for a long way; that is what it is for. */
	@Override
	protected float getSoundVolume() {
		return 1.6F;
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
