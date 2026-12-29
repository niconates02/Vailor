package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.ocean.Warning;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Lies about in heaps, short of temper but fair: it always warns first, and a fish buys half a day's peace. */
public class Walrus extends SeaAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK)
			.chasing(new Chase.Limits(200, 14, 80));
	private static final Warning WARNING = new Warning(5, 50, 60);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("walrus_food");
	private static final int FRIENDLY_FOR = 12000;
	private static final int LOOKS = 2;
	private static final SoundEvent GRUNT = AnimalType.sound("entity.walrus.grunt");
	private static final SoundEvent BELLOW = AnimalType.sound("entity.walrus.bellow");
	private static final SoundEvent HURT = AnimalType.sound("entity.walrus.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.walrus.death");

	private long friendlyUntil;

	public Walrus(EntityType<? extends Walrus> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ARMOR, 4)
				.add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 5)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	protected float walkSpeed() {
		return 0.08F;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return isBaby() || cause.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.8, true));
		goalSelector.addGoal(4, new WarnAndShoveGoal(this, WARNING));
		goalSelector.addGoal(7, new RestGoal(this, 1, 16, Waters::isShore));
		goalSelector.addGoal(8, new StayWithKin(this, 4, 24));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 1, 40));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
	}

	/** Has been fed and minds nobody. Server only. */
	public boolean isFriendly() {
		return level().getGameTime() < friendlyUntil;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isFood(stack)) {
			return super.mobInteract(player, hand);
		}
		boolean news = !level().isClientSide() && !isFriendly();
		if (!level().isClientSide()) {
			friendlyUntil = level().getGameTime() + FRIENDLY_FOR;
			setTarget(null);
		}
		InteractionResult result = super.mobInteract(player, hand);
		if (!result.consumesAction() && news) {
			usePlayerItem(player, hand, stack);
			playEatingSound();
			return InteractionResult.SUCCESS_SERVER;
		}
		return result;
	}

	void bellow() {
		playSound(BELLOW, 1.6F, 0.9F + random.nextFloat() * 0.2F);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("FriendlyUntil", friendlyUntil);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		friendlyUntil = input.getLongOr("FriendlyUntil", 0);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return GRUNT;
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
}
