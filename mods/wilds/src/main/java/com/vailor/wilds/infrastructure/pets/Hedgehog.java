package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Curl;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Snuffles through gardens at night and eats what gnaws at them. Anything frightening makes it roll up
 * into a ball of spines, and whoever bites the ball is sorry.
 */
public class Hedgehog extends WildAnimal implements Posing {
	public static final int COATS = 3;
	private static final EntityDataAccessor<Boolean> CURLED =
			SynchedEntityData.defineId(Hedgehog.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(24)
			.eating(Diet.hunter(6000, 600, 0)).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("hedgehog_food");
	private static final TagKey<EntityType<?>> PESTS = AnimalType.animalTag("hedgehogs_eat");
	private static final SoundEvent SNUFFLE = AnimalType.sound("entity.hedgehog.snuffle");
	private static final SoundEvent HUFF = AnimalType.sound("entity.hedgehog.huff");
	private static final SoundEvent HURT = AnimalType.sound("entity.hedgehog.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.hedgehog.death");
	private static final int LISTENS_EVERY = 10;
	private static final double LISTENS_WITHIN = 8;
	private static final float SPINES = 2;

	/** Not saved: it has forgotten what frightened it. */
	private Curl curl = Curl.OPEN;

	public Hedgehog(EntityType<? extends Hedgehog> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1);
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
		return PESTS;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(8) == 0 ? 2 : random.nextInt(2);
	}

	/** It rolls up instead of running. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new StayCurled());
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(2, new HuntVermin(this, PESTS));
	}

	// ---- The ball ----

	/** Its special posture is the ball. */
	@Override
	public boolean isPosing() {
		return isCurled();
	}

	public boolean isCurled() {
		return entityData.get(CURLED);
	}

	private boolean isFrightening(LivingEntity other) {
		double distance = distanceTo(other);
		if (other instanceof Player player) {
			return !player.isCreative() && !player.isSpectator() && Curl.isPersonTooClose(distance, isOwnedBy(player),
					player.isSprinting(), player.isCrouching() || player.isHolding(this::isFood), isTame());
		}
		return other instanceof Enemy && !other.is(PESTS) && Curl.isMonsterTooClose(distance);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		long now = level.getGameTime();
		if (tickCount % LISTENS_EVERY == 0 && !level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(LISTENS_WITHIN),
				other -> (other instanceof Player || other instanceof Enemy) && other.isAlive() && isFrightening(other)
						&& getSensing().hasLineOfSight(other)).isEmpty()) {
			curl = curl.frightened(now);
		}
		boolean curled = curl.isCurled(now);
		if (curled && !isCurled()) {
			makeSound(HUFF);
			setTarget(null);
		}
		entityData.set(CURLED, curled);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean spiny = isCurled() && !source.is(DamageTypeTags.BYPASSES_ARMOR) && source.getEntity() != null;
		boolean hurt = super.hurtServer(level, source, Curl.hurt(damage, spiny));
		if (source.getEntity() instanceof LivingEntity biter && biter != this) {
			if (spiny && source.getDirectEntity() == biter && (biter instanceof Mob || biter.getMainHandItem().isEmpty())) {
				biter.hurtServer(level, damageSources().thorns(this), SPINES);
			}
			if (!isOwnedBy(biter)) {
				curl = curl.frightened(level.getGameTime());
			}
		}
		return hurt;
	}

	private final class StayCurled extends Goal {
		StayCurled() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return isCurled();
		}

		@Override
		public void start() {
			getNavigation().stop();
		}
	}

	// ---- Voice ----

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() || isCurled() ? null : SNUFFLE;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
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
		playSound(SoundEvents.WOLF_STEP, 0.04F, 1.7F);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(CURLED, false);
	}
}
