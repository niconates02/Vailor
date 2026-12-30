package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Fishes at the water's edge and empties wild bee nests, which it leaves standing. Rears up and roars
 * before it means it. Won over with fish and honey, it is a pet that
 * fights beside its owner, and can wear {@link BearArmor}.
 */
public class Bear extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY)
			.eating(Diet.hunter(6000, 600, 0))
			.livingWithin(40)
			.chasing(new Chase.Limits(300, 20, 80))
			.wonBy(new Trust.Rules(10, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("bear_food");
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(40, 40, 40);
	private static final double CHARGE_SPEED = 1.9;
	private static final double TOLERATES_BEYOND = 5;
	private static final double TOLERATES_SNEAKING_BEYOND = 2.5;
	private static final double GUARDS_CUBS_WITHIN = 5;
	private static final double LETS_GO_BEYOND = 11;
	private static final float COMES_WITH_CUB = 0.5F;
	private static final float SPIKES = 3;
	private static final SoundEvent GROWL = AnimalType.sound("entity.bear.growl");
	private static final SoundEvent ROAR = AnimalType.sound("entity.bear.roar");
	private static final SoundEvent HURT = AnimalType.sound("entity.bear.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.bear.death");
	private final Gestures gestures = new Gestures(this);
	private boolean bluffed;

	public Bear(EntityType<? extends Bear> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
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

	int mealLasts() {
		return HABITS.diet().mealLasts();
	}

	/** The coat of the biome it appears in. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return BearCoat.of(level.getBiome(blockPosition())).ordinal();
	}

	public BearCoat coat() {
		return BearCoat.values()[Math.clamp(variant(), 0, BearCoat.values().length - 1)];
	}

	/** Some kinds are smaller. */
	@Override
	public void setVariant(int variant) {
		super.setVariant(variant);
		getAttribute(Attributes.SCALE).setBaseValue(coat().size());
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new PanicGoal(this, 1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
		goalSelector.addGoal(3, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby() && !isTame()));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true) {
			@Override
			public boolean canUse() {
				return isTame() && !isOrderedToSit() && super.canUse();
			}
		});
		goalSelector.addGoal(5, new RaidNestGoal(this));
		goalSelector.addGoal(5, new FishGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
		targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	private boolean isTooClose(Player player) {
		double distance = distanceTo(player);
		return distance < (player.isCrouching() || isResting() ? TOLERATES_SNEAKING_BEYOND : TOLERATES_BEYOND) || threatensCub(player);
	}

	private boolean threatensCub(LivingEntity someone) {
		return !level().getEntitiesOfClass(Bear.class, someone.getBoundingBox().inflate(GUARDS_CUBS_WITHIN),
				cub -> cub.isBaby() && cub.isAlive() && !cub.isTame()).isEmpty();
	}

	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return ROAR;
		}

		/** Whoever backs away while it stands there roaring is let go. */
		@Override
		public boolean stillMeansIt(LivingEntity target) {
			return !(target instanceof Player) || getLastHurtByMob() == target || distanceTo(target) < LETS_GO_BEYOND;
		}

		@Override
		public boolean isBluffing(LivingEntity target) {
			boolean bluff = target instanceof Player && !bluffed && getLastHurtByMob() != target;
			bluffed = true;
			return bluff;
		}

		@Override
		public void afterwards(LivingEntity target) {
			if (distanceTo(target) > LETS_GO_BEYOND || target instanceof Player player && getLastHurtByMob() != target && !isTooClose(player)) {
				bluffed = false;
				giveUp();
			}
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		// Bears were once ridden. One from an older world hands its saddle back.
		if (!getItemBySlot(EquipmentSlot.SADDLE).isEmpty()) {
			spawnAtLocation(level, getItemBySlot(EquipmentSlot.SADDLE));
			setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
		}
	}

	// ---- Armour ----

	@Override
	public boolean canUseSlot(EquipmentSlot slot) {
		return slot == EquipmentSlot.BODY ? isAlive() && !isBaby() && isTame() : super.canUseSlot(slot);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isOwnedBy(player) || isWearingBodyArmor() || !isEquippableInSlot(stack, EquipmentSlot.BODY)) {
			return super.mobInteract(player, hand);
		}
		if (!level().isClientSide()) {
			setItemSlotAndDropWhenKilled(EquipmentSlot.BODY, stack.copyWithCount(1));
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	/** Whoever hits it with a hand, a tooth or a claw hits the spikes too. Its owner knows where to touch it. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isWearingBodyArmor() && source.isDirect() && !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)
				&& !source.is(DamageTypes.THORNS) && source.getEntity() instanceof LivingEntity attacker && !isOwnedBy(attacker)) {
			attacker.hurtServer(level, damageSources().thorns(this), SPIKES);
		}
		return hurt;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason,
				group == null ? new AgeableMob.AgeableMobGroupData(COMES_WITH_CUB) : group);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : GROWL;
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

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.POLAR_BEAR_STEP, 0.2F, 0.9F);
	}
}
