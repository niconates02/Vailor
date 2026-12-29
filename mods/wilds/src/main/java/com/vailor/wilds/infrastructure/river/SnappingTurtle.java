package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalEggBlock;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * A boulder with a beak. It lies on the bottom and lets fish come to it, bites legs that come too near,
 * and is best left alone. Its young shed a scute as they grow up.
 */
public class SnappingTurtle extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT)
			.eating(Diet.hunter(12000, 1200, 3))
			.livingWithin(20)
			.chasing(new Chase.Limits(500, 12, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("snapping_turtle_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("snapping_turtle_prey");
	static final SoundEvent HISS = AnimalType.sound("entity.snapping_turtle.hiss");
	private static final SoundEvent SNAP = AnimalType.sound("entity.snapping_turtle.snap");
	private static final SoundEvent HURT = AnimalType.sound("entity.snapping_turtle.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.snapping_turtle.death");

	private final Gestures gestures = new Gestures(this);

	public SnappingTurtle(EntityType<? extends SnappingTurtle> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ARMOR, 14)
				.add(Attributes.MOVEMENT_SPEED, 0.6).add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.FOLLOW_RANGE, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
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
	protected AnimalEggBlock eggs() {
		return RiverAnimals.SNAPPING_TURTLE_NEST;
	}

	@Override
	public float babyScale() {
		return 0.35F;
	}

	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new SnapAtLegsGoal(this));
		goalSelector.addGoal(3, new LureFishGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 12, (level, ground) -> Spawning.isBank(level, ground, 2)
				&& level.isEmptyBlock(ground.above()) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.8, 200));
	}

	/** Too heavy to float about. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isInWater() && getNavigation().isDone() && !onGround()) {
			setDeltaMovement(getDeltaMovement().add(0, -0.01, 0));
		}
	}

	@Override
	protected void ageBoundaryReached() {
		super.ageBoundaryReached();
		if (!isBaby() && level() instanceof ServerLevel level && level.getGameRules().get(GameRules.MOB_DROPS)) {
			spawnAtLocation(level, Items.TURTLE_SCUTE);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	public void playAttackSound() {
		playSound(SNAP);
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
		playSound(SoundEvents.TURTLE_SHAMBLE, 0.15F, 0.8F);
	}
}
