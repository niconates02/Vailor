package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Creeps along the bottom, feeling its way with its whiskers. One in a dozen is very old and as long as
 * a boat: it swallows whatever was lost in the river, and whoever lands it gets everything back.
 */
public class Catfish extends WildAnimal {
	/** Look 1 is the giant. */
	private static final int OLD_ONE_IN = 12;
	private static final double OLD_SIZE = 2.4;
	private static final double HEALTH = 6;
	private static final double OLD_HEALTH = 30;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT);
	private static final SoundEvent HURT = AnimalType.sound("entity.catfish.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.catfish.death");
	private static final SoundEvent GULP = AnimalType.sound("entity.catfish.gulp");

	private final List<ItemStack> swallowed = new ArrayList<>();

	public Catfish(EntityType<? extends Catfish> type, Level level) {
		super(type, level);
		xpReward = 2;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, 0.9);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(OLD_ONE_IN) == 0 ? 1 : 0;
	}

	public boolean isOld() {
		return variant() == 1;
	}

	@Override
	public void setVariant(int variant) {
		boolean grows = variant != variant();
		super.setVariant(variant);
		if (grows) {
			set(getAttribute(Attributes.SCALE), isOld() ? OLD_SIZE : 1);
			set(getAttribute(Attributes.MAX_HEALTH), isOld() ? OLD_HEALTH : HEALTH);
			setHealth(getMaxHealth());
			refreshDimensions();
			xpReward = isOld() ? 12 : 2;
		}
	}

	private static void set(@Nullable AttributeInstance attribute, double value) {
		if (attribute != null) {
			attribute.setBaseValue(value);
		}
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(5, new SwallowLostGoal(this));
		goalSelector.addGoal(9, new ProwlBottomGoal(this, 0.8, 80));
	}

	// ---- What it swallowed ----

	public List<ItemStack> swallowed() {
		return List.copyOf(swallowed);
	}

	void swallow(ItemStack stack) {
		swallowed.add(stack);
		makeSound(GULP);
	}

	/** It never vanishes with somebody's things inside. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return swallowed.isEmpty() && super.removeWhenFarAway(distanceSquared);
	}

	@Override
	public boolean requiresCustomPersistence() {
		return !swallowed.isEmpty() || super.requiresCustomPersistence();
	}

	/** Gives everything back however it dies, whatever the loot rules say. */
	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel level) {
			swallowed.forEach(stack -> spawnAtLocation(level, stack));
			swallowed.clear();
		}
		super.die(source);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		if (isOld()) {
			spawnAtLocation(level, new ItemStack(RiverFood.CATFISH, 2 + random.nextInt(3)));
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Swallowed", ItemStack.CODEC.listOf(), swallowed);
	}

	/** The look decides the size, and the size the health, so the health is read again afterwards. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setHealth(input.getFloatOr("Health", getMaxHealth()));
		swallowed.clear();
		swallowed.addAll(input.read("Swallowed", ItemStack.CODEC.listOf()).orElse(List.of()));
	}

	// ---- Voice ----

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
	protected SoundEvent getSwimSound() {
		return SoundEvents.FISH_SWIM;
	}
}
