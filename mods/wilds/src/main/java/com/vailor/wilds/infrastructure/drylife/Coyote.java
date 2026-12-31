package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.drylife.Chorus;
import com.vailor.wilds.domain.drylife.Leftovers;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Hunts from dusk to dawn and sleeps through the heat. At night one howls, and all within hearing answer. */
public class Coyote extends WildDog {
	public static final int GREY = 0;
	public static final int RED = 1;
	private static final Habits HABITS = Habits.active(new DailyRhythm(List.of(new DailyRhythm.Hours(11000, 1500))))
			.eating(Diet.hunter(24000, 1200, 2)).livingWithin(48).chasing(new Chase.Limits(500, 32, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("coyote_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("coyote_prey");
	private static final Chorus CHORUS = new Chorus(6000, 36, 40, 14);
	private static final Leftovers LEFTOVERS = new Leftovers(200, 8);
	static final SoundEvent HOWL = AnimalType.sound("entity.coyote.howl");
	private static final SoundEvent SNARL = AnimalType.sound("entity.coyote.snarl");
	private static final SoundEvent HURT = AnimalType.sound("entity.coyote.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.coyote.death");

	public Coyote(EntityType<? extends Coyote> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1);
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

	/** Those that come together are of one colour. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.firstVariant() >= 0 ? group.firstVariant() : random.nextInt(3) == 0 ? RED : GREY;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 10, WildDog::isPlaceToLie));
		goalSelector.addGoal(8, new StayWithKin(this, 9, 28));
	}

	@Override
	List<? extends WildDog> company(double within) {
		return level().getEntitiesOfClass(Coyote.class, getBoundingBox().inflate(within, within / 2, within),
				other -> other != this && other.isAlive() && distanceTo(other) <= within);
	}

	@Override
	Chorus chorus() {
		return CHORUS;
	}

	@Override
	int callsEvery() {
		return 2400;
	}

	@Override
	boolean isCallingTime() {
		return level().isDarkOutside();
	}

	@Override
	SoundEvent call() {
		return HOWL;
	}

	@Override
	float callVolume() {
		return 3;
	}

	@Override
	SoundEvent snarl() {
		return SNARL;
	}

	@Override
	Leftovers leftovers() {
		return LEFTOVERS;
	}

	@Override
	boolean disputesGround() {
		return false;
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
