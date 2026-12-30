package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Eats ripe cocoa and later leaves a new pod on another jungle tree. */
public class Toucan extends JungleBird {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(40).wonBy(new Trust.Rules(4, 2));

	private static final SoundEvent CROAK = AnimalType.sound("entity.toucan.croak");
	private static final SoundEvent HURT = AnimalType.sound("entity.toucan.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.toucan.death");

	private boolean carriesSeed;

	public Toucan(EntityType<? extends Toucan> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return birdAttributes();
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	/** Toco or keel-billed. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(2);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(7, new SpreadCocoa(this));
	}

	/** Whether it has eaten cocoa and not planted it yet. Server only. */
	public boolean carriesSeed() {
		return carriesSeed;
	}

	public void setCarriesSeed(boolean carriesSeed) {
		this.carriesSeed = carriesSeed;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return CROAK;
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
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("CarriesSeed", carriesSeed);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		carriesSeed = input.getBooleanOr("CarriesSeed", false);
	}
}
