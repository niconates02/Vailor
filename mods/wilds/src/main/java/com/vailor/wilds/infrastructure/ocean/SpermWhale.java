package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FairGame;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** The whale of the deep. It keeps near the sea floor, clicks instead of singing, and dives after squid. */
public class SpermWhale extends Whale {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS)
			.eating(Diet.hunter(24000, 1800, 2))
			.chasing(new Chase.Limits(600, 64, 60));
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("sperm_whale_prey");
	private static final SoundEvent CLICK = AnimalType.sound("entity.sperm_whale.click");
	private static final SoundEvent HURT = AnimalType.sound("entity.sperm_whale.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.sperm_whale.death");

	public SpermWhale(EntityType<? extends SpermWhale> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Whale.createAttributes().add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.FOLLOW_RANGE, 40);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new SnapUpGoal(this, 0.4));
		targetSelector.addGoal(4, new SeekGiantGoal(this));
	}

	/** Whether this is prey that one bite does not kill. */
	boolean putsUpAFight(LivingEntity other) {
		return other.is(PREY) && other.getMaxHealth() > getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

	/** Whether the next bite may be the last. The last few of a kind are let go before that. */
	boolean mayFinish(LivingEntity giant) {
		if (giant.getHealth() > getAttributeValue(Attributes.ATTACK_DAMAGE)) {
			return true;
		}
		double range = getAttributeValue(Attributes.FOLLOW_RANGE);
		return habits().diet().mayTake(FairGame.quarry(giant, level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range))));
	}

	/** What it is wrestling with is too close to be thrown off. */
	@Override
	protected boolean slapsAt(Entity attacker) {
		return !attacker.is(PREY);
	}

	@Override
	protected double cruisesBelow() {
		return 28;
	}

	@Override
	protected int singsEvery() {
		return 700;
	}

	@Override
	protected void sing() {
		playSound(CLICK, 3, 0.9F + random.nextFloat() * 0.2F);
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
