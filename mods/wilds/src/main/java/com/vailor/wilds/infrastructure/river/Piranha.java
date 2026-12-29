package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.BloodScent;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FollowBlood;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Harmless until something bleeds. Then the whole shoal comes, a mouthful at a time. */
public class Piranha extends WildAnimal {
	/** On one stretch of river. */
	public static final int MOST_TOGETHER = 5;
	private static final int MEAL = 12000;
	/** Blocks. As far as one of them chases a fish, so that no straggler goes on hunting after the meal. */
	private static final double SHOAL = 24;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS)
			.eating(Diet.hunter(MEAL, 1200, 3))
			.chasing(new Chase.Limits(300, SHOAL, 20));
	private static final BloodScent NOSE = new BloodScent(8, 20);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("piranha_prey");
	static final SoundEvent NIBBLE = AnimalType.sound("entity.piranha.nibble");
	private static final SoundEvent HURT = AnimalType.sound("entity.piranha.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.piranha.death");
	/** Bites the shoal has taken out of each lump of meat. Server thread only, and gone with the lump. */
	private static final Map<ItemEntity, Integer> BITES = new WeakHashMap<>();

	public Piranha(EntityType<? extends Piranha> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.ATTACK_KNOCKBACK, 0);
	}

	static int bitesAt(ItemEntity lump) {
		return BITES.merge(lump, 1, Integer::sum);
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
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// One at a time they are timid.
		goalSelector.addGoal(1, new PanicGoal(this, 1.4));
		goalSelector.addGoal(2, new StripMeatGoal(this));
		goalSelector.addGoal(3, new NibbleGoal(this));
		goalSelector.addGoal(8, new StayWithKin(this, 2.5, 16));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.8, 40));
		targetSelector.addGoal(1, new FollowBlood(this, NOSE));
	}

	/** They share: one fish feeds the whole shoal, so a river is not eaten empty. */
	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(PREY)) {
			Appetite fed = new Appetite(level.getGameTime() + MEAL);
			level.getEntitiesOfClass(Piranha.class, getBoundingBox().inflate(SHOAL)).forEach(mate -> {
				mate.setAppetite(fed);
				mate.setTarget(null);
			});
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	public void playAttackSound() {
		playSound(NIBBLE, 0.6F, 1);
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
	protected SoundEvent getSwimSound() {
		return SoundEvents.FISH_SWIM;
	}
}
