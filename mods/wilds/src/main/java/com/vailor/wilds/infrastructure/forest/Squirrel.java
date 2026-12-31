package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Runs up the nearest trunk when somebody comes. Buries nuts all day, and forgets where some of them are. */
public class Squirrel extends WildAnimal implements Gestures.Owner {
	public static final int RED = 0;
	public static final int GREY = 1;
	/** Of the autumn woods, with the bushiest tail. */
	public static final int AUTUMN = 2;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("squirrel_food");
	private static final SoundEvent CHATTER = AnimalType.sound("entity.squirrel.chatter");
	private static final SoundEvent HURT = AnimalType.sound("entity.squirrel.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.squirrel.death");
	private final Gestures gestures = new Gestures(this);

	public Squirrel(EntityType<? extends Squirrel> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.3);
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
	public Gestures gestures() {
		return gestures;
	}

	/** Red ones in the north. Elsewhere one family in three is grey, but not in the autumn woods. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		if (group.place() > 0) {
			return group.firstVariant();
		}
		if (Autumn.isAt(level, blockPosition())) {
			return AUTUMN;
		}
		return level.getBiome(blockPosition()).is(BiomeTags.IS_TAIGA) || random.nextInt(3) != 0 ? RED : GREY;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new ClimbTrunk(this));
		goalSelector.addGoal(7, new BuryNut(this));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** On a trunk, head up or head down. Known on both sides. */
	public boolean isClimbing() {
		return hasPose(Gestures.HIGH) || hasPose(Gestures.LOW) && !onGround();
	}

	void faceTrunk(Direction trunk) {
		setYRot(trunk.toYRot());
		yBodyRot = yHeadRot = getYRot();
	}

	/** Not the no-gravity flag: that one would be saved. */
	@Override
	protected double getDefaultGravity() {
		return isClimbing() ? 0 : super.getDefaultGravity();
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
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? CHATTER : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected float getSoundVolume() {
		return 0.5F;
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
