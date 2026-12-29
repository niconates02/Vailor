package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Posing;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Alone, silent and patient. A hungry one follows players too, but never dares while they face it. */
public class Tiger extends WildAnimal implements Posing {
	/** Look 1 is white. */
	private static final int WHITE_ONE_IN = 40;
	private static final double FOLLOWS_WITHIN = 16;
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK)
			.eating(Diet.hunter(24000, 2400, 2))
			.livingWithin(40)
			.chasing(new Chase.Limits(900, 40, 100));
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("tiger_prey");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("tiger_food");
	private static final EntityDataAccessor<Boolean> CREEPING =
			SynchedEntityData.defineId(Tiger.class, EntityDataSerializers.BOOLEAN);

	static final SoundEvent GROWL = AnimalType.sound("entity.tiger.growl");
	static final SoundEvent ROAR = AnimalType.sound("entity.tiger.roar");
	private static final SoundEvent CHUFF = AnimalType.sound("entity.tiger.chuff");
	private static final SoundEvent HURT = AnimalType.sound("entity.tiger.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.tiger.death");

	public Tiger(EntityType<? extends Tiger> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 24);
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
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(WHITE_ONE_IN) == 0 ? 1 : 0;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new StalkPlayer(this));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.7, true) {
			@Override
			public boolean canUse() {
				return isOpenFight() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return isOpenFight() && super.canContinueToUse();
			}
		});
		goalSelector.addGoal(7, new RestGoal(this, 1, 12, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this,
				player -> isHungry() && isActiveNow() && distanceTo(player) < FOLLOWS_WITHIN));
	}

	/** Prey is simply run down, and whoever strikes it gets a fight. Anyone else is stalked. */
	boolean isOpenFight() {
		return getTarget() != null && (!(getTarget() instanceof Player) || getLastHurtByMob() == getTarget());
	}

	void setCreeping(boolean creeping) {
		entityData.set(CREEPING, creeping);
	}

	@Override
	public boolean isPosing() {
		return entityData.get(CREEPING);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(CREEPING, false);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || getTarget() != null ? null : CHUFF;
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
}
