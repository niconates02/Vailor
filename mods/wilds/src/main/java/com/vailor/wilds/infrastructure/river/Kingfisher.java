package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/** A blue spark over the water. Watches from a perch, hovers, drops in head first and comes up with a fish. */
public class Kingfisher extends SoaringAnimal {
	public static final int BLUE = 0;
	/** Slate blue with a white collar, from the cold north. */
	public static final int BELTED = 1;
	/** Ticks a fish keeps it fed. */
	static final int MEAL = 3000;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(MEAL, 200, 2)).livingWithin(32);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("kingfisher_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("kingfisher_prey");
	private static final SoundEvent CALL = AnimalType.sound("entity.kingfisher.call");
	private static final SoundEvent HURT = AnimalType.sound("entity.kingfisher.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.kingfisher.death");

	public Kingfisher(EntityType<? extends Kingfisher> type, Level level) {
		super(type, level);
		// It lives over water.
		setPathfindingMalus(PathType.WATER, 0);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.FLYING_SPEED, 0.6).add(Attributes.ATTACK_DAMAGE, 4);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return RiverSpawning.isNear(level.getLevel(), blockPosition(), BiomeTags.IS_TAIGA) ? BELTED : BLUE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new TakeWingGoal(this, () -> makeSound(CALL)));
		goalSelector.addGoal(6, new DiveForFish(this));
		goalSelector.addGoal(7, new RoostInTree(this));
		goalSelector.addGoal(9, new FlyAbout(this, 1, 300, 12));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** A current would carry off something so light in the middle of a dive. */
	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? CALL : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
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
